package com.example.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.MotionStyle
import com.example.model.StoreProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class GeneratedPresetArtifacts(
    val xmlFile: File,
    val amprojFile: File,
    val xmlContent: String,
    val xmlSizeBytes: Long,
    val amprojSizeBytes: Long
) {
    val amprojSizeMb: Double get() = amprojSizeBytes / (1024.0 * 1024.0)
    val isUnderFiveMb: Boolean get() = amprojSizeBytes <= FIVE_MB_LIMIT_BYTES

    companion object {
        const val FIVE_MB_LIMIT_BYTES: Long = 5L * 1024L * 1024L
    }
}

object AlightMotionXmlGenerator {

    suspend fun generateXmlAndFiveMbPreset(
        context: Context,
        projectSlug: String,
        title: String,
        photoUris: List<Uri>,
        preset: StoreProduct,
        aspectRatio: String,
        bpm: Int,
        durationSec: Int
    ): GeneratedPresetArtifacts = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val (width, height) = dimensionsForAspect(aspectRatio)
        val totalTimeMs = durationSec * 1000
        val clipDurationMs = (totalTimeMs / photoUris.size.coerceAtLeast(1)).coerceAtLeast(1000)

        val xmlBuilder = StringBuilder()
        xmlBuilder.appendLine("<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>")
        xmlBuilder.appendLine(
            "<scene title=\"${escapeXml(title)}\" width=\"$width\" height=\"$height\" " +
                "exportWidth=\"$width\" exportHeight=\"$height\" precompose=\"dynamicResolution\" " +
                "bgcolor=\"#ff07090f\" totalTime=\"$totalTimeMs\" fps=\"60\" amver=\"5.0.270\">"
        )

        photoUris.forEachIndexed { idx, _ ->
            val assetName = "media_${idx + 1}.jpg"
            xmlBuilder.appendLine(
                "  <media uri=\"amproj://media/$assetName\" filename=\"$assetName\" " +
                    "type=\"image/jpeg\" width=\"$width\" height=\"$height\" />"
            )
        }

        val effectId = when (preset.motionStyle) {
            MotionStyle.VELOCITY_WARP -> "com.alightcreative.effects.motionblur"
            MotionStyle.NEON_PRISM -> "com.alightcreative.effects.glow"
            MotionStyle.CYBER_GLITCH -> "com.alightcreative.effects.rgbshift"
            MotionStyle.LIQUID_3D -> "com.alightcreative.effects.displace"
            MotionStyle.VHS_DRIFT -> "com.alightcreative.effects.scanlines"
            MotionStyle.BEAT_SHAKE -> "com.alightcreative.effects.oscillate"
        }

        val centerX = width / 2f
        val centerY = height / 2f

        photoUris.forEachIndexed { idx, _ ->
            val startMs = idx * clipDurationMs
            val endMs = if (idx == photoUris.lastIndex) totalTimeMs else (idx + 1) * clipDurationMs
            val assetName = "media_${idx + 1}.jpg"
            val rotStart = if (idx % 2 == 0) "-2.5" else "2.5"
            val scalePeak = if (preset.motionStyle == MotionStyle.BEAT_SHAKE) "1.24,1.24" else "1.16,1.16"

            xmlBuilder.appendLine(
                "  <shape id=\"${100 + idx}\" label=\"Photo Layer ${idx + 1}\" " +
                    "startTime=\"$startMs\" endTime=\"$endMs\" fillType=\"media\" " +
                    "media=\"$assetName\" blending=\"normal\">"
            )
            xmlBuilder.appendLine("    <transform>")
            xmlBuilder.appendLine("      <location value=\"$centerX,$centerY,0.0\" />")
            xmlBuilder.appendLine("      <scale value=\"1.0,1.0\" />")
            xmlBuilder.appendLine("      <rotation value=\"0.0\" />")
            xmlBuilder.appendLine("    </transform>")
            xmlBuilder.appendLine("    <property name=\"scale\" type=\"vec2\">")
            xmlBuilder.appendLine("      <kf t=\"0.0\" v=\"1.0,1.0\" e=\"cubicBezier 0.22 1.0 0.36 1.0\" />")
            xmlBuilder.appendLine("      <kf t=\"0.48\" v=\"$scalePeak\" e=\"cubicBezier 0.65 0.0 0.35 1.0\" />")
            xmlBuilder.appendLine("      <kf t=\"1.0\" v=\"1.04,1.04\" />")
            xmlBuilder.appendLine("    </property>")
            xmlBuilder.appendLine("    <property name=\"rotation\" type=\"float\">")
            xmlBuilder.appendLine("      <kf t=\"0.0\" v=\"$rotStart\" e=\"cubicBezier 0.33 1.0 0.68 1.0\" />")
            xmlBuilder.appendLine("      <kf t=\"1.0\" v=\"0.0\" />")
            xmlBuilder.appendLine("    </property>")
            xmlBuilder.appendLine("    <effect id=\"$effectId\" locallyApplied=\"false\">")
            xmlBuilder.appendLine("      <property name=\"bpmSync\" type=\"float\" value=\"$bpm.0\" />")
            xmlBuilder.appendLine("      <property name=\"presetRef\" type=\"string\" value=\"${escapeXml(preset.id)}\" />")
            xmlBuilder.appendLine("    </effect>")
            xmlBuilder.appendLine("    <effect id=\"com.alightcreative.effects.tiles\" locallyApplied=\"false\">")
            xmlBuilder.appendLine("      <property name=\"mirror\" type=\"bool\" value=\"true\" />")
            xmlBuilder.appendLine("    </effect>")
            xmlBuilder.appendLine("  </shape>")
        }
        xmlBuilder.appendLine("</scene>")

