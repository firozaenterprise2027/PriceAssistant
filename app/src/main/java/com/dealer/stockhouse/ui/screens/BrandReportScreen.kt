package com.dealer.stockhouse.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.ui.ProductViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandReportScreen(viewModel: ProductViewModel, onBack: () -> Unit, onSelectBrand: (String) -> Unit) {
    val all by viewModel.allProductsForStats.collectAsState()
    val byBrand = all.groupBy { it.brand }.entries.sortedByDescending { it.value.sumOf { p -> p.totalDpValue } }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("ব্র্যান্ডভিত্তিক রিপোর্ট") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(12.dp)) {
            Text("ব্র্যান্ডে ট্যাপ করলে লিস্টে সেই ব্র্যান্ডের প্রোডাক্ট ফিল্টার হবে", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(byBrand) { (brand, list) ->
                    val stock = list.sumOf { it.stockQty }
                    val dpVal = list.sumOf { it.totalDpValue }
                    val mrpVal = list.sumOf { it.totalMrpValue }
                    val profit = list.sumOf { (it.rp - it.dp) * it.stockQty }
                    val low = list.count { it.isLowStock }
                    val out = list.count { it.isOutOfStock }
                    Card(Modifier.fillMaxWidth().clickable { onSelectBrand(brand) }) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(brand, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("${list.size}টি প্রোডাক্ট", fontWeight = FontWeight.Bold)
                            }
                            Text("স্টক: $stock পিস  •  Low: $low  •  Out: $out")
                            Text("DP ভ্যালু: ${formatTk(dpVal)}")
                            Text("MRP ভ্যালু: ${formatTk(mrpVal)}")
                            Text("সম্ভাব্য লাভ (RP-DP) × স্টক: ${formatTk(profit)}", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (byBrand.isEmpty()) {
                    item { Text("কোনো প্রোডাক্ট নেই।", modifier = Modifier.padding(16.dp)) }
                }
            }
            Text("মোট: ${all.size} প্রোডাক্ট, ${all.sumOf { it.stockQty }} পিস, DP ${formatTk(all.sumOf { it.totalDpValue })}", fontWeight = FontWeight.Bold)
        }
    }
}
