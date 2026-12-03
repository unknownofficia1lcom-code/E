package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.PaymentGateway
import com.example.model.UiState
import com.example.model.UserProfile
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
import java.util.Locale

@Composable
fun ProfileScreen(
    userProfileState: UiState<UserProfile?>,
    displayName: String,
    email: String,
    ownedCount: Int,
    projectCount: Int,
    isStripeLive: Boolean,
    isPayPalLive: Boolean,
    onSelectPreferredGateway: (PaymentGateway) -> Unit,
    onSignOutClick: () -> Unit
) {
    val profile = (userProfileState as? UiState.Success)?.data
    val preferred = PaymentGateway.fromRaw(profile?.preferredGateway)
    val totalSpent = "$${String.format(Locale.US, "%.2f", (profile?.totalSpentCents ?: 0L) / 100.0)}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("CREATOR ACCOUNT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        Text("Profile & Gateways", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)

        // Account Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianSurfaceElevated)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Profile Avatar",
                    tint = ElectricCyan,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile?.displayName?.ifBlank { displayName } ?: displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = profile?.email?.ifBlank { email } ?: email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Telemetry Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile("OWNED", "$ownedCount", ElectricCyan, Modifier.weight(1f))
            MetricTile("EXPORTS", "$projectCount", AcidLime, Modifier.weight(1f))
            MetricTile("SPENT", totalSpent, SuccessMint, Modifier.weight(1f))
        }

        // Preferred Gateway Settings
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianSurfaceElevated)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Default Payment Gateway", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GatewayBadgeTile(
                    title = "Stripe",
                    status = if (isStripeLive) "Live Key Active" else "Test Gateway Mode",
                    accent = StripeIndigo,
                    selected = preferred == PaymentGateway.STRIPE,
                    icon = Icons.Rounded.CreditCard,
                    onClick = { onSelectPreferredGateway(PaymentGateway.STRIPE) },
                    modifier = Modifier.weight(1f).testTag("pref_gateway_stripe")
                )
                GatewayBadgeTile(
                    title = "PayPal",
                    status = if (isPayPalLive) "Live Client Active" else "Sandbox Mode",
                    accent = PayPalBlue,
                    selected = preferred == PaymentGateway.PAYPAL,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    onClick = { onSelectPreferredGateway(PaymentGateway.PAYPAL) },
                    modifier = Modifier.weight(1f).testTag("pref_gateway_paypal")
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SuccessMint, modifier = Modifier.size(16.dp))
                Text(
                    text = "API keys are managed via AI Studio Secrets (never stored in Firestore).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        Button(
            onClick = onSignOutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("sign_out_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ErrorCoral.copy(alpha = 0.16f),
                contentColor = ErrorCoral
            )
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out")
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun GatewayBadgeTile(
    title: String,
    status: String,
    accent: Color,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else ObsidianSurface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else ObsidianBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = title, tint = if (selected) accent else TextSecondary)
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(status, style = MaterialTheme.typography.labelSmall, color = if (selected) accent else TextSecondary)
    }
}
