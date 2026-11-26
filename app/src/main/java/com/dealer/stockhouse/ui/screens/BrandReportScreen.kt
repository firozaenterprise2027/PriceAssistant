package com.dealer.stockhouse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.util.ShareUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandReportScreen(
    viewModel: ProductViewModel,
    onBack: () -> Unit,
    onSelectBrand: (String) -> Unit,
    showBackButton: Boolean = false
) {
    val all by viewModel.allProductsForStats.collectAsState()
    val isDayMode by viewModel.isDayMode.collectAsState()
    val context = LocalContext.current
    val byBrand = all.groupBy { it.brand }.entries.sortedByDescending { it.value.sumOf { p -> p.totalDpValue } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ব্র্যান্ডভিত্তিক রিপোর্ট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleDayMode() },
                        modifier = Modifier.testTag("report_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDayMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = if (isDayMode) "Night Mode" else "Day Mode"
                        )
                    }
                }
            )
        }
    ) { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 900.dp).fillMaxSize().padding(12.dp)) {
                Text(
                    "ব্র্যান্ড কার্ডে বা রিলেটেড লিংকে ট্যাপ করে ফিল্টার বা অনলাইন তথ্য দেখুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(byBrand, key = { it.key }) { (brand, list) ->
                        val stock = list.sumOf { it.stockQty }
                        val dpVal = list.sumOf { it.totalDpValue }
                        val mrpVal = list.sumOf { it.totalMrpValue }
                        val profit = list.sumOf { (it.rp - it.dp) * it.stockQty }
                        val low = list.count { it.isLowStock }
                        val out = list.count { it.isOutOfStock }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBrand(brand) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isDayMode) 1.dp else 0.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(brand, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            "${list.size}টি প্রোডাক্ট",
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text("স্টক: $stock পিস  •  Low: $low  •  Out: $out", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("DP ভ্যালু: ${formatTk(dpVal)}")
                                Text("MRP ভ্যালু: ${formatTk(mrpVal)}")
                                Text("সম্ভাব্য লাভ (RP-DP) × স্টক: ${formatTk(profit)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AssistChip(
                                        onClick = { onSelectBrand(brand) },
                                        label = { Text("স্টক লিস্টে দেখুন") },
                                        leadingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = { ShareUtil.openRelatedUrl(context, ShareUtil.googleSearchUrl("$brand smartphones price")) },
                                        label = { Text("$brand অনলাইন") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp)) }
                                    )
                                }
                            }
                        }
                    }
                    if (byBrand.isEmpty()) {
                        item { Text("কোনো প্রোডাক্ট নেই।", modifier = Modifier.padding(16.dp)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "মোট: ${all.size} প্রোডাক্ট, ${all.sumOf { it.stockQty }} পিস, DP ${formatTk(all.sumOf { it.totalDpValue })}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
