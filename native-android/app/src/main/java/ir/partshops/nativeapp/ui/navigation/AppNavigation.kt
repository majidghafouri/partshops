package ir.partshops.nativeapp.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.partshops.nativeapp.notifications.PartshopFcmMessagingService
import ir.partshops.nativeapp.notifications.PartshopNotifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ir.partshops.nativeapp.data.remote.UserDto
import ir.partshops.nativeapp.ui.AppViewModel
import ir.partshops.nativeapp.ui.AuthState
import ir.partshops.nativeapp.ui.components.PrimaryButton
import ir.partshops.nativeapp.ui.screens.account.AccountScreen
import ir.partshops.nativeapp.ui.screens.admin.AdminScreen
import ir.partshops.nativeapp.ui.screens.auth.AuthFlow
import ir.partshops.nativeapp.ui.screens.home.HomeScreen
import ir.partshops.nativeapp.ui.screens.newrequest.NewRequestScreen
import ir.partshops.nativeapp.ui.screens.notifications.NotificationsScreen
import ir.partshops.nativeapp.ui.screens.requestdetail.RequestDetailScreen
import ir.partshops.nativeapp.ui.screens.requests.RequestsScreen
import ir.partshops.nativeapp.ui.screens.seller.SellerDashboardScreen
import ir.partshops.nativeapp.ui.screens.seller.SellerProfileScreen
import ir.partshops.nativeapp.ui.screens.seller.SellerRequestsScreen
import ir.partshops.nativeapp.ui.theme.PartshopMutedForeground
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import ir.partshops.nativeapp.ui.toPersianDigits

private object Routes {
    const val HOME = "home"
    const val REQUESTS = "requests"
    const val NEW_REQUEST = "new"
    const val NOTIFICATIONS = "notifications"
    const val ACCOUNT = "account"
    const val REQUEST_DETAIL = "request/{requestId}"
    const val SELLER = "seller"
    const val SELLER_REQUESTS = "seller/requests"
    const val SELLER_PROFILE = "seller/profile"
    const val ADMIN = "admin"

    fun requestDetail(id: String) = "request/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showBadge: Boolean = false,
)

private fun tabsFor(role: String): List<BottomTab> = when (role) {
    "SELLER" -> listOf(
        BottomTab(Routes.SELLER, "پیشخوان", Icons.Filled.Dashboard),
        BottomTab(Routes.SELLER_REQUESTS, "درخواست‌ها", Icons.Filled.Search),
        BottomTab(Routes.NOTIFICATIONS, "اعلان‌ها", Icons.Filled.Notifications, showBadge = true),
        BottomTab(Routes.ACCOUNT, "حساب", Icons.Filled.Person),
    )
    "ADMIN" -> listOf(
        BottomTab(Routes.ADMIN, "مدیریت", Icons.Filled.AdminPanelSettings),
        BottomTab(Routes.NOTIFICATIONS, "اعلان‌ها", Icons.Filled.Notifications, showBadge = true),
        BottomTab(Routes.ACCOUNT, "حساب", Icons.Filled.Person),
    )
    else -> listOf(
        BottomTab(Routes.HOME, "خانه", Icons.Filled.Home),
        BottomTab(Routes.REQUESTS, "درخواست‌ها", Icons.AutoMirrored.Filled.ReceiptLong),
        BottomTab(Routes.NEW_REQUEST, "ثبت درخواست", Icons.Filled.AddCircle),
        BottomTab(Routes.NOTIFICATIONS, "اعلان‌ها", Icons.Filled.Notifications, showBadge = true),
        BottomTab(Routes.ACCOUNT, "حساب", Icons.Filled.Person),
    )
}

private fun startRouteFor(role: String): String = when (role) {
    "SELLER" -> Routes.SELLER
    "ADMIN" -> Routes.ADMIN
    else -> Routes.HOME
}

@Composable
fun AppRoot(appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)) {
    val state by appViewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        AuthState.Loading -> SplashScreen()
        AuthState.LoggedOut -> AuthFlow(appViewModel = appViewModel)
        is AuthState.Failed -> StartupErrorScreen(
            message = current.message,
            onRetry = appViewModel::bootstrap,
        )
        is AuthState.LoggedIn -> MainFlow(user = current.user, appViewModel = appViewModel)
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "پارت شاپ",
                style = MaterialTheme.typography.headlineMedium,
                color = PartshopOrange,
            )
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(color = PartshopOrange)
        }
    }
}

