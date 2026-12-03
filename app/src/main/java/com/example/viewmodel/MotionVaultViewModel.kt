package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StoreCatalog
import com.example.data.StoreRepository
import com.example.model.CartItem
import com.example.model.OrderRecord
import com.example.model.PaymentGateway
import com.example.model.ProductCategory
import com.example.model.PurchaseRecord
import com.example.model.StoreProduct
import com.example.model.StudioProject
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.payment.CardFormInput
import com.example.payment.PaymentGatewayService
import com.example.payment.PaymentStep
import com.example.studio.AlightMotionXmlGenerator
import com.example.studio.PhotoToVideoEncoder
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class GeneratedStudioResult(
    val title: String,
    val presetName: String,
    val videoFile: File,
    val xmlFile: File,
    val amprojFile: File,
    val xmlContent: String,
    val xmlSizeBytes: Long,
    val amprojSizeBytes: Long
) {
    val amprojSizeMb: Double get() = amprojSizeBytes / (1024.0 * 1024.0)
}

data class StoreUiState(
    val selectedCategory: ProductCategory? = null,
    val searchQuery: String = "",
    val detailProduct: StoreProduct? = null
)

data class CheckoutUiState(
    val isVisible: Boolean = false,
    val items: List<StoreProduct> = emptyList(),
    val isFromCart: Boolean = false,
    val gateway: PaymentGateway = PaymentGateway.STRIPE,
    val cardInput: CardFormInput = CardFormInput(),
    val payPalEmail: String = "",
    val paymentStep: PaymentStep = PaymentStep.Idle
) {
    val subtotalCents: Long get() = items.sumOf { it.priceCents }
    val formattedTotal: String
        get() = "$${String.format(java.util.Locale.US, "%.2f", subtotalCents / 100.0)}"
}

data class StudioUiState(
    val selectedPhotos: List<Uri> = emptyList(),
    val selectedPresetId: String = "preset_neon_kenburns_free",
    val projectTitle: String = "Cyber Neon Reel",
    val aspectRatio: String = "9:16",
    val bpm: Int = 128,
    val durationSec: Int = 6,
    val isRendering: Boolean = false,
    val renderProgress: Float = 0f,
    val renderStage: String = "",
    val latestResult: GeneratedStudioResult? = null,
    val errorMessage: String? = null
)

