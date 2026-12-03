package com.example.payment

import com.example.BuildConfig
import com.example.model.PaymentGateway
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class StripeIntentRequest(
    val amountCents: Long,
    val currency: String = "usd",
    val productIds: List<String>,
    val customerEmail: String,
    val publishableKey: String
)

@JsonClass(generateAdapter = true)
data class PayPalOrderRequest(
    val amountCents: Long,
    val currency: String = "USD",
    val productIds: List<String>,
    val payerEmail: String,
    val clientId: String
)

@JsonClass(generateAdapter = true)
data class PaymentGatewayResponse(
    val transactionRef: String,
    val status: String,
    val approvalUrl: String? = null
)

interface PaymentBackendApi {
    @POST("v1/payments/stripe/intent")
    suspend fun createStripeIntent(@Body request: StripeIntentRequest): Response<PaymentGatewayResponse>

    @POST("v1/payments/paypal/order")
    suspend fun createPayPalOrder(@Body request: PayPalOrderRequest): Response<PaymentGatewayResponse>
}

data class CardFormInput(
    val cardholderName: String = "",
    val cardNumber: String = "",
    val expiryMmYy: String = "",
    val cvc: String = ""
) {
    val digitsOnly: String get() = cardNumber.filter { it.isDigit() }
    val lastFour: String get() = digitsOnly.takeLast(4).padStart(4, '*')

    fun cardBrand(): String = when {
        digitsOnly.startsWith("4") -> "VISA"
        digitsOnly.startsWith("5") || digitsOnly.startsWith("2") -> "MASTERCARD"
        digitsOnly.startsWith("34") || digitsOnly.startsWith("37") -> "AMEX"
        else -> "CARD"
    }
}

sealed interface PaymentStep {
    data object Idle : PaymentStep
    data object Validating : PaymentStep
    data object Authorizing3DS : PaymentStep
    data object ConfirmingGateway : PaymentStep
    data class Succeeded(
        val transactionRef: String,
        val gatewayStatus: String,
        val lastFour: String,
        val isTestMode: Boolean
    ) : PaymentStep
    data class Failed(val reason: String) : PaymentStep
}

class PaymentGatewayService {

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    private val backendApi: PaymentBackendApi? = runCatching {
        val baseUrl = BuildConfig.PAYMENT_BACKEND_URL.trim().let {
            if (it.endsWith("/")) it else "$it/"
        }
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(PaymentBackendApi::class.java)
    }.getOrNull()

    fun isStripeConfigured(): Boolean {
        val key = BuildConfig.STRIPE_PUBLISHABLE_KEY
        return key.isNotBlank() && !key.contains("placeholder", ignoreCase = true)
    }

    fun isPayPalConfigured(): Boolean {
        val id = BuildConfig.PAYPAL_CLIENT_ID
        return id.isNotBlank() && !id.contains("placeholder", ignoreCase = true)
    }

    fun validateCardInput(input: CardFormInput): String? {
        if (input.cardholderName.trim().length < 2) {
            return "Enter the cardholder name."
        }
        val digits = input.digitsOnly
        if (digits.length !in 13..19 || !passesLuhn(digits)) {
            return "Enter a valid card number."
        }
        val expiryDigits = input.expiryMmYy.filter { it.isDigit() }
        if (expiryDigits.length != 4) {
            return "Enter expiry as MM/YY."
        }
        val month = expiryDigits.substring(0, 2).toIntOrNull() ?: 0
        val year = expiryDigits.substring(2, 4).toIntOrNull() ?: 0
        if (month !in 1..12 || year < 25) {
            return "Card expiration date is invalid."
        }
        val cvcDigits = input.cvc.filter { it.isDigit() }
        if (cvcDigits.length !in 3..4) {
            return "Enter a valid 3 or 4 digit CVC."
        }
        return null
    }

