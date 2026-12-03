package com.example.data

import com.example.R
import com.example.model.MotionStyle
import com.example.model.ProductCategory
import com.example.model.StoreProduct

object StoreCatalog {

    val products: List<StoreProduct> = listOf(
        StoreProduct(
            id = "preset_neon_kenburns_free",
            title = "Neon Drift Starter 5MB",
            subtitle = "Free Studio Starter • 5MB Verified",
            description = "Complimentary Alight Motion 5MB preset tuned for rapid photo-to-reel edits. Includes elastic zoom curves, cyan rim glow, and 60fps smooth easing.",
            category = ProductCategory.PRESET_5MB,
            priceCents = 0L,
            fileSizeMb = 1.4,
            fps = 60,
            aspectRatio = "9:16",
            layerCount = 6,
            bpm = 124,
            effects = listOf("Tiles Mirror", "Cyan Rim Glow", "Elastic Zoom", "Motion Blur"),
            badgeText = "FREE STARTER",
            artworkResId = R.drawable.img_preset_5mb,
            motionStyle = MotionStyle.NEON_PRISM,
            xmlTemplate = buildSampleXml("Neon Drift Starter", 1080, 1920, 60, 124, "com.alightcreative.effects.glow"),
            isFeatured = true
        ),
        StoreProduct(
            id = "preset_cyber_velocity_5mb",
            title = "Cyber Velocity 5MB Pro",
            subtitle = "Beat-Synced Time Remap • 3.8 MB",
            description = "Flagship 5MB-capped Alight Motion preset with custom cubic-bezier velocity graphs, whip-pan transitions, and RGB split hits.",
            category = ProductCategory.PRESET_5MB,
            priceCents = 899L,
            fileSizeMb = 3.8,
            fps = 60,
            aspectRatio = "9:16",
            layerCount = 14,
            bpm = 140,
            effects = listOf("Time Remap", "RGB Split", "Whip Pan", "Directional Blur"),
            badgeText = "TOP SELLER",
            artworkResId = R.drawable.img_preset_5mb,
            motionStyle = MotionStyle.VELOCITY_WARP,
            xmlTemplate = buildSampleXml("Cyber Velocity 5MB Pro", 1080, 1920, 60, 140, "com.alightcreative.effects.rgbshift"),
            isFeatured = true
        ),
        StoreProduct(
            id = "preset_liquid_prism_5mb",
            title = "Liquid Prism Loop 5MB",
            subtitle = "3D Chrome Reflection • 4.6 MB",
            description = "Seamless 3D orbit tilt and iridescent lens flare preset under the 5MB Alight Motion import ceiling. Engineered for portrait & product showcases.",
            category = ProductCategory.PRESET_5MB,
            priceCents = 1199L,
            fileSizeMb = 4.6,
            fps = 60,
            aspectRatio = "9:16",
            layerCount = 18,
            bpm = 128,
            effects = listOf("3D Flip", "Turbulent Displace", "Prism Flare", "Vignette"),
            badgeText = "4.6 MB / 5 MB",
            artworkResId = R.drawable.img_preset_5mb,
            motionStyle = MotionStyle.LIQUID_3D,
            xmlTemplate = buildSampleXml("Liquid Prism Loop", 1080, 1920, 60, 128, "com.alightcreative.effects.displace"),
            isFeatured = false
        ),
        StoreProduct(
            id = "preset_anime_impact_5mb",
            title = "AMV Impact Shake 5MB",
            subtitle = "Hard Beat Shake + Flash • 2.9 MB",
            description = "Punchy anime-style impact shakes, exposure flashes, and heavy motion blur packaged cleanly at 2.9 MB for instant mobile import.",
            category = ProductCategory.PRESET_5MB,
            priceCents = 699L,
            fileSizeMb = 2.9,
            fps = 60,
            aspectRatio = "1:1",
            layerCount = 11,
            bpm = 152,
            effects = listOf("Oscillate Shake", "Exposure Flash", "Motion Blur", "Edge Glow"),
            badgeText = "152 BPM",
            artworkResId = R.drawable.img_preset_5mb,
            motionStyle = MotionStyle.BEAT_SHAKE,
            xmlTemplate = buildSampleXml("AMV Impact Shake", 1080, 1080, 60, 152, "com.alightcreative.effects.oscillate"),
            isFeatured = false
        ),
        StoreProduct(
            id = "xml_3d_camera_spin",
            title = "3D Camera Spin XML",
            subtitle = "Null-Parented Orbit Rig • 0.8 MB",
            description = "Clean multi-layer Alight Motion XML project featuring null-object 3D camera rigs, Z-depth parallax photo planes, and effortless photo replacement.",
            category = ProductCategory.XML_FILE,
            priceCents = 799L,
            fileSizeMb = 0.8,
            fps = 60,
            aspectRatio = "9:16",
            layerCount = 16,
            bpm = 130,
            effects = listOf("3D Camera", "Null Rig", "Z-Parallax", "Smooth Easing"),
            badgeText = "XML RIG",
            artworkResId = R.drawable.img_xml_pack,
            motionStyle = MotionStyle.LIQUID_3D,
            xmlTemplate = buildSampleXml("3D Camera Spin XML", 1080, 1920, 60, 130, "com.alightcreative.effects.transform3d"),
            isFeatured = true
        ),
        StoreProduct(
            id = "xml_kinetic_type_beat",
            title = "Kinetic Type Beat-Sync XML",
            subtitle = "Typography + Photo Cuts • 1.1 MB",
            description = "Ultra-sharp kinetic text reveals paired with high-contrast photo masks. Built for viral edits, music visualizers, and creator promos.",
            category = ProductCategory.XML_FILE,
            priceCents = 599L,
            fileSizeMb = 1.1,
            fps = 60,
            aspectRatio = "16:9",
            layerCount = 22,
            bpm = 126,
            effects = listOf("Text Transform", "Strobe Mask", "Linear Streak", "Shadow Drop"),
            badgeText = "60 FPS XML",
            artworkResId = R.drawable.img_xml_pack,
            motionStyle = MotionStyle.CYBER_GLITCH,
            xmlTemplate = buildSampleXml("Kinetic Type Beat-Sync", 1920, 1080, 60, 126, "com.alightcreative.effects.streak"),
            isFeatured = false
        ),
        StoreProduct(
            id = "xml_whip_pan_car",
            title = "Car Edit Whip-Pan XML",
            subtitle = "Speed Ramp + Lens Blur • 0.6 MB",
            description = "Automotive reel XML template with high-G lateral whip transitions, radial speed blur, and darkroom teal-orange LUT curve.",
            category = ProductCategory.XML_FILE,
            priceCents = 649L,
            fileSizeMb = 0.6,
            fps = 60,
            aspectRatio = "9:16",
            layerCount = 12,
            bpm = 136,
            effects = listOf("Whip Pan", "Radial Blur", "Speed Curve", "Color Grade"),
            badgeText = "ULTRA LIGHT",
            artworkResId = R.drawable.img_xml_pack,
            motionStyle = MotionStyle.VELOCITY_WARP,
            xmlTemplate = buildSampleXml("Car Edit Whip-Pan", 1080, 1920, 60, 136, "com.alightcreative.effects.radialblur"),
            isFeatured = false
        ),
        StoreProduct(
            id = "xml_vhs_retro_drift",
            title = "Analog VHS Drift XML",
            subtitle = "Chromatic Aberration + Grain • 1.3 MB",
            description = "Warm 90s camcorder drift XML with subtle scanline jitter, phosphor bloom, and nostalgic photo slideshow crossfades.",
            category = ProductCategory.XML_FILE,
            priceCents = 499L,
            fileSizeMb = 1.3,
            fps = 30,
            aspectRatio = "9:16",
            layerCount = 9,
            bpm = 96,
            effects = listOf("VHS Scanlines", "Chromatic Shift", "Film Grain", "Warm LUT"),
            badgeText = "RETRO XML",
            artworkResId = R.drawable.img_xml_pack,
            motionStyle = MotionStyle.VHS_DRIFT,
            xmlTemplate = buildSampleXml("Analog VHS Drift", 1080, 1920, 30, 96, "com.alightcreative.effects.scanlines"),
            isFeatured = false
        ),
        StoreProduct(
            id = "app_motion_luts_suite",
            title = "MotionLUTs Pro Suite",
            subtitle = "80+ Darkroom Color Grades • App Pack",
            description = "Complete mobile color grading pack featuring 80 cinematic 3D LUTs, skin-tone protectors, and neon cyber profiles for Alight Motion & reels.",
            category = ProductCategory.APP_PRODUCT,
            priceCents = 1499L,
            fileSizeMb = 42.0,
            fps = 60,
            aspectRatio = "Universal",
            layerCount = 80,
            bpm = 120,
            effects = listOf("3D LUT Engine", "Neon Halation", "Teal & Magenta", "HDR Tone Map"),
            badgeText = "APP SUITE",
            artworkResId = R.drawable.img_app_product,
            motionStyle = MotionStyle.NEON_PRISM,
            xmlTemplate = buildSampleXml("MotionLUTs Pro Suite", 1080, 1920, 60, 120, "com.alightcreative.effects.lut"),
            isFeatured = true
        ),
        StoreProduct(
            id = "app_optical_flow_pack",
            title = "60FPS Optical Flow Kit",
            subtitle = "Motion Interpolation Bundle • App Pack",
            description = "App product bundle with custom motion-curve presets, easing graph libraries, and frame-blending XML helpers for buttery-smooth edits.",
            category = ProductCategory.APP_PRODUCT,
            priceCents = 1899L,
            fileSizeMb = 18.5,
            fps = 60,
            aspectRatio = "Universal",
            layerCount = 35,
            bpm = 132,
            effects = listOf("Graph Library", "Frame Blend", "Ease Curves", "Velocity Presets"),
            badgeText = "PRO TOOLKIT",
            artworkResId = R.drawable.img_app_product,
            motionStyle = MotionStyle.VELOCITY_WARP,
            xmlTemplate = buildSampleXml("Optical Flow Kit", 1080, 1920, 60, 132, "com.alightcreative.effects.motionblur"),
            isFeatured = false
        ),
        StoreProduct(
            id = "app_sfx_beat_drops",
            title = "SFX Beat Drop Vault",
            subtitle = "120+ Whooshes, Risers & Hits • App Pack",
            description = "Studio-mastered WAV sound effects pack designed for Alight Motion transitions: sub-bass drops, metallic risers, shutter clicks, and glitch hits.",
            category = ProductCategory.APP_PRODUCT,
            priceCents = 1299L,
            fileSizeMb = 64.0,
            fps = 60,
            aspectRatio = "Audio/WAV",
            layerCount = 120,
            bpm = 140,
            effects = listOf("Sub Drops", "Whoosh Hits", "Glitch Stems", "BPM Loops"),
            badgeText = "120+ SFX",
            artworkResId = R.drawable.img_app_product,
            motionStyle = MotionStyle.BEAT_SHAKE,
            xmlTemplate = buildSampleXml("SFX Beat Drop Vault", 1080, 1920, 60, 140, "com.alightcreative.effects.audio"),
            isFeatured = false
        ),
        StoreProduct(
            id = "app_creator_fonts_overlays",
            title = "Cyber Overlays & HUD App Pack",
            subtitle = "4K Viewfinders, Grids & Fonts • App Pack",
            description = "Modular HUD overlays, cyberpunk viewfinder frames, and bold display typography assets engineered for high-retention short-form edits.",
            category = ProductCategory.APP_PRODUCT,
            priceCents = 999L,
            fileSizeMb = 28.0,
            fps = 60,
            aspectRatio = "Universal",
            layerCount = 48,
            bpm = 128,
            effects = listOf("HUD Frames", "Grid Masks", "Light Leaks", "Title Cards"),
            badgeText = "CREATOR PACK",
            artworkResId = R.drawable.img_app_product,
            motionStyle = MotionStyle.CYBER_GLITCH,
            xmlTemplate = buildSampleXml("Cyber Overlays & HUD", 1080, 1920, 60, 128, "com.alightcreative.effects.glow"),
            isFeatured = false
        )
    )

