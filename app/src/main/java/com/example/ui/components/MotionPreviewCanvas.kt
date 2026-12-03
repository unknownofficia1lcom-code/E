package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.MotionStyle
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.UltraViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MotionPreviewCanvas(
    photoUris: List<Uri>,
    fallbackDrawableRes: Int,
    motionStyle: MotionStyle,
    bpm: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "motionPreview")
    val rawProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "motionPhase"
    )
    val phase = if (isPlaying) rawProgress else 0.15f
    val beatsPerCycle = (bpm / 60f) * 3.6f
    val beatPulse = ((1f - ((phase * beatsPerCycle) % 1f))).coerceIn(0f, 1f)

    val activeUri = if (photoUris.isNotEmpty()) {
        val idx = ((phase * photoUris.size).toInt()).coerceIn(0, photoUris.lastIndex)
        photoUris[idx]
    } else null

    val scaleVal = when (motionStyle) {
        MotionStyle.VELOCITY_WARP -> 1.02f + 0.16f * sin(phase * PI).toFloat()
        MotionStyle.BEAT_SHAKE -> 1.04f + 0.12f * beatPulse * beatPulse
        MotionStyle.LIQUID_3D -> 1.06f + 0.08f * cos(phase * 2 * PI).toFloat()
        MotionStyle.NEON_PRISM -> 1.03f + 0.10f * sin(phase * 2 * PI).toFloat()
        MotionStyle.CYBER_GLITCH -> 1.02f + 0.07f * beatPulse
        MotionStyle.VHS_DRIFT -> 1.04f + 0.05f * phase
    }
    val rotVal = when (motionStyle) {
        MotionStyle.LIQUID_3D -> sin(phase * 2 * PI).toFloat() * 4.5f
        MotionStyle.BEAT_SHAKE -> sin(beatPulse * PI * 3).toFloat() * 2.5f
        MotionStyle.VELOCITY_WARP -> (phase - 0.5f) * 3.0f
        else -> sin(phase * PI).toFloat() * 1.6f
    }
    val transX = when (motionStyle) {
        MotionStyle.BEAT_SHAKE -> cos(beatPulse * 14f) * 8f
        MotionStyle.VHS_DRIFT -> sin(phase * 4 * PI).toFloat() * 10f
        else -> 0f
    }

    val accent = when (motionStyle) {
        MotionStyle.NEON_PRISM -> ElectricCyan
        MotionStyle.CYBER_GLITCH -> NeonMagenta
        MotionStyle.BEAT_SHAKE -> AcidLime
        else -> UltraViolet
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianBg)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scaleVal
                scaleY = scaleVal
                rotationZ = rotVal
                translationX = transX
            }

        if (activeUri != null) {
            AsyncImage(
                model = activeUri,
                contentDescription = "Uploaded photo motion preview",
                contentScale = ContentScale.Crop,
                modifier = imageModifier
            )
        } else {
            Image(
                painter = painterResource(id = fallbackDrawableRes),
                contentDescription = "Preset motion preview",
                contentScale = ContentScale.Crop,
                modifier = imageModifier
            )
        }

        // Animated HUD / waveform beat pulse overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowAlpha = (0.14f + 0.22f * beatPulse).coerceIn(0f, 0.38f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, accent.copy(alpha = glowAlpha)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * 0.72f
                )
            )
            // Beat grid corner markers
            val m = 18.dp.toPx()
            val len = 14.dp.toPx()
            val stroke = 2.dp.toPx()
            val markerColor = accent.copy(alpha = 0.75f)
            drawLine(markerColor, Offset(m, m), Offset(m + len, m), stroke)
            drawLine(markerColor, Offset(m, m), Offset(m, m + len), stroke)
            drawLine(markerColor, Offset(size.width - m, m), Offset(size.width - m - len, m), stroke)
            drawLine(markerColor, Offset(size.width - m, m), Offset(size.width - m, m + len), stroke)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) AcidLime else accent)
                )
                Text(
                    text = motionStyle.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "$bpm BPM • 60 FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }

        if (photoUris.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianBg.copy(alpha = 0.75f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "LIVE SHADER PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        }
    }
}
