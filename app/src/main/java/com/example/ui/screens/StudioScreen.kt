package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.StoreCatalog
import com.example.model.ProductCategory
import com.example.model.StoreProduct
import com.example.studio.GeneratedPresetArtifacts
import com.example.ui.components.MotionPreviewCanvas
import com.example.ui.components.XmlInspectorDialog
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltraViolet
import com.example.viewmodel.StudioUiState
import java.io.File
import java.util.Locale

@Composable
fun StudioScreen(
    studioUi: StudioUiState,
    ownedProductIds: Set<String>,
    onPhotosPicked: (List<android.net.Uri>) -> Unit,
    onRemovePhoto: (android.net.Uri) -> Unit,
    onSelectPreset: (String) -> Unit,
    onLockedPresetClick: (StoreProduct) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateAspectRatio: (String) -> Unit,
    onUpdateBpm: (Int) -> Unit,
    onUpdateDuration: (Int) -> Unit,
    onGenerateClick: () -> Unit
) {
    val context = LocalContext.current
    var isPreviewPlaying by remember { mutableStateOf(true) }
    var inspectXmlText by remember { mutableStateOf<Pair<String, String>?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPhotosPicked(uris)
        }
    }

    val presetProducts = remember {
        StoreCatalog.products.filter {
            it.category == ProductCategory.PRESET_5MB || it.category == ProductCategory.XML_FILE
        }
    }
    val activePreset = remember(studioUi.selectedPresetId) {
        StoreCatalog.findById(studioUi.selectedPresetId) ?: presetProducts.first()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PHOTO → VIDEO + XML ENGINE", style = MaterialTheme.typography.labelSmall, color = AcidLime)
                Text("Motion Studio", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            }
            IconButton(
                onClick = { isPreviewPlaying = !isPreviewPlaying },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurfaceElevated)
                    .border(1.dp, ObsidianBorder, CircleShape)
                    .testTag("studio_play_toggle")
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                    tint = ElectricCyan
                )
            }
        }

        // Live animated preview canvas
        MotionPreviewCanvas(
            photoUris = studioUi.selectedPhotos,
            fallbackDrawableRes = activePreset.artworkResId,
            motionStyle = activePreset.motionStyle,
            bpm = studioUi.bpm,
            isPlaying = isPreviewPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
        )

        // Step 1: Upload Photos via Zero-Permission Android Photo Picker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianSurfaceElevated)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("1. Upload Photos", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = "${studioUi.selectedPhotos.size} / 8 photos selected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("upload_photos_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianBg
                    )
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Photos")
                }
            }

            if (studioUi.selectedPhotos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    studioUi.selectedPhotos.forEachIndexed { idx, uri ->
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected photo ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { onRemovePhoto(uri) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(26.dp)
                                    .background(ObsidianBg.copy(alpha = 0.8f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove photo",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Select Alight Motion XML / 5MB Preset
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianSurfaceElevated)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("2. Select Alight Motion Preset / XML", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presetProducts.forEach { preset ->
                    val unlocked = preset.isFree || preset.id in ownedProductIds
                    val isSelected = studioUi.selectedPresetId == preset.id
                    Column(
                        modifier = Modifier
                            .width(168.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) ElectricCyan.copy(alpha = 0.14f) else ObsidianSurface)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) ElectricCyan else ObsidianBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                if (unlocked) onSelectPreset(preset.id) else onLockedPresetClick(preset)
                            }
                            .padding(12.dp)
                            .testTag("studio_preset_${preset.id}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.category.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) AcidLime else UltraViolet
                            )
                            if (!unlocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked preset",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = if (unlocked) "${preset.bpm} BPM • Ready" else "Buy ${preset.formattedPrice} to unlock",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) TextSecondary else ElectricCyan
                        )
                    }
                }
            }
        }

        // Step 3: Tune Timeline, Aspect Ratio & Export
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianSurfaceElevated)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("3. Output & 5MB Preset Config", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

            OutlinedTextField(
                value = studioUi.projectTitle,
                onValueChange = onUpdateTitle,
                label = { Text("Project Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("9:16", "16:9", "1:1").forEach { ratio ->
                    FilterChip(
                        selected = studioUi.aspectRatio == ratio,
                        onClick = { onUpdateAspectRatio(ratio) },
                        label = { Text(ratio) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = ObsidianBg
                        )
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Beat Sync Tempo", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("${studioUi.bpm} BPM", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                }
                Slider(
                    value = studioUi.bpm.toFloat(),
                    onValueChange = { onUpdateBpm(it.toInt()) },
                    valueRange = 80f..180f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Duration:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                listOf(4, 6, 8, 12).forEach { sec ->
                    FilterChip(
                        selected = studioUi.durationSec == sec,
                        onClick = { onUpdateDuration(sec) },
                        label = { Text("${sec}s") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcidLime,
                            selectedLabelColor = ObsidianBg
                        )
                    )
                }
            }

            if (studioUi.errorMessage != null) {
                Text(
                    text = studioUi.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ErrorCoral
                )
            }

            AnimatedVisibility(visible = studioUi.isRendering) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { studioUi.renderProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = AcidLime,
                        trackColor = ObsidianBg
                    )
                    Text(
                        text = studioUi.renderStage,
                        style = MaterialTheme.typography.labelMedium,
                        color = AcidLime
                    )
                }
            }

            Button(
                onClick = onGenerateClick,
                enabled = !studioUi.isRendering,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_video_preset_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcidLime,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (studioUi.isRendering) "Rendering MP4 & 5MB Preset..." else "Create Video + XML + 5MB Preset")
            }
        }

        // Generated Export Card
        studioUi.latestResult?.let { result ->
            val ratioTo5Mb = (result.amprojSizeBytes.toFloat() / GeneratedPresetArtifacts.FIVE_MB_LIMIT_BYTES.toFloat())
                .coerceIn(0.02f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SuccessMint.copy(alpha = 0.08f))
                    .border(1.dp, SuccessMint.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessMint)
                    Column {
                        Text("Export Ready • ${result.title}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("MP4 Video + Alight Motion XML + 5MB .amproj", style = MaterialTheme.typography.bodyMedium, color = SuccessMint)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("5MB Preset Budget", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            text = "${String.format(Locale.US, "%.2f", result.amprojSizeMb)} MB / 5.00 MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidLime
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratioTo5Mb },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = AcidLime,
                        trackColor = ObsidianBg
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { inspectXmlText = result.title to result.xmlContent },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_inspect_xml_button")
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View XML")
                    }
                    Button(
                        onClick = { shareExportFile(context, result.amprojFile, "application/zip", "Share 5MB Preset (.amproj)") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_share_amproj_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("5MB .AMPROJ")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { shareExportFile(context, result.xmlFile, "text/xml", "Share Alight Motion XML") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_share_xml_button")
                    ) {
                        Text("Export .XML")
                    }
                    OutlinedButton(
                        onClick = { shareExportFile(context, result.videoFile, "video/mp4", "Share Rendered MP4 Video") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_share_mp4_button")
                    ) {
                        Text("Export .MP4")
                    }
                }
            }
        }
    }

    inspectXmlText?.let { (title, xml) ->
        XmlInspectorDialog(
            title = title,
            xmlContent = xml,
            onDismiss = { inspectXmlText = null }
        )
    }
}

fun shareExportFile(context: android.content.Context, file: File, mimeType: String, chooserTitle: String) {
    if (!file.exists()) return
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