    fun findById(id: String): StoreProduct? = products.firstOrNull { it.id == id }

    private fun buildSampleXml(
        title: String,
        width: Int,
        height: Int,
        fps: Int,
        bpm: Int,
        primaryEffectId: String
    ): String = """
        <?xml version='1.0' encoding='UTF-8' standalone='yes' ?>
        <scene title="$title" width="$width" height="$height" exportWidth="$width" exportHeight="$height" precompose="dynamicResolution" bgcolor="#ff07090f" totalTime="8000" fps="$fps" modifiedTime="1764774000000" amver="5.0.270">
          <media uri="content://motionvault/media/photo_slot_1" filename="photo_01.jpg" type="image/jpeg" width="$width" height="$height" />
          <shape id="101" label="Hero Motion Layer" startTime="0" endTime="8000" fillType="media" media="photo_slot_1" blending="normal">
            <transform>
              <location value="540.0,960.0,0.0" />
              <scale value="1.0,1.0" />
              <rotation value="0.0" />
            </transform>
            <property name="scale" type="vec2">
              <kf t="0.0" v="1.0,1.0" e="cubicBezier 0.22 1.0 0.36 1.0" />
              <kf t="0.5" v="1.18,1.18" e="cubicBezier 0.65 0.0 0.35 1.0" />
              <kf t="1.0" v="1.02,1.02" />
            </property>
            <effect id="$primaryEffectId" locallyApplied="false">
              <property name="intensity" type="float" value="0.82" />
              <property name="bpmSync" type="float" value="$bpm.0" />
            </effect>
            <effect id="com.alightcreative.effects.motionblur" locallyApplied="false">
              <property name="tune" type="float" value="1.15" />
            </effect>
          </shape>
        </scene>
    """.trimIndent()
}