class MotionVaultViewModel(
    private val repository: StoreRepository,
    private val paymentService: PaymentGatewayService,
    private val currentUserId: String,
    userDisplayName: String,
    userEmail: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("profile")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        repository.observeCart(currentUserId)
            .toUiState("cart")

    val purchasesState: StateFlow<UiState<List<PurchaseRecord>>> =
        repository.observePurchases(currentUserId)
            .toUiState("purchases")

    val ordersState: StateFlow<UiState<List<OrderRecord>>> =
        repository.observeOrders(currentUserId)
            .toUiState("orders")

    val projectsState: StateFlow<UiState<List<StudioProject>>> =
        repository.observeProjects(currentUserId)
            .toUiState("projects")

    private val _storeUi = MutableStateFlow(StoreUiState())
    val storeUi: StateFlow<StoreUiState> = _storeUi.asStateFlow()

    private val _checkoutUi = MutableStateFlow(
        CheckoutUiState(payPalEmail = userEmail)
    )
    val checkoutUi: StateFlow<CheckoutUiState> = _checkoutUi.asStateFlow()

    private val _studioUi = MutableStateFlow(StudioUiState())
    val studioUi: StateFlow<StudioUiState> = _studioUi.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val isStripeLiveConfigured: Boolean = paymentService.isStripeConfigured()
    val isPayPalLiveConfigured: Boolean = paymentService.isPayPalConfigured()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, userDisplayName, userEmail)
        }
    }

    fun selectCategory(category: ProductCategory?) {
        _storeUi.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        _storeUi.update { it.copy(searchQuery = query) }
    }

    fun openProductDetail(product: StoreProduct) {
        _storeUi.update { it.copy(detailProduct = product) }
    }

    fun closeProductDetail() {
        _storeUi.update { it.copy(detailProduct = null) }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun addToCart(product: StoreProduct) {
        viewModelScope.launch {
            if (product.isFree) {
                claimFreeProduct(product)
                return@launch
            }
            val result = repository.addToCart(currentUserId, product.id)
            _snackbarMessage.value = if (result.isSuccess) {
                "${product.title} added to cart"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Failed to add to cart"
            }
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            repository.removeFromCart(currentUserId, productId)
        }
    }

    fun claimFreeProduct(product: StoreProduct) {
        viewModelScope.launch {
            val res = repository.claimFreeProduct(currentUserId, product)
            _snackbarMessage.value = if (res.isSuccess) {
                "${product.title} unlocked in your Vault & Studio!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not unlock free preset"
            }
        }
    }

    fun startInstantCheckout(product: StoreProduct) {
        if (product.isFree) {
            claimFreeProduct(product)
            return
        }
        val preferred = (userProfileState.value as? UiState.Success)?.data?.preferredGateway
        _checkoutUi.update {
            it.copy(
                isVisible = true,
                items = listOf(product),
                isFromCart = false,
                gateway = PaymentGateway.fromRaw(preferred),
                paymentStep = PaymentStep.Idle
            )
        }
        closeProductDetail()
    }

    fun startCartCheckout(cartItems: List<CartItem>) {
        val products = cartItems.mapNotNull { StoreCatalog.findById(it.productId) }
        if (products.isEmpty()) {
            _snackbarMessage.value = "Your cart is empty"
            return
        }
        val preferred = (userProfileState.value as? UiState.Success)?.data?.preferredGateway
        _checkoutUi.update {
            it.copy(
                isVisible = true,
                items = products,
                isFromCart = true,
                gateway = PaymentGateway.fromRaw(preferred),
                paymentStep = PaymentStep.Idle
            )
        }
    }

    fun dismissCheckout() {
        _checkoutUi.update { it.copy(isVisible = false, paymentStep = PaymentStep.Idle) }
    }

    fun selectCheckoutGateway(gateway: PaymentGateway) {
        _checkoutUi.update { it.copy(gateway = gateway, paymentStep = PaymentStep.Idle) }
    }

    fun updateCardInput(transform: (CardFormInput) -> CardFormInput) {
        _checkoutUi.update { it.copy(cardInput = transform(it.cardInput)) }
    }

    fun updatePayPalEmail(email: String) {
        _checkoutUi.update { it.copy(payPalEmail = email) }
    }

    fun submitPayment(customerEmail: String) {
        val current = _checkoutUi.value
        if (current.items.isEmpty()) return
        if (current.paymentStep is PaymentStep.Validating ||
            current.paymentStep is PaymentStep.Authorizing3DS ||
            current.paymentStep is PaymentStep.ConfirmingGateway
        ) return

        viewModelScope.launch {
            val resultStep = when (current.gateway) {
                PaymentGateway.STRIPE -> paymentService.processStripePayment(
                    amountCents = current.subtotalCents,
                    productIds = current.items.map { it.id },
                    customerEmail = customerEmail.ifBlank { "buyer@motionvault.app" },
                    cardInput = current.cardInput,
                    onStepUpdate = { step ->
                        _checkoutUi.update { it.copy(paymentStep = step) }
                    }
                )
                PaymentGateway.PAYPAL -> paymentService.processPayPalPayment(
                    amountCents = current.subtotalCents,
                    productIds = current.items.map { it.id },
                    payerEmail = current.payPalEmail,
                    onStepUpdate = { step ->
                        _checkoutUi.update { it.copy(paymentStep = step) }
                    }
                )
            }

            if (resultStep is PaymentStep.Succeeded) {
                val cartIdsToClear = if (current.isFromCart) current.items.map { it.id } else emptyList()
                val dbResult = repository.completeOrderAndUnlock(
                    userId = currentUserId,
                    products = current.items,
                    cartProductIdsToClear = cartIdsToClear,
                    gateway = current.gateway,
                    gatewayStatus = resultStep.gatewayStatus,
                    transactionRef = resultStep.transactionRef,
                    lastFour = resultStep.lastFour
                )
                if (dbResult.isFailure) {
                    _checkoutUi.update {
                        it.copy(
                            paymentStep = PaymentStep.Failed(
                                dbResult.exceptionOrNull()?.localizedMessage ?: "Failed to record order"
                            )
                        )
                    }
                } else {
                    _snackbarMessage.value = "Unlocked ${current.items.size} item(s) in your Vault!"
                }
            }
        }
    }

    fun updatePreferredGateway(gateway: PaymentGateway) {
        viewModelScope.launch {
            val res = repository.updatePreferredGateway(currentUserId, gateway)
            if (res.isSuccess) {
                _snackbarMessage.value = "Default gateway set to ${gateway.displayName}"
            }
        }
    }

    // --- STUDIO ACTIONS ---

    fun setStudioPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _studioUi.update { it.copy(selectedPhotos = uris.take(8), errorMessage = null) }
    }

    fun removeStudioPhoto(uri: Uri) {
        _studioUi.update { state ->
            state.copy(selectedPhotos = state.selectedPhotos.filterNot { it == uri })
        }
    }

    fun selectStudioPreset(presetId: String) {
        val product = StoreCatalog.findById(presetId)
        _studioUi.update {
            it.copy(
                selectedPresetId = presetId,
                bpm = product?.bpm ?: it.bpm,
                aspectRatio = if (product?.aspectRatio in listOf("9:16", "16:9", "1:1")) {
                    product!!.aspectRatio
                } else {
                    it.aspectRatio
                }
            )
        }
    }

    fun updateStudioTitle(title: String) {
        _studioUi.update { it.copy(projectTitle = title.take(80)) }
    }

    fun updateStudioAspectRatio(ratio: String) {
        _studioUi.update { it.copy(aspectRatio = ratio) }
    }

    fun updateStudioBpm(bpm: Int) {
        _studioUi.update { it.copy(bpm = bpm.coerceIn(60, 200)) }
    }

    fun updateStudioDuration(sec: Int) {
        _studioUi.update { it.copy(durationSec = sec.coerceIn(3, 20)) }
    }

    fun generateVideoAndPreset(appContext: Context) {
        val state = _studioUi.value
        if (state.isRendering) return
        if (state.selectedPhotos.isEmpty()) {
            _studioUi.update { it.copy(errorMessage = "Upload at least 1 photo first to build your video & 5MB preset.") }
            return
        }
        val preset = StoreCatalog.findById(state.selectedPresetId) ?: StoreCatalog.products.first()
        val slug = "mv_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val title = state.projectTitle.trim().ifBlank { "${preset.title} Mix" }

        viewModelScope.launch {
            _studioUi.update {
                it.copy(
                    isRendering = true,
                    renderProgress = 0.05f,
                    renderStage = "Encoding H.264 MP4 frames...",
                    errorMessage = null
                )
            }
            try {
                val videoFile = PhotoToVideoEncoder.encodePhotosToMp4(
                    context = appContext.applicationContext,
                    projectSlug = slug,
                    photoUris = state.selectedPhotos,
                    motionStyle = preset.motionStyle,
                    aspectRatio = state.aspectRatio,
                    bpm = state.bpm,
                    durationSec = state.durationSec,
                    onProgress = { pct ->
                        _studioUi.update {
                            it.copy(
                                renderProgress = (pct * 0.72f).coerceIn(0.05f, 0.72f),
                                renderStage = "Rendering motion frames (${(pct * 100).toInt()}%)..."
                            )
                        }
                    }
                )

                _studioUi.update {
                    it.copy(
                        renderProgress = 0.80f,
                        renderStage = "Building Alight Motion XML & 5MB .amproj..."
                    )
                }

                val artifacts = AlightMotionXmlGenerator.generateXmlAndFiveMbPreset(
                    context = appContext.applicationContext,
                    projectSlug = slug,
                    title = title,
                    photoUris = state.selectedPhotos,
                    preset = preset,
                    aspectRatio = state.aspectRatio,
                    bpm = state.bpm,
                    durationSec = state.durationSec
                )

                _studioUi.update {
                    it.copy(
                        renderProgress = 0.94f,
                        renderStage = "Syncing creation to Cloud Vault..."
                    )
                }

                repository.saveStudioProject(
                    userId = currentUserId,
                    title = title,
                    presetId = preset.id,
                    presetName = preset.title,
                    aspectRatio = state.aspectRatio,
                    bpm = state.bpm,
                    durationSec = state.durationSec,
                    photoCount = state.selectedPhotos.size,
                    xmlSizeBytes = artifacts.xmlSizeBytes,
                    amprojSizeBytes = artifacts.amprojSizeBytes,
                    videoPath = videoFile.absolutePath,
                    xmlPath = artifacts.xmlFile.absolutePath,
                    amprojPath = artifacts.amprojFile.absolutePath,
                    xmlPreview = artifacts.xmlContent
                )

                _studioUi.update {
                    it.copy(
                        isRendering = false,
                        renderProgress = 1f,
                        renderStage = "Complete",
                        latestResult = GeneratedStudioResult(
                            title = title,
                            presetName = preset.title,
                            videoFile = videoFile,
                            xmlFile = artifacts.xmlFile,
                            amprojFile = artifacts.amprojFile,
                            xmlContent = artifacts.xmlContent,
                            xmlSizeBytes = artifacts.xmlSizeBytes,
                            amprojSizeBytes = artifacts.amprojSizeBytes
                        )
                    )
                }
                _snackbarMessage.value = "Video MP4, XML & 5MB Preset created!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Studio", "Render failed", e)
                _studioUi.update {
                    it.copy(
                        isRendering = false,
                        renderProgress = 0f,
                        renderStage = "",
                        errorMessage = e.localizedMessage ?: "Video creation failed"
                    )
                }
            }
        }
    }

    fun deleteStudioProject(projectId: String) {
        viewModelScope.launch {
            val res = repository.deleteStudioProject(currentUserId, projectId)
            if (res.isSuccess) {
                _snackbarMessage.value = "Project removed from Vault"
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "MotionVaultVM"
    }
}
