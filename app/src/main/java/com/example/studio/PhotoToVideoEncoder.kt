package com.example.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.model.MotionStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object PhotoToVideoEncoder {

    suspend fun encodePhotosToMp4(
        context: Context,
        projectSlug: String,
        photoUris: List<Uri>,
        motionStyle: MotionStyle,
        aspectRatio: String,
        bpm: Int,
        durationSec: Int,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outputFile = File(exportDir, "${projectSlug}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val (width, height) = when (aspectRatio) {
            "16:9" -> 960 to 544
            "1:1" -> 720 to 720
            else -> 544 to 960
        }
        val fps = 30
        val totalFrames = (durationSec * fps).coerceIn(60, 900)

        val bitmaps = photoUris.mapNotNull { uri ->
            AlightMotionXmlGenerator.decodeSampledBitmap(context, uri, width, height)
        }.ifEmpty {
            listOf(createFallbackBitmap(width, height))
        }

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_400_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val bufferInfo = MediaCodec.BufferInfo()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val matrix = Matrix()
            val beatsPerSec = bpm / 60f

            for (frameIdx in 0 until totalFrames) {
                val progress = frameIdx.toFloat() / totalFrames.toFloat()
                val timeSec = frameIdx.toFloat() / fps.toFloat()
                val beatPhase = (timeSec * beatsPerSec) % 1f
                val beatPulse = (1f - beatPhase).coerceIn(0f, 1f)

                val photoFloatIdx = progress * bitmaps.size
                val currentIdx = photoFloatIdx.toInt().coerceIn(0, bitmaps.lastIndex)
                val nextIdx = (currentIdx + 1).coerceAtMost(bitmaps.lastIndex)
                val localProgress = photoFloatIdx - currentIdx

                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderAnimatedFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        primary = bitmaps[currentIdx],
                        secondary = bitmaps[nextIdx],
                        localProgress = localProgress,
                        globalProgress = progress,
                        beatPulse = beatPulse,
                        style = motionStyle,
                        paint = paint,
                        glowPaint = glowPaint,
                        matrix = matrix
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(
                    encoder = encoder,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    trackIndex = trackIndex,
                    muxerStarted = muxerStarted,
                    endOfStream = false
                ).also { (newTrack, started) ->
                    trackIndex = newTrack
                    muxerStarted = started
                }

                if (frameIdx % 4 == 0) {
                    onProgress((frameIdx + 1).toFloat() / totalFrames.toFloat())
                }
            }

            encoder.signalEndOfInputStream()
            drainEncoder(
                encoder = encoder,
                muxer = muxer,
                bufferInfo = bufferInfo,
                trackIndex = trackIndex,
                muxerStarted = muxerStarted,
                endOfStream = true
            )
            onProgress(1f)
            outputFile
        } finally {
            bitmaps.forEach { it.recycle() }
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private fun renderAnimatedFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        primary: Bitmap,
        secondary: Bitmap,
        localProgress: Float,
        globalProgress: Float,
        beatPulse: Float,
        style: MotionStyle,
        paint: Paint,
        glowPaint: Paint,
        matrix: Matrix
    ) {
        canvas.drawColor(Color.rgb(7, 9, 15))

        val eased = 1f - (1f - localProgress) * (1f - localProgress) * (1f - localProgress)
        val scaleBoost = when (style) {
            MotionStyle.VELOCITY_WARP -> 1.0f + 0.18f * sin(localProgress * PI).toFloat()
            MotionStyle.BEAT_SHAKE -> 1.04f + 0.14f * beatPulse * beatPulse
            MotionStyle.LIQUID_3D -> 1.06f + 0.10f * cos(globalProgress * 2 * PI).toFloat()
            MotionStyle.NEON_PRISM -> 1.05f + 0.12f * eased
            MotionStyle.CYBER_GLITCH -> 1.03f + 0.08f * beatPulse
            MotionStyle.VHS_DRIFT -> 1.04f + 0.06f * localProgress
        }

        val rotationDeg = when (style) {
            MotionStyle.LIQUID_3D -> sin(globalProgress * 2 * PI).toFloat() * 4.5f
            MotionStyle.BEAT_SHAKE -> sin(beatPulse * PI * 3).toFloat() * 2.8f
            MotionStyle.VELOCITY_WARP -> (localProgress - 0.5f) * 3.5f
            else -> sin(localProgress * PI).toFloat() * 1.8f
        }

        val shiftX = when (style) {
            MotionStyle.BEAT_SHAKE -> cos(beatPulse * 14f) * width * 0.018f
            MotionStyle.VHS_DRIFT -> sin(globalProgress * 4 * PI).toFloat() * width * 0.02f
            else -> 0f
        }

        // Crossfade between primary and secondary near clip end
        val crossfade = ((localProgress - 0.78f) / 0.22f).coerceIn(0f, 1f)

        paint.alpha = 255
        paint.colorFilter = when (style) {
            MotionStyle.VHS_DRIFT -> ColorMatrixColorFilter(
                ColorMatrix().apply { setSaturation(0.82f) }
            )
            MotionStyle.CYBER_GLITCH -> ColorMatrixColorFilter(
                ColorMatrix().apply { setSaturation(1.25f) }
            )
            else -> null
        }

        drawCenteredTransformedBitmap(canvas, primary, width, height, scaleBoost, rotationDeg, shiftX, paint)

        if (crossfade > 0f && primary !== secondary) {
            paint.alpha = (crossfade * 255).toInt()
            drawCenteredTransformedBitmap(canvas, secondary, width, height, 1.02f + (1f - crossfade) * 0.1f, -rotationDeg * 0.5f, 0f, paint)
        }
        paint.alpha = 255
        paint.colorFilter = null

        // Neon rim vignette overlay matching MotionVault Darkroom style
        val accentColor = when (style) {
            MotionStyle.NEON_PRISM -> Color.argb((70 * beatPulse).toInt().coerceIn(20, 90), 0, 240, 255)
            MotionStyle.CYBER_GLITCH -> Color.argb((80 * beatPulse).toInt().coerceIn(25, 100), 255, 61, 139)
            MotionStyle.BEAT_SHAKE -> Color.argb((85 * beatPulse).toInt().coerceIn(15, 110), 196, 255, 77)
            else -> Color.argb((55 * beatPulse).toInt().coerceIn(15, 70), 139, 92, 246)
        }
        glowPaint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(accentColor, Color.TRANSPARENT, accentColor),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), glowPaint)
    }

    private fun drawCenteredTransformedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        viewW: Int,
        viewH: Int,
        scaleBoost: Float,
        rotationDeg: Float,
        shiftX: Float,
        paint: Paint
    ) {
        val baseScale = maxOf(viewW.toFloat() / bitmap.width, viewH.toFloat() / bitmap.height)
        val totalScale = baseScale * scaleBoost
        val matrix = Matrix().apply {
            postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
            postScale(totalScale, totalScale)
            postRotate(rotationDeg)
            postTranslate(viewW / 2f + shiftX, viewH / 2f)
        }
        canvas.drawBitmap(bitmap, matrix, paint)
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        trackIndex: Int,
        muxerStarted: Boolean,
        endOfStream: Boolean
    ): Pair<Int, Boolean> {
        var currentTrack = trackIndex
        var started = muxerStarted
        val timeoutUs = if (endOfStream) 10_000L else 0L

        while (true) {
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!started) {
                        currentTrack = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        started = true
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outputIndex)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && started) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(currentTrack, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
        return currentTrack to started
    }

    private fun createFallbackBitmap(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(18, 24, 42))
        return bmp
    }
}
