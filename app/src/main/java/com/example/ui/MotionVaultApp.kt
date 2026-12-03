package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.StoreCatalog
import com.example.data.StoreRepository
import com.example.model.UiState
import com.example.payment.PaymentGatewayService
import com.example.ui.components.CartSheet
import com.example.ui.components.CheckoutSheet
import com.example.ui.components.ProductDetailSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltraViolet
import com.example.viewmodel.MotionVaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data object DiscoverRoute

@Serializable
data object StudioRoute

@Serializable
data object VaultRoute

@Serializable
data object ProfileRoute

private data class NavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTab(DiscoverRoute, "Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    NavTab(StudioRoute, "Studio", Icons.Rounded.MovieCreation, Icons.Outlined.MovieCreation, "nav_studio"),
    NavTab(VaultRoute, "Vault", Icons.Rounded.FolderSpecial, Icons.Outlined.FolderSpecial, "nav_vault"),
    NavTab(ProfileRoute, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun MotionVaultApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedMotionVaultShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Motion Creator",
                email = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedMotionVaultShell(
    currentUserId: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MotionVaultViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MotionVaultViewModel(
                    repository = StoreRepository(db),
                    paymentService = PaymentGatewayService(),
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    userEmail = email
                )
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val purchasesState by viewModel.purchasesState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()

    val storeUi by viewModel.storeUi.collectAsStateWithLifecycle()
    val checkoutUi by viewModel.checkoutUi.collectAsStateWithLifecycle()
    val studioUi by viewModel.studioUi.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var isCartSheetVisible by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val ownedProductIds = remember(purchasesState) {
        (purchasesState as? UiState.Success)?.data?.map { it.productId }?.toSet() ?: emptySet()
    }
    val cartItems = remember(cartState) {
        (cartState as? UiState.Success)?.data ?: emptyList()
    }
    val cartProductIds = remember(cartItems) {
        cartItems.map { it.productId }.toSet()
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        val useRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary,
                    modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricCyan,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = ElectricCyan.copy(alpha = 0.14f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            contentColor = TextPrimary,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan.copy(alpha = 0.14f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = DiscoverRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<DiscoverRoute> {
                            DiscoverScreen(
                                storeUi = storeUi,
                                ownedProductIds = ownedProductIds,
                                cartProductIds = cartProductIds,
                                onSelectCategory = viewModel::selectCategory,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onOpenProductDetail = viewModel::openProductDetail,
                                onAddToCart = viewModel::addToCart,
                                onInstantBuy = viewModel::startInstantCheckout,
                                onOpenStudio = { navigateTopLevel(StudioRoute) },
                                onOpenCart = { isCartSheetVisible = true }
                            )
                        }
                        composable<StudioRoute> {
                            StudioScreen(
                                studioUi = studioUi,
                                ownedProductIds = ownedProductIds,
                                onPhotosPicked = viewModel::setStudioPhotos,
                                onRemovePhoto = viewModel::removeStudioPhoto,
                                onSelectPreset = viewModel::selectStudioPreset,
                                onLockedPresetClick = viewModel::openProductDetail,
                                onUpdateTitle = viewModel::updateStudioTitle,
                                onUpdateAspectRatio = viewModel::updateStudioAspectRatio,
                                onUpdateBpm = viewModel::updateStudioBpm,
                                onUpdateDuration = viewModel::updateStudioDuration,
                                onGenerateClick = { viewModel.generateVideoAndPreset(context.applicationContext) }
                            )
                        }
                        composable<VaultRoute> {
                            VaultScreen(
                                purchasesState = purchasesState,
                                projectsState = projectsState,
                                ordersState = ordersState,
                                onApplyPresetInStudio = { presetId ->
                                    viewModel.selectStudioPreset(presetId)
                                    navigateTopLevel(StudioRoute)
                                },
                                onDeleteProject = viewModel::deleteStudioProject,
                                onExploreStore = { navigateTopLevel(DiscoverRoute) }
                            )
                        }
                        composable<ProfileRoute> {
                            ProfileScreen(
                                userProfileState = userProfileState,
                                displayName = displayName,
                                email = email,
                                ownedCount = ownedProductIds.size,
                                projectCount = (projectsState as? UiState.Success)?.data?.size ?: 0,
                                isStripeLive = viewModel.isStripeLiveConfigured,
                                isPayPalLive = viewModel.isPayPalLiveConfigured,
                                onSelectPreferredGateway = viewModel::updatePreferredGateway,
                                onSignOutClick = {
                                    GoogleAuthHelper.signOut(credentialManager, scope)
                                }
                            )
                        }
                    }

                    // Floating Cart Pill when items are waiting in cart on Discover
                    val showCartPill = cartItems.isNotEmpty() && currentDest?.hasRoute(DiscoverRoute::class) == true
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showCartPill,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        val cartTotalCents = cartItems.mapNotNull { StoreCatalog.findById(it.productId)?.priceCents }.sum()
                        val cartTotalLabel = "$${String.format(Locale.US, "%.2f", cartTotalCents / 100.0)}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(ObsidianSurfaceElevated, UltraViolet.copy(alpha = 0.35f)))
                                )
                                .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                .clickable { isCartSheetVisible = true }
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                .testTag("floating_cart_pill"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = ElectricCyan)
                                Column {
                                    Text("${cartItems.size} item(s) in Cart", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Tap to pay with Stripe or PayPal", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                            Text(cartTotalLabel, style = MaterialTheme.typography.titleLarge, color = AcidLime)
                        }
                    }
                }
            }
        }
    }

    storeUi.detailProduct?.let { detail ->
        ProductDetailSheet(
            product = detail,
            isOwned = detail.id in ownedProductIds,
            isInCart = detail.id in cartProductIds,
            onDismiss = viewModel::closeProductDetail,
            onAddToCart = { viewModel.addToCart(detail) },
            onInstantBuy = { viewModel.startInstantCheckout(detail) },
            onUseInStudio = {
                viewModel.selectStudioPreset(detail.id)
                viewModel.closeProductDetail()
                navigateTopLevel(StudioRoute)
            }
        )
    }

    if (isCartSheetVisible) {
        CartSheet(
            cartItems = cartItems,
            onDismiss = { isCartSheetVisible = false },
            onRemoveItem = viewModel::removeFromCart,
            onCheckoutClick = { viewModel.startCartCheckout(cartItems) }
        )
    }

    if (checkoutUi.isVisible) {
        CheckoutSheet(
            state = checkoutUi,
            userEmail = email,
            isStripeLive = viewModel.isStripeLiveConfigured,
            isPayPalLive = viewModel.isPayPalLiveConfigured,
            onDismiss = viewModel::dismissCheckout,
            onSelectGateway = viewModel::selectCheckoutGateway,
            onUpdateCard = viewModel::updateCardInput,
            onUpdatePayPalEmail = viewModel::updatePayPalEmail,
            onPayClick = { viewModel.submitPayment(email) }
        )
    }
}