        val xmlContent = xmlBuilder.toString()
        val xmlBytes = xmlContent.toByteArray(Charsets.UTF_8)
        val xmlFile = File(exportDir, "${projectSlug}.xml")
        FileOutputStream(xmlFile).use { it.write(xmlBytes) }

        // Package .amproj ZIP under the strict 5MB limit (5,242,880 bytes)
        val amprojFile = File(exportDir, "${projectSlug}_5mb.amproj")
        val maxImageBudget = (GeneratedPresetArtifacts.FIVE_MB_LIMIT_BYTES - xmlBytes.size - 16_384L)
            .coerceAtLeast(120_000L)
        val perPhotoBudget = (maxImageBudget / photoUris.size.coerceAtLeast(1)).coerceAtLeast(40_000L)

        ZipOutputStream(FileOutputStream(amprojFile)).use { zip ->
            zip.putNextEntry(ZipEntry("project.xml"))
            zip.write(xmlBytes)
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("manifest.json"))
            val manifest = """{"format":"motionvault_5mb_preset","presetId":"${preset.id}","bpm":$bpm,"aspect":"$aspectRatio","maxBytes":${GeneratedPresetArtifacts.FIVE_MB_LIMIT_BYTES}}"""
            zip.write(manifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            photoUris.forEachIndexed { idx, uri ->
                val jpegBytes = encodePhotoWithinBudget(context, uri, perPhotoBudget)
                zip.putNextEntry(ZipEntry("media/media_${idx + 1}.jpg"))
                zip.write(jpegBytes)
                zip.closeEntry()
            }
        }

        GeneratedPresetArtifacts(
            xmlFile = xmlFile,
            amprojFile = amprojFile,
            xmlContent = xmlContent,
            xmlSizeBytes = xmlFile.length(),
            amprojSizeBytes = amprojFile.length()
        )
    }

    fun dimensionsForAspect(aspectRatio: String): Pair<Int, Int> = when (aspectRatio) {
        "16:9" -> 1280 to 720
        "1:1" -> 1080 to 1080
        else -> 720 to 1280
    }

    private fun encodePhotoWithinBudget(context: Context, uri: Uri, maxBytes: Long): ByteArray {
        val decoded = decodeSampledBitmap(context, uri, 1080, 1080)
            ?: Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888)
        var quality = 86
        var outBytes: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            decoded.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            outBytes = stream.toByteArray()
            quality -= 12
        } while (outBytes.size > maxBytes && quality >= 30)
        decoded.recycle()
        return outBytes
    }

    fun decodeSampledBitmap(context: Context, uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var inSample = 1
            val (h, w) = boundsOpts.outHeight to boundsOpts.outWidth
            if (h > reqHeight || w > reqWidth) {
                val halfH = h / 2
                val halfW = w / 2
                while ((halfH / inSample) >= reqHeight && (halfW / inSample) >= reqWidth) {
                    inSample *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun escapeXml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
