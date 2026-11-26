package com.dealer.stockhouse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.ui.screens.AddEditProductScreen
import com.dealer.stockhouse.ui.screens.BarcodeScannerScreen
import com.dealer.stockhouse.ui.screens.BrandReportScreen
import com.dealer.stockhouse.ui.screens.ProductDetailScreen
import com.dealer.stockhouse.ui.screens.ProductListScreen
import com.dealer.stockhouse.ui.screens.SplashScreen
import com.dealer.stockhouse.ui.screens.StockHistoryScreen
import com.dealer.stockhouse.ui.theme.DealerStockHouseTheme

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomNavTabs = listOf(
    BottomNavTab("list", "স্টক", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_stock"),
    BottomNavTab("scan", "স্ক্যান", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner, "nav_scan"),
    BottomNavTab("report", "রিপোর্ট", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_report"),
    BottomNavTab("history", "হিস্ট্রি", Icons.Filled.History, Icons.Outlined.History, "nav_history")
)

class MainActivity : ComponentActivity() {
    private val viewModel: ProductViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDayMode by viewModel.isDayMode.collectAsState()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            DealerStockHouseTheme(darkTheme = !isDayMode) {
                Surface(Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(durationMillis = 450),
                        label = "splash_crossfade"
                    ) { splash ->
                        if (splash) {
                            SplashScreen(onFinished = { showSplash = false })
                        } else {
                            StockHouseApp(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockHouseApp(viewModel: ProductViewModel) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomNavTabs.map { it.route }

    fun navigateToTab(route: String) {
        nav.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            alwaysShowLabel = true,
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
                .consumeWindowInsets(outerPadding)
        ) {
            NavHost(navController = nav, startDestination = "list") {
                composable("list") {
                    ProductListScreen(
                        viewModel = viewModel,
                        onAdd = { nav.navigate("add") },
                        onOpen = { id -> nav.navigate("detail/$id") },
                        onEdit = { id -> nav.navigate("edit/$id") },
                        onScan = { navigateToTab("scan") },
                        onHistory = { navigateToTab("history") },
                        onReport = { navigateToTab("report") }
                    )
                }
                composable("add") {
                    AddEditProductScreen(viewModel, null) { nav.popBackStack() }
                }
                composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { backStack ->
                    val id = backStack.arguments?.getInt("id") ?: 0
                    AddEditProductScreen(viewModel, id) { nav.popBackStack() }
                }
                composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { backStack ->
                    val id = backStack.arguments?.getInt("id") ?: 0
                    ProductDetailScreen(
                        viewModel = viewModel,
                        productId = id,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate("edit/$id") },
                        onFilterBrand = { brand ->
                            viewModel.setBrand(brand)
                            navigateToTab("list")
                        }
                    )
                }
                composable("scan") {
                    BarcodeScannerScreen(
                        onScanned = { code ->
                            viewModel.onBarcodeScanned(code)
                            navigateToTab("list")
                        },
                        onBack = { navigateToTab("list") },
                        showBackButton = false
                    )
                }
                composable("report") {
                    BrandReportScreen(
                        viewModel = viewModel,
                        onBack = { navigateToTab("list") },
                        onSelectBrand = { brand ->
                            viewModel.setBrand(brand)
                            navigateToTab("list")
                        },
                        showBackButton = false
                    )
                }
                composable("history") {
                    StockHistoryScreen(
                        viewModel = viewModel,
                        onBack = { navigateToTab("list") },
                        onOpenProduct = { id -> nav.navigate("detail/$id") },
                        showBackButton = false
                    )
                }
            }
        }
    }
}
