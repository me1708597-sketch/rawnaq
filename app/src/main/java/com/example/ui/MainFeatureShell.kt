package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.CatalogDataSource
import com.example.data.StoreRepository
import com.example.model.UiState
import com.example.ui.auth.signOut
import com.example.ui.screens.AccountAndOrdersScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailScreen
import com.google.firebase.firestore.FirebaseFirestore

object StoreRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_CATALOG = "catalog"
    const val ROUTE_FAVORITES = "favorites"
    const val ROUTE_CART = "cart"
    const val ROUTE_ACCOUNT = "account"
    const val ROUTE_PRODUCT_DETAIL = "product_detail"
    const val ROUTE_ADMIN = "admin_dashboard"
}

private data class NavTabItem(
    val route: String,
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val storeTabs = listOf(
    NavTabItem(
        route = StoreRoutes.ROUTE_HOME,
        titleRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    NavTabItem(
        route = StoreRoutes.ROUTE_CATALOG,
        titleRes = R.string.nav_catalog,
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category,
        testTag = "nav_tab_catalog"
    ),
    NavTabItem(
        route = StoreRoutes.ROUTE_FAVORITES,
        titleRes = R.string.nav_favorites,
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_tab_favorites"
    ),
    NavTabItem(
        route = StoreRoutes.ROUTE_CART,
        titleRes = R.string.nav_cart,
        selectedIcon = Icons.Filled.ShoppingBag,
        unselectedIcon = Icons.Outlined.ShoppingBag,
        testTag = "nav_tab_cart"
    ),
    NavTabItem(
        route = StoreRoutes.ROUTE_ACCOUNT,
        titleRes = R.string.nav_account,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_tab_account"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFeatureShell(
    currentUserId: String,
    displayName: String,
    email: String?,
    onSignedOut: () -> Unit
) {
    val storeViewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    repository = StoreRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by storeViewModel.profileState.collectAsStateWithLifecycle()
    val cartState by storeViewModel.cartState.collectAsStateWithLifecycle()
    val favoritesState by storeViewModel.favoritesState.collectAsStateWithLifecycle()
    val ordersState by storeViewModel.ordersState.collectAsStateWithLifecycle()
    val allCategories by storeViewModel.allCategories.collectAsStateWithLifecycle()
    val activeCategories by storeViewModel.activeCategories.collectAsStateWithLifecycle()
    val allCatalogProducts by storeViewModel.allCatalogProducts.collectAsStateWithLifecycle()
    val activeCatalogProducts by storeViewModel.activeCatalogProducts.collectAsStateWithLifecycle()
    val filteredProducts by storeViewModel.filteredProducts.collectAsStateWithLifecycle()
    val selectedCategoryId by storeViewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val searchQuery by storeViewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by storeViewModel.sortOption.collectAsStateWithLifecycle()
    val favoriteIds by storeViewModel.favoriteProductIds.collectAsStateWithLifecycle()
    val cartPricing by storeViewModel.cartPricing.collectAsStateWithLifecycle()
    val isSubmitting by storeViewModel.isSubmitting.collectAsStateWithLifecycle()
    val isAdmin by storeViewModel.isAdmin.collectAsStateWithLifecycle()

    LaunchedEffect(storeViewModel) {
        storeViewModel.events.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: StoreRoutes.ROUTE_HOME
    val isFullScreenSubRoute =
        currentRoute.startsWith(StoreRoutes.ROUTE_PRODUCT_DETAIL) || currentRoute == StoreRoutes.ROUTE_ADMIN

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isFullScreenSubRoute) {
                    val topTitle = when (currentRoute) {
                        StoreRoutes.ROUTE_CATALOG -> stringResource(R.string.nav_catalog)
                        StoreRoutes.ROUTE_FAVORITES -> stringResource(R.string.nav_favorites)
                        StoreRoutes.ROUTE_CART -> stringResource(R.string.nav_cart)
                        StoreRoutes.ROUTE_ACCOUNT -> stringResource(R.string.nav_account)
                        else -> stringResource(R.string.app_name)
                    }
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = topTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        actions = {
                            if (isAdmin) {
                                FilledTonalButton(
                                    onClick = { navController.navigate(StoreRoutes.ROUTE_ADMIN) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .minimumInteractiveComponentSize()
                                        .height(38.dp)
                                        .testTag("topbar_admin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = "لوحة تحكم المتجر",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "لوحة التحكم",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail && !isFullScreenSubRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        storeTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val badgeCount = when (tab.route) {
                                StoreRoutes.ROUTE_CART -> cartPricing.totalItemCount
                                StoreRoutes.ROUTE_FAVORITES -> favoriteIds.size
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        label = stringResource(tab.titleRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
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
                if (useNavigationRail && !isFullScreenSubRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        storeTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val badgeCount = when (tab.route) {
                                StoreRoutes.ROUTE_CART -> cartPricing.totalItemCount
                                StoreRoutes.ROUTE_FAVORITES -> favoriteIds.size
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        label = stringResource(tab.titleRes),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = StoreRoutes.ROUTE_HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                    ) {
                        composable(StoreRoutes.ROUTE_HOME) {
                            val activeName = (profileState as? UiState.Success)?.data?.displayName ?: displayName
                            HomeScreen(
                                products = activeCatalogProducts,
                                categories = activeCategories,
                                favoriteIds = favoriteIds,
                                customerName = activeName,
                                isAdmin = isAdmin,
                                onOpenDashboardClick = { navController.navigate(StoreRoutes.ROUTE_ADMIN) },
                                onCategoryClick = { categoryId ->
                                    storeViewModel.selectCategory(categoryId)
                                    navigateToTab(StoreRoutes.ROUTE_CATALOG)
                                },
                                onExploreAllClick = {
                                    storeViewModel.selectCategory(null)
                                    navigateToTab(StoreRoutes.ROUTE_CATALOG)
                                },
                                onProductClick = { productId ->
                                    navController.navigate("${StoreRoutes.ROUTE_PRODUCT_DETAIL}/$productId")
                                },
                                onToggleFavorite = { product ->
                                    storeViewModel.toggleFavorite(product)
                                },
                                onQuickAddToCart = { product ->
                                    storeViewModel.addToCart(product, variantIndex = 0, quantity = 1)
                                },
                                onApplyPromoClick = { code ->
                                    storeViewModel.applyPromoCode(code)
                                    navigateToTab(StoreRoutes.ROUTE_CART)
                                }
                            )
                        }

                        composable(StoreRoutes.ROUTE_CATALOG) {
                            CatalogScreen(
                                products = filteredProducts,
                                categories = activeCategories,
                                selectedCategoryId = selectedCategoryId,
                                searchQuery = searchQuery,
                                sortOption = sortOption,
                                favoriteIds = favoriteIds,
                                onSearchChange = storeViewModel::updateSearchQuery,
                                onCategorySelected = storeViewModel::selectCategory,
                                onSortSelected = storeViewModel::selectSortOption,
                                onProductClick = { productId ->
                                    navController.navigate("${StoreRoutes.ROUTE_PRODUCT_DETAIL}/$productId")
                                },
                                onToggleFavorite = storeViewModel::toggleFavorite,
                                onQuickAddToCart = { product ->
                                    storeViewModel.addToCart(product, variantIndex = 0, quantity = 1)
                                }
                            )
                        }

                        composable(StoreRoutes.ROUTE_FAVORITES) {
                            FavoritesScreen(
                                favoritesState = favoritesState,
                                catalogProducts = activeCatalogProducts,
                                onExploreClick = { navigateToTab(StoreRoutes.ROUTE_CATALOG) },
                                onProductClick = { productId ->
                                    navController.navigate("${StoreRoutes.ROUTE_PRODUCT_DETAIL}/$productId")
                                },
                                onToggleFavorite = storeViewModel::toggleFavorite,
                                onQuickAddToCart = { product ->
                                    storeViewModel.addToCart(product, variantIndex = 0, quantity = 1)
                                }
                            )
                        }

                        composable(StoreRoutes.ROUTE_CART) {
                            CartScreen(
                                cartState = cartState,
                                catalogProducts = activeCatalogProducts,
                                pricing = cartPricing,
                                profile = (profileState as? UiState.Success)?.data,
                                fallbackName = displayName,
                                isSubmitting = isSubmitting,
                                onExploreClick = { navigateToTab(StoreRoutes.ROUTE_CATALOG) },
                                onProductClick = { productId ->
                                    navController.navigate("${StoreRoutes.ROUTE_PRODUCT_DETAIL}/$productId")
                                },
                                onUpdateQuantity = storeViewModel::updateCartQuantity,
                                onRemoveItem = storeViewModel::removeFromCart,
                                onApplyPromo = storeViewModel::applyPromoCode,
                                onPlaceOrder = { name, phone, city, address, paymentMethod, notes, onConfirmed ->
                                    storeViewModel.submitOrder(
                                        recipientName = name,
                                        phone = phone,
                                        city = city,
                                        addressLine = address,
                                        paymentMethod = paymentMethod,
                                        notes = notes,
                                        onOrderConfirmed = onConfirmed
                                    )
                                },
                                onViewOrdersClick = { navigateToTab(StoreRoutes.ROUTE_ACCOUNT) }
                            )
                        }

                        composable(StoreRoutes.ROUTE_ACCOUNT) {
                            AccountAndOrdersScreen(
                                profileState = profileState,
                                ordersState = ordersState,
                                fallbackName = displayName,
                                fallbackEmail = email,
                                isAdmin = isAdmin,
                                isSubmitting = isSubmitting,
                                onOpenAdminDashboard = { navController.navigate(StoreRoutes.ROUTE_ADMIN) },
                                onSaveAddress = storeViewModel::saveAddressProfile,
                                onCancelOrder = storeViewModel::cancelOrder,
                                onSignOutClick = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }

                        composable(StoreRoutes.ROUTE_ADMIN) {
                            AdminDashboardScreen(
                                products = allCatalogProducts,
                                categories = allCategories,
                                isSubmitting = isSubmitting,
                                onBack = { navController.popBackStack() },
                                onSaveProduct = storeViewModel::saveProductFromAdmin,
                                onQuickUpdatePrice = storeViewModel::quickUpdateProductPrice,
                                onToggleVisibility = storeViewModel::toggleProductVisibility,
                                onDeleteProduct = storeViewModel::deleteCloudProduct,
                                onSaveCategory = storeViewModel::saveCategoryFromAdmin,
                                onToggleCategoryVisibility = storeViewModel::toggleCategoryVisibility,
                                onDeleteCategory = storeViewModel::deleteCloudCategory
                            )
                        }

                        composable(
                            route = "${StoreRoutes.ROUTE_PRODUCT_DETAIL}/{productId}",
                            arguments = listOf(navArgument("productId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val productId = backStackEntry.arguments?.getString("productId").orEmpty()
                            val product = CatalogDataSource.findById(productId, activeCatalogProducts)
                                ?: CatalogDataSource.findById(productId, allCatalogProducts)
                            if (product == null) {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            } else {
                                ProductDetailScreen(
                                    product = product,
                                    isFavorite = favoriteIds.contains(product.id),
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { storeViewModel.toggleFavorite(product) },
                                    onAddToCart = { variantIndex, quantity ->
                                        storeViewModel.addToCart(product, variantIndex, quantity)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(text = if (badgeCount > 99) "99+" else "$badgeCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
