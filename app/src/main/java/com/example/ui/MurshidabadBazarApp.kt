package com.example.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.catalog.LocalCatalog
import com.example.data.model.AppDestination
import com.example.data.model.OrderStatus
import com.example.data.repository.FirestoreBazarRepository
import com.example.ui.auth.signOutUser
import com.example.ui.components.LocationPickerBottomSheet
import com.example.ui.components.OrderSuccessDialog
import com.example.ui.components.ProductDetailBottomSheet
import com.example.ui.screens.AdminPinScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsOrdersScreen
import com.example.util.toBengaliString
import com.example.viewmodel.BazarUiState
import com.example.viewmodel.BazarViewModel

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(AppDestination.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(AppDestination.CATEGORIES, R.string.nav_categories, Icons.Rounded.Category, Icons.Outlined.Category),
    NavItem(AppDestination.CART, R.string.nav_cart, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
    NavItem(AppDestination.NOTIFICATIONS, R.string.nav_notifications, Icons.Rounded.Notifications, Icons.Outlined.Notifications),
    NavItem(AppDestination.ADMIN, R.string.nav_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
)

@Composable
fun MurshidabadBazarApp(
    currentUserId: String
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BazarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val repo = FirestoreBazarRepository.create(app, currentUserId)
                BazarViewModel(app, repo)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(uiState.syncErrorBn) {
        uiState.syncErrorBn?.let { err ->
            snackbarHostState.showSnackbar(err)
        }
    }

    BackHandler(enabled = uiState.currentDestination != AppDestination.HOME) {
        viewModel.navigateTo(AppDestination.HOME)
    }

    val handleSignOut: () -> Unit = {
        signOutUser(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp
        val gridColumns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            val badgeCount = badgeCountFor(item.destination, uiState)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    NavBadgedIcon(
                                        icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${item.destination.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            val badgeCount = badgeCountFor(item.destination, uiState)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    NavBadgedIcon(
                                        icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("rail_${item.destination.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = uiState.currentDestination,
                        label = "main_nav_crossfade"
                    ) { destination ->
                        when (destination) {
                            AppDestination.HOME -> HomeScreen(
                                uiState = uiState,
                                columns = gridColumns,
                                onLocationClick = viewModel::openLocationSheet,
                                onNotificationClick = { viewModel.navigateTo(AppDestination.NOTIFICATIONS) },
                                onSignOutClick = handleSignOut,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSearchSubmit = { viewModel.openCategory(null) },
                                onCategoryClick = viewModel::openCategory,
                                onSeeAllClick = { viewModel.openCategory(null) },
                                onProductClick = viewModel::openProductDetail,
                                onAddToCart = { viewModel.addToCart(it) },
                                onUpdateQty = viewModel::updateQuantity
                            )

                            AppDestination.CATEGORIES -> CategoriesScreen(
                                uiState = uiState,
                                columns = gridColumns,
                                onCategorySelected = viewModel::selectCategoryFilter,
                                onSortSelected = viewModel::selectSortOption,
                                onSearchChange = viewModel::updateSearchQuery,
                                onProductClick = viewModel::openProductDetail,
                                onAddToCart = { viewModel.addToCart(it) },
                                onUpdateQty = viewModel::updateQuantity
                            )

                            AppDestination.CART -> CartScreen(
                                uiState = uiState,
                                onBrowseClick = { viewModel.openCategory(null) },
                                onUpdateQty = viewModel::updateQuantity,
                                onRemoveItem = viewModel::removeFromCart,
                                onClearCart = viewModel::clearCart,
                                onSelectDeliverySlot = viewModel::selectDeliverySlot,
                                onSelectPaymentMethod = viewModel::selectPaymentMethod,
                                onCustomerNameChange = viewModel::updateCustomerName,
                                onCustomerPhoneChange = viewModel::updateCustomerPhone,
                                onAddressChange = viewModel::updateAddressNote,
                                onApplyCoupon = viewModel::applyCouponCode,
                                onRemoveCoupon = viewModel::removeCoupon,
                                onPlaceOrder = viewModel::placeOrder
                            )

                            AppDestination.NOTIFICATIONS -> NotificationsOrdersScreen(
                                uiState = uiState,
                                onMarkNotificationRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onDeleteNotification = viewModel::deleteNotification,
                                onReorder = viewModel::reorder,
                                onBrowseClick = { viewModel.openCategory(null) }
                            )

                            AppDestination.ADMIN -> if (uiState.isAdminUnlocked) {
                                AdminScreen(
                                    uiState = uiState,
                                    onSaveProduct = viewModel::saveProduct,
                                    onToggleStock = viewModel::toggleProductStock,
                                    onDeleteProduct = viewModel::deleteProduct,
                                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                                    onLockPanel = viewModel::lockAdminPanel,
                                    onChangePin = viewModel::changeAdminPin
                                )
                            } else {
                                AdminPinScreen(
                                    isDefaultPin = uiState.isUsingDefaultAdminPin,
                                    errorTextBn = uiState.adminPinErrorBn,
                                    onPinEntered = viewModel::submitAdminPin,
                                    onClearError = viewModel::clearAdminPinError
                                )
                            }
                        }
                    }
                }
            }
        }

        uiState.selectedProduct?.let { product ->
            ProductDetailBottomSheet(
                product = product,
                onDismiss = viewModel::closeProductDetail,
                onAddToCart = { option -> viewModel.addToCart(product, option) }
            )
        }

        if (uiState.showLocationSheet) {
            LocationPickerBottomSheet(
                areas = LocalCatalog.deliveryAreas,
                selectedArea = uiState.selectedArea,
                onSelect = viewModel::selectDeliveryArea,
                onDismiss = viewModel::closeLocationSheet
            )
        }

        uiState.placedOrderDialog?.let { order ->
            OrderSuccessDialog(
                order = order,
                onViewOrders = { viewModel.dismissOrderDialog(navigateToOrders = true) },
                onContinueShopping = { viewModel.dismissOrderDialog(navigateToOrders = false) }
            )
        }
    }
}

private fun badgeCountFor(destination: AppDestination, uiState: BazarUiState): Int = when (destination) {
    AppDestination.CART -> uiState.totalCartQuantity
    AppDestination.NOTIFICATIONS -> uiState.unreadNotificationCount
    AppDestination.ADMIN -> uiState.countOrdersByStatus(OrderStatus.NEW)
    else -> 0
}

@Composable
private fun NavBadgedIcon(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int
) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Text(badgeCount.toBengaliString())
                }
            }
        }
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}
