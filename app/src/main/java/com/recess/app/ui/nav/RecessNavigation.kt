package com.recess.app.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.recess.app.AppContainer
import com.recess.app.domain.Account
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.Role
import com.recess.app.ui.ProfileScreen
import com.recess.app.ui.VmFactory
import com.recess.app.ui.menu.FoodDetailScreen
import com.recess.app.ui.menu.MenuScreen
import com.recess.app.ui.orders.OrderDetailScreen
import com.recess.app.ui.orders.OrderListScreen
import com.recess.app.ui.parent.CartScreen
import com.recess.app.ui.parent.CheckoutScreen
import com.recess.app.ui.parent.ConfirmationScreen
import com.recess.app.ui.staff.AvailabilityScreen
import com.recess.app.ui.staff.FoodEditScreen
import com.recess.app.ui.staff.MenuAdminScreen
import com.recess.app.ui.staff.ReportsScreen
import com.recess.app.ui.staff.StaffDashboardScreen
import com.recess.app.ui.student.StudentHomeScreen
import com.recess.app.ui.viewmodels.CheckoutViewModel
import com.recess.app.ui.viewmodels.MenuViewModel
import com.recess.app.ui.viewmodels.OrderDetailViewModel
import com.recess.app.ui.viewmodels.OrderListViewModel
import com.recess.app.ui.viewmodels.ReportsViewModel

object Routes {
    const val HOME = "home"
    const val MENU = "menu"
    const val ITEM = "item/{itemId}"
    const val ORDERS = "orders"
    const val ORDER = "order/{orderId}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val CONFIRMATION = "confirmation/{orderId}"
    const val PROFILE = "profile"
    const val STAFF_MENU = "staff/menu"
    const val STAFF_EDIT = "staff/edit?itemId={itemId}"
    const val STAFF_AVAILABILITY = "staff/availability"
    const val STAFF_REPORTS = "staff/reports"

    fun item(id: String) = "item/$id"
    fun order(id: String) = "order/$id"
    fun confirmation(id: String) = "confirmation/$id"
    fun staffEdit(id: String? = null) = "staff/edit?itemId=${id ?: ""}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private fun tabsFor(role: Role): List<Tab> = when (role) {
    Role.STUDENT -> listOf(
        Tab(Routes.HOME, "Home", Icons.Default.Home),
        Tab(Routes.MENU, "Menu", Icons.Default.Restaurant),
        Tab(Routes.ORDERS, "Orders", Icons.Default.Receipt),
        Tab(Routes.PROFILE, "Profile", Icons.Default.Person),
    )
    Role.PARENT -> listOf(
        Tab(Routes.MENU, "Menu", Icons.Default.Restaurant),
        Tab(Routes.ORDERS, "Orders", Icons.Default.Receipt),
        Tab(Routes.CART, "Cart", Icons.Default.ShoppingCart),
        Tab(Routes.PROFILE, "Profile", Icons.Default.Person),
    )
    Role.STAFF -> listOf(
        Tab(Routes.HOME, "Dashboard", Icons.Default.Dashboard),
        Tab(Routes.ORDERS, "Orders", Icons.Default.Receipt),
        Tab(Routes.STAFF_MENU, "Menu", Icons.Default.Restaurant),
        Tab(Routes.STAFF_REPORTS, "Reports", Icons.Default.Receipt),
        Tab(Routes.PROFILE, "Profile", Icons.Default.Person),
    )
}

