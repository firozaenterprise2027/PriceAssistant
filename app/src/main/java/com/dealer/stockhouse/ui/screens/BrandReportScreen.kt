package com.dealer.stockhouse.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.ui.components.CollapsibleSectionCard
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

    var isTotalExpanded by remember { mutableStateOf(false) }
    var expandAllBrands by remember { mutableStateOf(false) }
    var expandedBrands by remember { mutableStateOf(setOf<String>()) }

    val areAllExpanded = expandAllBrands || (byBrand.isNotEmpty() && byBrand.all { it.key in expandedBrands })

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
                        onClick = {
                            if (areAllExpanded) {
                                expandAllBrands = false
                                expandedBrands = emptySet()
                            } else {
                                expandAllBrands = true
                            }
                        },
                        modifier = Modifier.testTag("report_toggle_all")
                    ) {
                        Icon(
                            if (areAllExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                            contentDescription = if (areAllExpanded) "সব গুছান" else "সব খুলুন"
                        )
                    }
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
            Column(
                Modifier.widthIn(max = 900.dp).fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CollapsibleSectionCard(
                    title = "মোট সারসংক্ষেপ",
                    subtitle = "${byBrand.size} ব্র্যান্ড • ${all.size} প্রোডাক্ট • ${all.sumOf { it.stockQty }} পিস",
                    leadingIcon = Icons.Default.Assessment,
                    expanded = isTotalExpanded,
                    onToggle = { isTotalExpanded = !isTotalExpanded },
                    headerTestTag = "report_summary_collapse"
                ) {
                    Text("মোট DP ভ্যালু: ${formatTk(all.sumOf { it.totalDpValue })}", fontWeight = FontWeight.SemiBold)
                    Text("মোট MRP ভ্যালু: ${formatTk(all.sumOf { it.totalMrpValue })}")
                    Text(
                        "মোট সম্ভাব্য লাভ: ${formatTk(all.sumOf { (it.rp - it.dp) * it.stockQty })}",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(byBrand, key = { it.key }) { (brand, list) ->
                        val stock = list.sumOf { it.stockQty }
                        val dpVal = list.sumOf { it.totalDpValue }
                        val mrpVal = list.sumOf { it.totalMrpValue }
                        val profit = list.sumOf { (it.rp - it.dp) * it.stockQty }
                        val low = list.count { it.isLowStock }
                        val out = list.count { it.isOutOfStock }
                        val expanded = expandAllBrands || brand in expandedBrands
                        val rotation by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "brand_rot")

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (expandAllBrands) {
                                        expandAllBrands = false
                                        expandedBrands = byBrand.map { it.key }.toSet() - brand
                                    } else {
                                        expandedBrands = if (brand in expandedBrands) expandedBrands - brand else expandedBrands + brand
                                    }
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isDayMode) 1.dp else 0.dp)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(brand, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${list.size}টি প্রোডাক্ট • $stock পিস • DP ${formatTk(dpVal)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                                        modifier = Modifier.rotate(rotation)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = expanded,
                                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(200)) + fadeOut(tween(140))
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        Spacer(Modifier.height(4.dp))
                                        Text("Low Stock: ${low}টি  •  Out of Stock: ${out}টি", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("MRP ভ্যালু: ${formatTk(mrpVal)}")
                                        Text("সম্ভাব্য লাভ (RP-DP) × স্টক: ${formatTk(profit)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp),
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
                        }
                    }
                    if (byBrand.isEmpty()) {
                        item { Text("কোনো প্রোডাক্ট নেই।", modifier = Modifier.padding(16.dp)) }
                    }
                }
            }
        }
    }
}
