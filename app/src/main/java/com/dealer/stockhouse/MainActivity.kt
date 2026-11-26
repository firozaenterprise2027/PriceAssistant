package com.dealer.stockhouse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.ui.screens.AddEditProductScreen
import com.dealer.stockhouse.ui.screens.BarcodeScannerScreen
import com.dealer.stockhouse.ui.screens.BrandReportScreen
import com.dealer.stockhouse.ui.screens.ProductDetailScreen
import com.dealer.stockhouse.ui.screens.ProductListScreen
import com.dealer.stockhouse.ui.screens.StockHistoryScreen
import com.dealer.stockhouse.ui.theme.DealerStockHouseTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ProductViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DealerStockHouseTheme {
                Surface(Modifier.fillMaxSize()) {
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "list") {
                        composable("list") {
                            ProductListScreen(
                                viewModel = viewModel,
                                onAdd = { nav.navigate("add") },
                                onOpen = { id -> nav.navigate("detail/$id") },
                                onEdit = { id -> nav.navigate("edit/$id") },
                                onScan = { nav.navigate("scan") },
                                onHistory = { nav.navigate("history") },
                                onReport = { nav.navigate("report") }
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
                            ProductDetailScreen(viewModel, id,
                                onBack = { nav.popBackStack() },
                                onEdit = { nav.navigate("edit/$id") })
                        }
                        composable("scan") {
                            BarcodeScannerScreen(
                                onScanned = { code ->
                                    // Scan-to-Stock-In: বারকোড দিয়ে প্রোডাক্ট খোঁজা হয়,
                                    // পেলে লিস্টে Stock-In ডায়ালগ আসে, না পেলে Add ফর্মে বারকোড ভরা থাকে
                                    // নোট: DB-তে প্রোডাক্ট থাকা ডুপ্লিকেট নয় — সেটাই Stock-In-এর স্বাভাবিক কেস।
                                    // ডুপ্লিকেট মানে একই সেশনে একই IMEI দুবার স্ক্যান করা — সেটা স্ক্যানার নিজেই ধরে।
                                    viewModel.onBarcodeScanned(code)
                                    nav.popBackStack()
                                },
                                onBack = { nav.popBackStack() }
                            )
                        }
                        composable("report") {
                            BrandReportScreen(
                                viewModel,
                                onBack = { nav.popBackStack() },
                                onSelectBrand = { brand ->
                                    viewModel.setBrand(brand)
                                    nav.popBackStack()
                                }
                            )
                        }
                        composable("history") {
                            StockHistoryScreen(viewModel) { nav.popBackStack() }
                        }
                    }
                }
            }
        }
    }
}
