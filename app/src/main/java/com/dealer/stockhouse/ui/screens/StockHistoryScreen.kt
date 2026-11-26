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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.ui.components.CollapsibleSectionCard
import com.dealer.stockhouse.util.ShareUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockHistoryScreen(
    viewModel: ProductViewModel,
    onBack: () -> Unit,
    onOpenProduct: (Int) -> Unit = {},
    showBackButton: Boolean = false
) {
    val movements by viewModel.allMovements.collectAsState()
    val isDayMode by viewModel.isDayMode.collectAsState()
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") } // ALL / IN / OUT
    var isStatsExpanded by remember { mutableStateOf(false) }
    var expandAllItems by remember { mutableStateOf(false) }
    var expandedIds by remember { mutableStateOf(setOf<Int>()) }

    val filtered = when (filter) {
        "IN" -> movements.filter { it.isIn }
        "OUT" -> movements.filter { !it.isIn }
        else -> movements
    }
    val totalIn = movements.filter { it.isIn }.sumOf { it.qty }
    val totalOut = movements.filter { !it.isIn }.sumOf { it.qty }
    val areAllExpanded = expandAllItems || (filtered.isNotEmpty() && filtered.all { it.id in expandedIds })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("স্টক ইন/আউট হিস্ট্রি", fontWeight = FontWeight.Bold) },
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
                                expandAllItems = false
                                expandedIds = emptySet()
                            } else {
                                expandAllItems = true
                            }
                        },
                        modifier = Modifier.testTag("history_toggle_all")
                    ) {
                        Icon(
                            if (areAllExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                            contentDescription = if (areAllExpanded) "সব গুছান" else "সব খুলুন"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleDayMode() },
                        modifier = Modifier.testTag("history_theme_toggle")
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CollapsibleSectionCard(
                    title = "হিস্ট্রি সারাংশ ও ফিল্টার",
                    subtitle = "IN +$totalIn • OUT -$totalOut • মোট ${movements.size}টি রেকর্ড",
                    badgeText = if (filter != "ALL") filter else null,
                    leadingIcon = Icons.Default.History,
                    expanded = isStatsExpanded,
                    onToggle = { isStatsExpanded = !isStatsExpanded },
                    headerTestTag = "history_summary_collapse"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("মোট IN", "$totalIn পিস", Modifier.weight(1f), onClick = { filter = "IN" }, linkHint = "ফিল্টার")
                        StatCard("মোট OUT", "$totalOut পিস", Modifier.weight(1f), onClick = { filter = "OUT" }, linkHint = "ফিল্টার")
                        StatCard("রেকর্ড", "${movements.size}টি", Modifier.weight(1f), onClick = { filter = "ALL" }, linkHint = "সব")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "সব", "IN" to "শুধু IN", "OUT" to "শুধু OUT").forEach { (v, label) ->
                        FilterChip(selected = filter == v, onClick = { filter = v }, label = { Text(label) })
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.id }) { m ->
                        val expanded = expandAllItems || m.id in expandedIds
                        val rotation by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "hist_rot")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (expandAllItems) {
                                        expandAllItems = false
                                        expandedIds = filtered.map { it.id }.toSet() - m.id
                                    } else {
                                        expandedIds = if (m.id in expandedIds) expandedIds - m.id else expandedIds + m.id
                                    }
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isDayMode) 1.dp else 0.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(m.productName, fontWeight = FontWeight.Bold)
                                        Text(
                                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(m.createdAt)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        if (m.isIn) "IN +${m.qty}" else "OUT -${m.qty}",
                                        color = if (m.isIn) MaterialTheme.colorScheme.secondary else Color(0xFFDC2626),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(6.dp))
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
                                        Text("পরিবর্তন: ${m.previousQty} → ${m.newQty} পিস", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (m.note.isNotEmpty()) Text("নোট: ${m.note}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                            if (m.productId > 0) {
                                                AssistChip(
                                                    onClick = { onOpenProduct(m.productId) },
                                                    label = { Text("বিস্তারিত") },
                                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(14.dp)) }
                                                )
                                            }
                                            AssistChip(
                                                onClick = { ShareUtil.openRelatedUrl(context, ShareUtil.googleSearchUrl(m.productName)) },
                                                label = { Text("অনলাইন") },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(14.dp)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item { Text("এখনো কোনো স্টক মুভমেন্ট নেই। লিস্ট থেকে + / - করলে, বা নতুন প্রোডাক্ট যোগ করলে এখানে রেকর্ড হবে।", modifier = Modifier.padding(16.dp)) }
                    }
                }
            }
        }
    }
}
