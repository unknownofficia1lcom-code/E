package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.PaymentGateway
import com.example.payment.CardFormInput
import com.example.payment.PaymentStep
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PayPalBlue
import com.example.ui.theme.StripeIndigo
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CheckoutUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
    state: CheckoutUiState,
    userEmail: String,
    isStripeLive: Boolean,
    isPayPalLive: Boolean,
    onDismiss: () -> Unit,
    onSelectGateway: (PaymentGateway) -> Unit,
    onUpdateCard: ((CardFormInput) -> CardFormInput) -> Unit,
    onUpdatePayPalEmail: (String) -> Unit,
    onPayClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = SuccessMint)
                    Text(
                        text = "Encrypted Checkout",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                Text(
                    text = state.formattedTotal,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyan
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val isTestMode = when (state.gateway) {
                PaymentGateway.STRIPE -> !isStripeLive
                PaymentGateway.PAYPAL -> !isPayPalLive
            }

            if (isTestMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AcidLime.copy(alpha = 0.12f))
                        .border(1.dp, AcidLime.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = AcidLime,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Test Gateway Mode active (configure live Stripe/PayPal keys in AI Studio Secrets for real charges).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AcidLime
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Order Summary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurfaceElevated)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.title} (${item.category.badgeLabel})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = item.formattedPrice,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }
                HorizontalDivider(color = ObsidianBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total (USD)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(state.formattedTotal, style = MaterialTheme.typography.titleMedium, color = AcidLime)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment Gateway Selector
            Text("Payment Method", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GatewayOptionCard(
                    title = "Stripe Card",
                    subtitle = "Visa • MC • Amex",
                    accentColor = StripeIndigo,
                    selected = state.gateway == PaymentGateway.STRIPE,
                    onClick = { onSelectGateway(PaymentGateway.STRIPE) },
                    icon = Icons.Rounded.CreditCard,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gateway_stripe_card")
                )
                GatewayOptionCard(
                    title = "PayPal Express",
                    subtitle = "One-Tap Wallet",
                    accentColor = PayPalBlue,
                    selected = state.gateway == PaymentGateway.PAYPAL,
                    onClick = { onSelectGateway(PaymentGateway.PAYPAL) },
                    icon = Icons.Rounded.AccountBalanceWallet,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gateway_paypal_card")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = state.paymentStep,
                label = "checkoutStep"
            ) { step ->
                when (step) {
                    is PaymentStep.Succeeded -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SuccessMint.copy(alpha = 0.12f))
                                .border(1.dp, SuccessMint.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(SuccessMint.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Payment Confirmed",
                                    tint = SuccessMint,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Text(
                                text = "Transaction Verified",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Ref: ${step.transactionRef} • ${step.lastFour}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessMint
                            )
                            Text(
                                text = "All XML files, 5MB presets & packs are now unlocked in your Vault and Studio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("checkout_done_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SuccessMint,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Text("Done • Go to Vault")
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (state.gateway == PaymentGateway.STRIPE) {
                                OutlinedTextField(
                                    value = state.cardInput.cardholderName,
                                    onValueChange = { v -> onUpdateCard { it.copy(cardholderName = v) } },
                                    label = { Text("Cardholder Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("stripe_name_input")
                                )
                                OutlinedTextField(
                                    value = state.cardInput.cardNumber,
                                    onValueChange = { v ->
                                        val digits = v.filter { it.isDigit() }.take(16)
                                        onUpdateCard { it.copy(cardNumber = digits) }
                                    },
                                    label = { Text("Card Number (Test: 4242...4242)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("stripe_card_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.cardInput.expiryMmYy,
                                        onValueChange = { v ->
                                            val digits = v.filter { it.isDigit() }.take(4)
                                            onUpdateCard { it.copy(expiryMmYy = digits) }
                                        },
                                        label = { Text("MMYY (e.g. 1229)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stripe_expiry_input")
                                    )
                                    OutlinedTextField(
                                        value = state.cardInput.cvc,
                                        onValueChange = { v ->
                                            val digits = v.filter { it.isDigit() }.take(4)
                                            onUpdateCard { it.copy(cvc = digits) }
                                        },
                                        label = { Text("CVC") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(0.8f)
                                            .testTag("stripe_cvc_input")
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = state.payPalEmail.ifBlank { userEmail },
                                    onValueChange = onUpdatePayPalEmail,
                                    label = { Text("PayPal Account Email") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("paypal_email_input")
                                )
                                Text(
                                    text = "PayPal Express will authorize ${state.formattedTotal} and unlock digital files immediately.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }

                            AnimatedVisibility(visible = step is PaymentStep.Failed) {
                                val errMsg = (step as? PaymentStep.Failed)?.reason.orEmpty()
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ErrorCoral
                                )
                            }

                            val isBusy = step is PaymentStep.Validating ||
                                step is PaymentStep.Authorizing3DS ||
                                step is PaymentStep.ConfirmingGateway

                            val statusLabel = when (step) {
                                PaymentStep.Validating -> "Validating details..."
                                PaymentStep.Authorizing3DS -> "Authorizing 3DS / Token..."
                                PaymentStep.ConfirmingGateway -> "Confirming with ${state.gateway.displayName}..."
                                else -> "Pay ${state.formattedTotal} with ${state.gateway.displayName}"
                            }

                            Button(
                                onClick = onPayClick,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("confirm_payment_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.gateway == PaymentGateway.STRIPE) StripeIndigo else PayPalBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Text(statusLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GatewayOptionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else ObsidianSurfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else ObsidianBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) accentColor else TextSecondary
        )
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