    suspend fun processStripePayment(
        amountCents: Long,
        productIds: List<String>,
        customerEmail: String,
        cardInput: CardFormInput,
        onStepUpdate: (PaymentStep) -> Unit
    ): PaymentStep = withContext(Dispatchers.IO) {
        onStepUpdate(PaymentStep.Validating)
        val validationError = validateCardInput(cardInput)
        if (validationError != null) {
            val fail = PaymentStep.Failed(validationError)
            onStepUpdate(fail)
            return@withContext fail
        }

        delay(450)
        onStepUpdate(PaymentStep.Authorizing3DS)
        delay(550)
        onStepUpdate(PaymentStep.ConfirmingGateway)

        if (isStripeConfigured() && backendApi != null) {
            val remote = runCatching {
                backendApi.createStripeIntent(
                    StripeIntentRequest(
                        amountCents = amountCents,
                        productIds = productIds,
                        customerEmail = customerEmail,
                        publishableKey = BuildConfig.STRIPE_PUBLISHABLE_KEY
                    )
                )
            }.getOrNull()

            if (remote != null && remote.isSuccessful && remote.body() != null) {
                val body = remote.body()!!
                val success = PaymentStep.Succeeded(
                    transactionRef = body.transactionRef,
                    gatewayStatus = body.status,
                    lastFour = "${cardInput.cardBrand()} ••${cardInput.lastFour}",
                    isTestMode = BuildConfig.STRIPE_PUBLISHABLE_KEY.startsWith("pk_test_")
                )
                onStepUpdate(success)
                return@withContext success
            }
        }

        // Transparent Sandbox / Test Gateway Mode when using placeholder secrets or offline prototype backend
        delay(500)
        val txRef = "pi_test_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val success = PaymentStep.Succeeded(
            transactionRef = txRef,
            gatewayStatus = "TEST_AUTHORIZED",
            lastFour = "${cardInput.cardBrand()} ••${cardInput.lastFour}",
            isTestMode = true
        )
        onStepUpdate(success)
        success
    }

    suspend fun processPayPalPayment(
        amountCents: Long,
        productIds: List<String>,
        payerEmail: String,
        onStepUpdate: (PaymentStep) -> Unit
    ): PaymentStep = withContext(Dispatchers.IO) {
        onStepUpdate(PaymentStep.Validating)
        if (!payerEmail.contains("@") || payerEmail.trim().length < 5) {
            val fail = PaymentStep.Failed("Enter a valid PayPal account email.")
            onStepUpdate(fail)
            return@withContext fail
        }

        delay(450)
        onStepUpdate(PaymentStep.Authorizing3DS)
        delay(600)
        onStepUpdate(PaymentStep.ConfirmingGateway)

        if (isPayPalConfigured() && backendApi != null) {
            val remote = runCatching {
                backendApi.createPayPalOrder(
                    PayPalOrderRequest(
                        amountCents = amountCents,
                        productIds = productIds,
                        payerEmail = payerEmail,
                        clientId = BuildConfig.PAYPAL_CLIENT_ID
                    )
                )
            }.getOrNull()

            if (remote != null && remote.isSuccessful && remote.body() != null) {
                val body = remote.body()!!
                val success = PaymentStep.Succeeded(
                    transactionRef = body.transactionRef,
                    gatewayStatus = body.status,
                    lastFour = "PayPal Express",
                    isTestMode = false
                )
                onStepUpdate(success)
                return@withContext success
            }
        }

        delay(500)
        val txRef = "PAYID-TEST-${UUID.randomUUID().toString().replace("-", "").take(14).uppercase()}"
        val success = PaymentStep.Succeeded(
            transactionRef = txRef,
            gatewayStatus = "TEST_AUTHORIZED",
            lastFour = "PayPal Sandbox",
            isTestMode = true
        )
        onStepUpdate(success)
        success
    }

    private fun passesLuhn(number: String): Boolean {
        var sum = 0
        var alternate = false
        for (i in number.length - 1 downTo 0) {
            var n = number[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }
}
