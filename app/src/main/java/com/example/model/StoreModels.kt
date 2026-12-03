package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(val displayName: String, val badgeLabel: String) {
    XML_FILE("XML Files", "XML"),
    PRESET_5MB("5MB Presets", "5MB PRESET"),
    APP_PRODUCT("App Products", "APP PACK");

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: XML_FILE
    }
}

enum class PaymentGateway(val displayName: String) {
    STRIPE("Stripe"),
    PAYPAL("PayPal");

    companion object {
        fun fromRaw(raw: String?): PaymentGateway =
            entries.firstOrNull { it.name == raw } ?: STRIPE
    }
}

enum class MotionStyle(
    val displayName: String,
    val effectSummary: String
) {
    VELOCITY_WARP("Velocity Warp", "Time-Remap + Elastic Zoom + Motion Blur"),
    NEON_PRISM("Neon Prism", "Cyan/Violet Rim Glow + 3D Orbit Tilt"),
    CYBER_GLITCH("Cyber Glitch", "RGB Split + Scanline Pulse + Beat Flash"),
    LIQUID_3D("Liquid 3D", "Smooth Pan + Perspective Skew + Specular Sweep"),
    VHS_DRIFT("VHS Drift", "Analog Grain + Warm Chromatic Drift"),
    BEAT_SHAKE("Beat Shake", "BPM Impact Shake + Whip-Pan Cut")
}

data class StoreProduct(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: ProductCategory,
    val priceCents: Long,
    val fileSizeMb: Double,
    val fps: Int,
    val aspectRatio: String,
    val layerCount: Int,
    val bpm: Int,
    val effects: List<String>,
    val badgeText: String,
    @DrawableRes val artworkResId: Int,
    val motionStyle: MotionStyle,
    val xmlTemplate: String,
    val isFeatured: Boolean = false
) {
    val isFree: Boolean get() = priceCents == 0L
    val formattedPrice: String
        get() = if (priceCents == 0L) "FREE" else "$${String.format(java.util.Locale.US, "%.2f", priceCents / 100.0)}"
    val formattedSize: String
        get() = "${String.format(java.util.Locale.US, "%.1f", fileSizeMb)} MB"
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredGateway: String = PaymentGateway.STRIPE.name,
    val totalSpentCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val category: String = ProductCategory.XML_FILE.name,
    val priceCents: Long = 0L,
    val paymentMethod: String = PaymentGateway.STRIPE.name,
    val transactionRef: String = "",
    val fileSizeMb: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productIds: List<String> = emptyList(),
    val subtotalCents: Long = 0L,
    val currency: String = "USD",
    val paymentMethod: String = PaymentGateway.STRIPE.name,
    val gatewayStatus: String = "SUCCEEDED",
    val transactionRef: String = "",
    val lastFour: String = "",
    val itemCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val presetId: String = "",
    val presetName: String = "",
    val aspectRatio: String = "9:16",
    val bpm: Long = 128L,
    val durationSec: Long = 8L,
    val photoCount: Long = 1L,
    val xmlSizeBytes: Long = 0L,
    val amprojSizeBytes: Long = 0L,
    val videoPath: String = "",
    val xmlPath: String = "",
    val amprojPath: String = "",
    val xmlPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