@Composable
fun RoleNavHost(
    role: Role,
    account: Account,
    container: AppContainer,
    onSignOut: () -> Unit,
) {
    val navController = rememberNavController()
    val tabs = tabsFor(role)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val cart by container.cartStore.cart.collectAsStateWithLifecycle()

    fun goTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == currentRoute }) {
                NavigationBar(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { goTop(tab.route) },
                            icon = {
                                if (tab.route == Routes.CART && cart.itemCount > 0) {
                                    BadgedBox(badge = { Badge { Text(cart.itemCount.toString()) } }) {
                                        Icon(tab.icon, contentDescription = null)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = null)
                                }
                            },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = tabs.first().route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.MENU) {
                val menuViewModel: MenuViewModel = viewModel(
                    factory = VmFactory { MenuViewModel(container.menuRepository) },
                )
                val ui by menuViewModel.ui.collectAsStateWithLifecycle()
                MenuScreen(
                    title = if (role == Role.PARENT) "Order for your child" else "Cafeteria menu",
                    subtitle = if (role == Role.PARENT) {
                        "Prices confirm at checkout · simulated payments"
                    } else {
                        "Live availability from the counter"
                    },
                    menu = ui,
                    canOrder = role == Role.PARENT,
                    cartCount = cart.itemCount,
                    onCartClick = if (role == Role.PARENT) {
                        { navController.navigate(Routes.CART) }
                    } else null,
                    onItemClick = { navController.navigate(Routes.item(it)) },
                    onQuickAdd = if (role == Role.PARENT) {
                        { item -> container.cartStore.add(item.id, item.name, item.pricePaise) }
                    } else null,
                )
            }

            composable(Routes.ITEM, arguments = listOf(navArgument("itemId") { type = NavType.StringType })) { entry ->
                val itemId = entry.arguments?.getString("itemId").orEmpty()
                val menuViewModel: MenuViewModel = viewModel(
                    factory = VmFactory { MenuViewModel(container.menuRepository) },
                )
                val ui by menuViewModel.ui.collectAsStateWithLifecycle()
                val item = ui.items.firstOrNull { it.id == itemId }
                FoodDetailScreen(
                    item = item,
                    categoryName = item?.let { ui.categoryNames[it.categoryId] },
                    canOrder = role == Role.PARENT,
                    cartCount = cart.itemCount,
                    onBack = { navController.popBackStack() },
                    onCartClick = { if (role == Role.PARENT) navController.navigate(Routes.CART) },
                    onAddToCart = { quantity, size ->
                        item?.let { container.cartStore.add(it.id, it.name, it.pricePaise, quantity, size) }
                    },
                )
            }

            if (role == Role.STUDENT) {
                composable(Routes.HOME) {
                    val menuViewModel: MenuViewModel = viewModel(
                        factory = VmFactory { MenuViewModel(container.menuRepository) },
                    )
                    val menuUi by menuViewModel.ui.collectAsStateWithLifecycle()
                    val ordersViewModel: OrderListViewModel = viewModel(
                        factory = VmFactory {
                            OrderListViewModel(
                                service = container.orderService,
                                source = container.orderRepository.observeForStudent(account.id),
                                names = container.accountRepository.observeAccountNames(),
                            )
                        },
                    )
                    val ordersUi by ordersViewModel.ui.collectAsStateWithLifecycle()
                    StudentHomeScreen(
                        account = account,
                        menu = menuUi,
                        orders = ordersUi.rows,
                        onBrowseMenu = { goTop(Routes.MENU) },
                        onItemClick = { navController.navigate(Routes.item(it)) },
                        onOrderClick = { navController.navigate(Routes.order(it)) },
                        onAllOrders = { goTop(Routes.ORDERS) },
                    )
                }
            }

            if (role == Role.PARENT) {
                composable(Routes.CART) {
                    val menuViewModel: MenuViewModel = viewModel(
                        factory = VmFactory { MenuViewModel(container.menuRepository) },
                    )
                    val menuUi by menuViewModel.ui.collectAsStateWithLifecycle()
                    CartScreen(
                        cart = cart,
                        liveItems = menuUi.items.associateBy { it.id },
                        onBack = { navController.popBackStack() },
                        onQuantityChange = { line, quantity -> container.cartStore.setQuantity(line.key, quantity) },
                        onRemove = { container.cartStore.remove(it.key) },
                        onCheckout = { navController.navigate(Routes.CHECKOUT) },
                        onBrowseMenu = { goTop(Routes.MENU) },
                    )
                }

                composable(Routes.CHECKOUT) {
                    val checkoutViewModel: CheckoutViewModel = viewModel(
                        factory = VmFactory {
                            CheckoutViewModel(
                                parentId = account.id,
                                accounts = container.accountRepository,
                                menu = container.menuRepository,
                                orderService = container.orderService,
                                cartStore = container.cartStore,
                            )
                        },
                    )
                    val ui by checkoutViewModel.ui.collectAsStateWithLifecycle()
                    val placedOrderId by checkoutViewModel.placedOrderId.collectAsStateWithLifecycle()
                    LaunchedEffect(placedOrderId) {
                        placedOrderId?.let { orderId ->
                            navController.navigate(Routes.confirmation(orderId)) {
                                popUpTo(Routes.CHECKOUT) { inclusive = true }
                            }
                        }
                    }
                    CheckoutScreen(
                        ui = ui,
                        onBack = { navController.popBackStack() },
                        onSelectChild = checkoutViewModel::selectChild,
                        onNoteChange = checkoutViewModel::updateNote,
                        onSubmit = checkoutViewModel::submit,
                        onDismissError = checkoutViewModel::onErrorShown,
                        onBrowseMenu = { goTop(Routes.MENU) },
                    )
                }

                composable(
                    Routes.CONFIRMATION,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
                ) { entry ->
                    val orderId = entry.arguments?.getString("orderId").orEmpty()
                    val detailViewModel: OrderDetailViewModel = viewModel(
                        factory = VmFactory {
                            OrderDetailViewModel(
                                service = container.orderService,
                                source = container.orderRepository.observeOrder(orderId),
                                names = container.accountRepository.observeAccountNames(),
                            )
                        },
                    )
                    val ui by detailViewModel.ui.collectAsStateWithLifecycle()
                    ConfirmationScreen(
                        order = ui.order,
                        studentName = ui.studentName,
                        onBack = { navController.popBackStack() },
                        onViewOrder = { navController.navigate(Routes.order(it)) },
                        onDone = { goTop(Routes.ORDERS) },
                    )
                }
            }

            if (role == Role.STAFF) {
                composable(Routes.HOME) {
                    val reportsViewModel: ReportsViewModel = viewModel(
                        factory = VmFactory { ReportsViewModel(container.orderRepository) },
                    )
                    val reports by reportsViewModel.ui.collectAsStateWithLifecycle()
                    val queueViewModel: OrderListViewModel = viewModel(
                        factory = VmFactory {
                            OrderListViewModel(
                                service = container.orderService,
                                source = container.orderRepository.observeKitchenQueue(),
                                names = container.accountRepository.observeAccountNames(),
                            )
                        },
                    )
                    val queue by queueViewModel.ui.collectAsStateWithLifecycle()
                    StaffDashboardScreen(
                        accountName = account.name,
                        reports = reports,
                        readyOrders = queue.rows.filter { it.status == OrderStatus.READY },
                        queueCount = queue.rows.size,
                        onOrderClick = { navController.navigate(Routes.order(it)) },
                        onGoOrders = { goTop(Routes.ORDERS) },
                        onGoMenu = { goTop(Routes.STAFF_MENU) },
                        onGoAvailability = { navController.navigate(Routes.STAFF_AVAILABILITY) },
                        onGoReports = { goTop(Routes.STAFF_REPORTS) },
                    )
                }

                composable(Routes.STAFF_MENU) {
                    val menuViewModel: MenuViewModel = viewModel(
                        factory = VmFactory { MenuViewModel(container.menuRepository) },
                    )
                    val ui by menuViewModel.ui.collectAsStateWithLifecycle()
                    MenuAdminScreen(
                        menu = ui,
                        onBack = null,
                        onAddItem = { navController.navigate(Routes.staffEdit()) },
                        onEditItem = { navController.navigate(Routes.staffEdit(it)) },
                        onToggleAvailability = menuViewModel::setAvailability,
                    )
                }

                composable(
                    Routes.STAFF_EDIT,
                    arguments = listOf(
                        navArgument("itemId") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) { entry ->
                    val itemId = entry.arguments?.getString("itemId").orEmpty().ifBlank { null }
                    val menuViewModel: MenuViewModel = viewModel(
                        factory = VmFactory { MenuViewModel(container.menuRepository) },
                    )
                    val ui by menuViewModel.ui.collectAsStateWithLifecycle()
                    val message by menuViewModel.message.collectAsStateWithLifecycle()
                    val saved by menuViewModel.saved.collectAsStateWithLifecycle()
                    val existing = ui.items.firstOrNull { it.id == itemId }
                    LaunchedEffect(saved) {
                        if (saved) {
                            menuViewModel.consumeSaved()
                            navController.popBackStack()
                        }
                    }
                    FoodEditScreen(
                        categories = ui.categories,
                        existing = existing,
                        isNew = itemId == null,
                        error = message,
                        onBack = {
                            menuViewModel.dismissMessage()
                            navController.popBackStack()
                        },
                        onSave = { name, description, price, categoryId, available ->
                            menuViewModel.saveItem(
                                itemId = itemId,
                                name = name,
                                description = description,
                                priceRupees = price,
                                categoryId = categoryId,
                                available = available,
                                createdAt = existing?.createdAt,
                                sizes = existing?.sizes ?: emptyList(),
                            )
                        },
                    )
                }

                composable(Routes.STAFF_AVAILABILITY) {
                    val menuViewModel: MenuViewModel = viewModel(
                        factory = VmFactory { MenuViewModel(container.menuRepository) },
                    )
                    val ui by menuViewModel.ui.collectAsStateWithLifecycle()
                    AvailabilityScreen(
                        menu = ui,
                        onBack = { navController.popBackStack() },
                        onToggleAvailability = menuViewModel::setAvailability,
                    )
                }

                composable(Routes.STAFF_REPORTS) {
                    val reportsViewModel: ReportsViewModel = viewModel(
                        factory = VmFactory { ReportsViewModel(container.orderRepository) },
                    )
                    val reports by reportsViewModel.ui.collectAsStateWithLifecycle()
                    ReportsScreen(reports = reports, onBack = { navController.popBackStack() })
                }
            }

            composable(Routes.ORDERS) {
                val ordersViewModel: OrderListViewModel = viewModel(
                    factory = VmFactory {
                        OrderListViewModel(
                            service = container.orderService,
                            source = when (role) {
                                Role.STUDENT -> container.orderRepository.observeForStudent(account.id)
                                Role.PARENT -> container.orderRepository.observeForParent(account.id)
                                Role.STAFF -> container.orderRepository.observeKitchenQueue()
                            },
                            names = container.accountRepository.observeAccountNames(),
                        )
                    },
                )
                val ui by ordersViewModel.ui.collectAsStateWithLifecycle()
                OrderListScreen(
                    role = role,
                    ui = ui,
                    parentId = if (role == Role.PARENT) account.id else null,
                    staffId = if (role == Role.STAFF) account.id else null,
                    onOrderClick = { navController.navigate(Routes.order(it)) },
                    onAdvance = { orderId, target -> ordersViewModel.advance(orderId, target, role) },
                    onCancel = { orderId -> ordersViewModel.cancel(orderId, account.id) },
                    onCollect = { token -> ordersViewModel.collect(token, account.id) },
                    onDismissFeedback = ordersViewModel::dismissFeedback,
                    onBrowseMenu = { goTop(Routes.MENU) },
                )
            }

            composable(Routes.ORDER, arguments = listOf(navArgument("orderId") { type = NavType.StringType })) { entry ->
                val orderId = entry.arguments?.getString("orderId").orEmpty()
                val detailViewModel: OrderDetailViewModel = viewModel(
                    factory = VmFactory {
                        OrderDetailViewModel(
                            service = container.orderService,
                            source = container.orderRepository.observeOrder(orderId),
                            names = container.accountRepository.observeAccountNames(),
                        )
                    },
                )
                val ui by detailViewModel.ui.collectAsStateWithLifecycle()
                OrderDetailScreen(
                    ui = ui,
                    role = role,
                    parentId = if (role == Role.PARENT) account.id else null,
                    onBack = { navController.popBackStack() },
                    onAdvance = { id, target -> detailViewModel.advance(id, target, role) },
                    onCancel = { id -> detailViewModel.cancel(id, account.id) },
                    onDismissFeedback = detailViewModel::dismissFeedback,
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(account = account, onSignOut = onSignOut)
            }
        }
    }
}

@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            androidx.compose.material3.Text(
                "School Canteen",
                style = androidx.compose.material3.MaterialTheme.typography.displaySmall,
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
            androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        }
    }
}
