package com.example.ui.screens

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StoreCatalog
import com.example.model.OrderRecord
import com.example.model.ProductCategory
import com.example.model.PurchaseRecord
import com.example.model.StudioProject
import com.example.model.UiState
import com.example.ui.components.XmlInspectorDialog
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PayPalBlue
import com.example.ui.theme.StripeIndigo
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.util.Locale

@Composable
fun VaultScreen(
    purchasesState: UiState<List<PurchaseRecord>>,
    projectsState: UiState<List<StudioProject>>,
    ordersState: UiState<List<OrderRecord>>,
    onApplyPresetInStudio: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onExploreStore: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectXml by remember { mutableStateOf<Pair<String, String>?>(null) }
    var videoToPlay by remember { mutableStateOf<StudioProject?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("CLOUD SYNCED LIBRARY", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        Text("My Vault", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Assets", "Studio Exports", "Receipts").forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = ObsidianBg,
                        containerColor = ObsidianSurfaceElevated
                    ),
                    modifier = Modifier.testTag("vault_tab_$idx")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                when (purchasesState) {
                    UiState.Loading -> LoadingBox()
                    is UiState.Error -> ErrorBox(purchasesState.message)
                    is UiState.Success -> {
                        val items = purchasesState.data
                        if (items.isEmpty()) {
                            EmptyVaultBox(
                                icon = Icons.Rounded.Inventory2,
                                title = "No unlocked packs yet",
                                subtitle = "Claim the free Neon Drift 5MB preset or purchase XML files & app products in the Store.",
                                ctaLabel = "Browse Store",
                                onCta = onExploreStore
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(items, key = { it.id }) { purchase ->
                                    val product = StoreCatalog.findById(purchase.productId)
                                    val category = ProductCategory.fromRaw(purchase.category)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(ObsidianSurfaceElevated)
                                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = category.badgeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AcidLime
                                            )
                                            Text(
                                                text = "Ref: ${purchase.transactionRef.take(16)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = purchase.productTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (product != null) {
                                                OutlinedButton(
                                                    onClick = { inspectXml = product.title to product.xmlTemplate },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("XML")
                                                }
                                                Button(
                                                    onClick = { onApplyPresetInStudio(product.id) },
                                                    modifier = Modifier.weight(1.2f).height(48.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = ElectricCyan,
                                                        contentColor = ObsidianBg
                                                    )
                                                ) {
                                                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Open in Studio")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                when (projectsState) {
                    UiState.Loading -> LoadingBox()
                    is UiState.Error -> ErrorBox(projectsState.message)
                    is UiState.Success -> {
                        val projects = projectsState.data
                        if (projects.isEmpty()) {
                            EmptyVaultBox(
                                icon = Icons.Rounded.MovieCreation,
                                title = "No Studio renders yet",
                                subtitle = "Upload photos in Motion Studio to generate an MP4 video, Alight Motion XML, and 5MB .amproj.",
                                ctaLabel = "Open Motion Studio",
                                onCta = { onApplyPresetInStudio("preset_neon_kenburns_free") }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(projects, key = { it.id }) { proj ->
                                    val mb = proj.amprojSizeBytes / (1024.0 * 1024.0)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(ObsidianSurfaceElevated)
                                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(proj.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                                Text(
                                                    text = "${proj.presetName} • ${proj.aspectRatio} • ${String.format(Locale.US, "%.2f", mb)} MB",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TextSecondary
                                                )
                                            }
                                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete project",
                                                    tint = ErrorCoral
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            val videoFile = File(proj.videoPath)
                                            val amprojFile = File(proj.amprojPath)
                                            if (videoFile.exists()) {
                                                Button(
                                                    onClick = { videoToPlay = proj },
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = AcidLime,
                                                        contentColor = ObsidianBg
                                                    )
                                                ) {
                                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Play MP4")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { inspectXml = proj.title to proj.xmlPreview },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("XML")
                                            }
                                            if (amprojFile.exists()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        shareExportFile(context, amprojFile, "application/zip", "Share 5MB Preset")
                                                    },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("5MB")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                when (ordersState) {
                    UiState.Loading -> LoadingBox()
                    is UiState.Error -> ErrorBox(ordersState.message)
                    is UiState.Success -> {
                        val orders = ordersState.data
                        if (orders.isEmpty()) {
                            EmptyVaultBox(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "No payment receipts yet",
                                subtitle = "Completed Stripe and PayPal transactions appear here with verified order references.",
                                ctaLabel = "Explore Store",
                                onCta = onExploreStore
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(orders, key = { it.id }) { order ->
                                    val isStripe = order.paymentMethod == "STRIPE"
                                    val totalFormatted = "$${String.format(Locale.US, "%.2f", order.subtotalCents / 100.0)}"
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(ObsidianSurfaceElevated)
                                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${order.paymentMethod} • ${order.gatewayStatus}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isStripe) StripeIndigo else PayPalBlue
                                            )
                                            Text(
                                                text = totalFormatted,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SuccessMint
                                            )
                                        }
                                        Text(
                                            text = "${order.itemCount} item(s) • ${order.lastFour}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Transaction: ${order.transactionRef}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectXml?.let { (title, xml) ->
        XmlInspectorDialog(title = title, xmlContent = xml, onDismiss = { inspectXml = null })
    }

    videoToPlay?.let { proj ->
        VideoPlayerDialog(project = proj, onDismiss = { videoToPlay = null })
    }
}

@Composable
private fun VideoPlayerDialog(project: StudioProject, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurfaceElevated
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(project.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close player", tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoPath(project.videoPath)
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = ElectricCyan)
    }
}

@Composable
private fun ErrorBox(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ErrorCoral.copy(alpha = 0.12f))
            .padding(18.dp)
    ) {
        Text("Sync Notice", style = MaterialTheme.typography.titleMedium, color = ErrorCoral)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun EmptyVaultBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCta: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(38.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onCta,
            modifier = Modifier.height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBg
            )
        ) {
            Text(ctaLabel)
        }
    }
}