@Composable
private fun StartupErrorScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "اتصال به سرور برقرار نشد",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(text = "تلاش دوباره", onClick = onRetry)
        }
    }
}

@Composable
private fun MainFlow(user: UserDto, appViewModel: AppViewModel) {
    val navController = rememberNavController()
    val unreadCount by appViewModel.unreadCount.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val tabs = tabsFor(user.role)
    val showBottomBar = currentRoute != null && tabs.any { it.route == currentRoute }
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )

    LaunchedEffect(Unit) {
        PartshopNotifier.ensureChannels(context)
        PartshopFcmMessagingService.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        appViewModel.notificationEvents.collect { notification ->
            val soundType = when (notification.type) {
                "REQUEST_EXPIRED" -> PartshopNotifier.SoundType.EXPIRE
                "OFFER_ACCEPTED", "OFFER_REJECTED", "REQUEST_SHIPPED", "REQUEST_DELIVERED", "REQUEST_CLOSED" ->
                    PartshopNotifier.SoundType.UPDATE_ORDER
                else -> PartshopNotifier.SoundType.NEW_ORDER
            }
            PartshopNotifier.show(
                context = context,
                title = notification.title,
                message = notification.message,
                requestId = notification.requestId,
                notificationId = notification.id.hashCode(),
                soundType = soundType,
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = {
                                if (tab.showBadge && unreadCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = PartshopOrange) {
                                                Text(
                                                    text = toPersianDigits(
                                                        if (unreadCount > 99) "99+" else unreadCount.toString(),
                                                    ),
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PartshopOrange,
                                selectedTextColor = PartshopOrange,
                                indicatorColor = PartshopOrange.copy(alpha = 0.14f),
                                unselectedIconColor = PartshopMutedForeground,
                                unselectedTextColor = PartshopMutedForeground,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRouteFor(user.role),
            modifier = Modifier.padding(padding),
        ) {
            val openRequest: (String) -> Unit = { id ->
                navController.navigate(Routes.requestDetail(id))
            }

            composable(Routes.HOME) {
                HomeScreen(
                    user = user,
                    onCreateRequest = { navController.navigateToTab(Routes.NEW_REQUEST) },
                    onOpenRequests = { navController.navigateToTab(Routes.REQUESTS) },
                    onOpenRequest = openRequest,
                )
            }
            composable(Routes.REQUESTS) {
                RequestsScreen(
                    onOpenRequest = openRequest,
                    onCreateRequest = { navController.navigateToTab(Routes.NEW_REQUEST) },
                )
            }
            composable(Routes.NEW_REQUEST) {
                NewRequestScreen(
                    onBack = { navController.popBackStack() },
                    onCreated = { id ->
                        navController.navigate(Routes.requestDetail(id)) {
                            popUpTo(Routes.NEW_REQUEST) { inclusive = true }
                        }
                    },
                    onUnreadChanged = appViewModel::setUnreadCount,
                )
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRequest = openRequest,
                    onUnreadChanged = appViewModel::setUnreadCount,
                )
            }
            composable(Routes.ACCOUNT) {
                AccountScreen(
                    user = user,
                    onLogout = appViewModel::logout,
                    onOpenSellerDashboard = { navController.navigateToTab(Routes.SELLER) },
                    onOpenSellerProfile = { navController.navigate(Routes.SELLER_PROFILE) },
                    onOpenAdmin = { navController.navigateToTab(Routes.ADMIN) },
                    onProfileUpdated = appViewModel::refreshMe,
                )
            }
            composable(Routes.REQUEST_DETAIL) { entry ->
                val requestId = entry.arguments?.getString("requestId").orEmpty()
                RequestDetailScreen(
                    user = user,
                    requestId = requestId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.SELLER) {
                SellerDashboardScreen(
                    onOpenAvailableRequests = { navController.navigateToTab(Routes.SELLER_REQUESTS) },
                    onOpenRequest = openRequest,
                )
            }
            composable(Routes.SELLER_REQUESTS) {
                SellerRequestsScreen(onOpenRequest = openRequest)
            }
            composable(Routes.SELLER_PROFILE) {
                SellerProfileScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADMIN) {
                AdminScreen(user = user)
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
