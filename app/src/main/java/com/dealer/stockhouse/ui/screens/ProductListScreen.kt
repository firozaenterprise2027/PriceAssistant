package com.dealer.stockhouse.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.ui.PriceField
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.ui.SortBy
import com.dealer.stockhouse.ui.StockFilter
import com.dealer.stockhouse.util.ShareUtil
import java.text.NumberFormat
import java.util.Locale

fun formatTk(v: Double): String =
    "৳" + NumberFormat.getNumberInstance(Locale("en", "IN")).format(v.toLong())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    viewModel: ProductViewModel,
    onAdd: () -> Unit,
    onOpen: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onScan: () -> Unit = {},
    onHistory: () -> Unit = {},
    onReport: () -> Unit = {}
) {
    val products by viewModel.products.collectAsState()
    val all by viewModel.allProductsForStats.collectAsState()
    val brands by viewModel.brands.collectAsState()
    val query by viewModel.query.collectAsState()
    val brand by viewModel.selectedBrand.collectAsState()
    val stockFilter by viewModel.stockFilter.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()
    val priceField by viewModel.priceField.collectAsState()
    val isDayMode by viewModel.isDayMode.collectAsState()
    val scannedBarcode by viewModel.scannedBarcode.collectAsState()
    val scannedProduct by viewModel.scannedProduct.collectAsState()
    var stockInQty by remember { mutableStateOf("1") }
    var showDelete by remember { mutableStateOf<Product?>(null) }
    var showSort by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var minPriceText by remember { mutableStateOf("") }
    var maxPriceText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val message by viewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.importFromExcel(uri, context)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.restoreFromJson(uri, context)
    }
    LaunchedEffect(message) {
        if (message.isNotEmpty()) { snackbarHostState.showSnackbar(message); viewModel.clearMessage() }
    }

    LaunchedEffect(Unit) { viewModel.seedIfEmpty() }

    val isFiltered = query.isNotBlank() || brand != "All" || stockFilter != StockFilter.ALL ||
        minPriceText.isNotBlank() || maxPriceText.isNotBlank()
    val totalDpValue = products.sumOf { it.totalDpValue }
    val totalMrpValue = products.sumOf { it.totalMrpValue }
    val lowCount = products.count { it.isLowStock }
    val outCount = products.count { it.isOutOfStock }
    val sortLabel = when (sortBy) {
        SortBy.NEWEST -> "নতুন আগে"
        SortBy.NAME -> "নাম A-Z"
        SortBy.DP_LOW_HIGH -> "DP কম → বেশি"
        SortBy.DP_HIGH_LOW -> "DP বেশি → কম"
        SortBy.MRP_LOW_HIGH -> "MRP কম → বেশি"
        SortBy.STOCK_LOW_HIGH -> "স্টক কম → বেশি"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Dealer Stock House",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (isDayMode) "ডে মোড চালু" else "নাইট মোড চালু",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    // Day / Night Mode Toggle
                    IconButton(
                        onClick = { viewModel.toggleDayMode() },
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDayMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = if (isDayMode) "নাইট মোড চালু করুন" else "ডে মোড চালু করুন"
                        )
                    }
                    IconButton(onClick = { showSort = true }, modifier = Modifier.testTag("sort_button")) {
                        Icon(Icons.Default.Sort, "Sort")
                    }
                    IconButton(
                        onClick = { viewModel.clearFilters(); minPriceText = ""; maxPriceText = "" },
                        modifier = Modifier.testTag("clear_filters_button")
                    ) {
                        Icon(Icons.Default.ClearAll, "Clear")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.testTag("more_menu_button")) {
                            Icon(Icons.Default.MoreVert, "More")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isDayMode) "নাইট মোড (Dark)" else "ডে মোড (Light)") },
                                leadingIcon = {
                                    Icon(if (isDayMode) Icons.Default.DarkMode else Icons.Default.LightMode, null)
                                },
                                onClick = { showMenu = false; viewModel.toggleDayMode() }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("ব্র্যান্ড রিপোর্ট") }, onClick = { showMenu = false; onReport() })
                            DropdownMenuItem(text = { Text("Excel এক্সপোর্ট — সব (.xlsx)") }, onClick = { showMenu = false; viewModel.exportExcel(context) })
                            DropdownMenuItem(text = { Text("Excel এক্সপোর্ট — ফিল্টার করা (${products.size}টি)") }, onClick = { showMenu = false; viewModel.exportExcel(context, products) })
                            DropdownMenuItem(text = { Text("Excel এক্সপোর্ট + শেয়ার") }, onClick = { showMenu = false; viewModel.exportExcel(context, products, share = true) })
                            DropdownMenuItem(text = { Text("PDF রিপোর্ট — সব") }, onClick = { showMenu = false; viewModel.exportPdf(context) })
                            DropdownMenuItem(text = { Text("PDF রিপোর্ট — ফিল্টার করা + শেয়ার") }, onClick = { showMenu = false; viewModel.exportPdf(context, products, share = true) })
                            DropdownMenuItem(text = { Text("Excel থেকে ইমপোর্ট (.xlsx)") }, onClick = { showMenu = false; importLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") })
                            DropdownMenuItem(text = { Text("Excel টেমপ্লেট ডাউনলোড") }, onClick = { showMenu = false; viewModel.exportTemplate(context) })
                            DropdownMenuItem(text = { Text("ব্যাকআপ (JSON)") }, onClick = { showMenu = false; viewModel.backup(context) })
                            DropdownMenuItem(text = { Text("ব্যাকআপ + শেয়ার") }, onClick = { showMenu = false; viewModel.backup(context, share = true) })
                            DropdownMenuItem(text = { Text("রিস্টোর (JSON)") }, onClick = { showMenu = false; restoreLauncher.launch("application/json") })
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Default.Add, "Add Product")
            }
        }
    ) { pad ->
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val isWide = maxWidth >= 600.dp
            Column(Modifier.widthIn(max = 900.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(
                        title = if (isFiltered) "দেখাচ্ছে" else "মোট প্রোডাক্ট",
                        value = "${products.size}",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setStockFilter(StockFilter.ALL) },
                        linkHint = "সব"
                    )
                    StatCard(
                        title = "মোট স্টক",
                        value = "${products.sumOf { it.stockQty }} পিস",
                        modifier = Modifier.weight(1f),
                        onClick = onHistory,
                        linkHint = "হিস্ট্রি"
                    )
                    StatCard(
                        title = "Low / Out",
                        value = "$lowCount / $outCount",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val next = when (stockFilter) {
                                StockFilter.LOW_STOCK -> StockFilter.OUT_OF_STOCK
                                StockFilter.OUT_OF_STOCK -> StockFilter.ALL
                                else -> StockFilter.LOW_STOCK
                            }
                            viewModel.setStockFilter(next)
                        },
                        linkHint = "ফিল্টার"
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(
                        title = "DP ভ্যালু",
                        value = formatTk(totalDpValue),
                        modifier = Modifier.weight(1f),
                        onClick = onReport,
                        linkHint = "রিপোর্ট"
                    )
                    StatCard(
                        title = "MRP ভ্যালু",
                        value = formatTk(totalMrpValue),
                        modifier = Modifier.weight(1f),
                        onClick = onReport,
                        linkHint = "রিপোর্ট"
                    )
                }
                Text(
                    if (isFiltered) "ফিল্টার করা হিসাব • মোট: ${all.size} প্রোডাক্ট, ${all.sumOf { it.stockQty }} পিস, DP ${formatTk(all.sumOf { it.totalDpValue })}"
                    else "মোট স্টকের হিসাব (কার্ডে ট্যাপ করে সম্পর্কিত পেজে যান)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.setQuery(it) },
                    modifier = Modifier.fillMaxWidth().testTag("search_input"),
                    placeholder = { Text("খুঁজুন: ব্র্যান্ড, মডেল, কালার, বারকোড, সাপ্লায়ার...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        Row {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setQuery("") }) { Icon(Icons.Default.Close, "Clear search") }
                            }
                            IconButton(onClick = onScan) { Icon(Icons.Default.QrCodeScanner, "Scan barcode") }
                        }
                    },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))

                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    brands.forEach { b ->
                        FilterChip(selected = brand == b, onClick = { viewModel.setBrand(b) }, label = { Text(b) })
                    }
                }
                Spacer(Modifier.height(6.dp))

                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StockFilter.values().forEach { f ->
                        FilterChip(
                            selected = stockFilter == f,
                            onClick = { viewModel.setStockFilter(f) },
                            label = {
                                Text(
                                    when (f) {
                                        StockFilter.ALL -> "সব"
                                        StockFilter.IN_STOCK -> "In Stock"
                                        StockFilter.LOW_STOCK -> "Low Stock"
                                        StockFilter.OUT_OF_STOCK -> "Out of Stock"
                                    }
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("দামের রেঞ্জ:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PriceField.values().forEach { f ->
                        FilterChip(selected = priceField == f, onClick = { viewModel.setPriceField(f) }, label = { Text(f.name) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minPriceText,
                        onValueChange = {
                            minPriceText = it
                            viewModel.setPriceRange(it.toDoubleOrNull(), maxPriceText.toDoubleOrNull())
                        },
                        label = { Text("Min ${priceField.name} ৳") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = {
                            maxPriceText = it
                            viewModel.setPriceRange(minPriceText.toDoubleOrNull(), it.toDoubleOrNull())
                        },
                        label = { Text("Max ${priceField.name} ৳") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${products.size}টি প্রোডাক্ট পাওয়া গেছে",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = { showSort = true },
                        label = { Text("সাজানো: $sortLabel") },
                        leadingIcon = { Icon(Icons.Default.Sort, null, modifier = Modifier.size(16.dp)) }
                    )
                    if (sortBy != SortBy.NEWEST) {
                        IconButton(onClick = { viewModel.setSortBy(SortBy.NEWEST) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, "সর্ট মুছুন")
                        }
                    }
                }
                if (isFiltered) {
                    Text(
                        "ফিল্টার: " + listOfNotNull(
                            query.takeIf { it.isNotBlank() }?.let { "খুঁজুন: '$it'" },
                            brand.takeIf { it != "All" }?.let { "ব্র্যান্ড: $it" },
                            if (stockFilter != StockFilter.ALL) "স্টক: ${when (stockFilter) { StockFilter.IN_STOCK -> "In Stock"; StockFilter.LOW_STOCK -> "Low Stock"; else -> "Out of Stock" }}" else null,
                            if (minPriceText.isNotBlank() || maxPriceText.isNotBlank()) "${priceField.name}: ${minPriceText.ifEmpty { "০" }} – ${maxPriceText.ifEmpty { "∞" }}" else null
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (isWide) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(products, key = { it.id }) { p ->
                            ProductCard(p, isDayMode, onOpen, onEdit, { showDelete = it }, viewModel)
                        }
                        if (products.isEmpty()) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                                Text("কোনো প্রোডাক্ট পাওয়া যায়নি। ফিল্টার বদলে দেখুন বা নতুন প্রোডাক্ট যোগ করুন।", modifier = Modifier.padding(16.dp))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(products, key = { it.id }) { p ->
                            ProductCard(p, isDayMode, onOpen, onEdit, { showDelete = it }, viewModel)
                        }
                        if (products.isEmpty()) {
                            item {
                                Text("কোনো প্রোডাক্ট পাওয়া যায়নি। ফিল্টার বদলে দেখুন বা নতুন প্রোডাক্ট যোগ করুন।", modifier = Modifier.padding(16.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showSort) {
            AlertDialog(
                onDismissRequest = { showSort = false },
                title = { Text("সাজান (Sort)") },
                text = {
                    Column {
                        SortBy.values().forEach { s ->
                            Row(
                                Modifier.fillMaxWidth().clickable { viewModel.setSortBy(s); showSort = false }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = sortBy == s, onClick = { viewModel.setSortBy(s); showSort = false })
                                Text(
                                    when (s) {
                                        SortBy.NEWEST -> "নতুন আগে"
                                        SortBy.NAME -> "নাম A-Z"
                                        SortBy.DP_LOW_HIGH -> "DP কম → বেশি"
                                        SortBy.DP_HIGH_LOW -> "DP বেশি → কম"
                                        SortBy.MRP_LOW_HIGH -> "MRP কম → বেশি"
                                        SortBy.STOCK_LOW_HIGH -> "স্টক কম → বেশি"
                                    }
                                )
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showSort = false }) { Text("বন্ধ") } }
            )
        }

        showDelete?.let { p ->
            AlertDialog(
                onDismissRequest = { showDelete = null },
                title = { Text("ডিলিট করবেন?") },
                text = { Text("${p.brand} ${p.modelName} মুছে যাবে।") },
                confirmButton = { TextButton(onClick = { viewModel.deleteProduct(p); showDelete = null }) { Text("ডিলিট", color = Color.Red) } },
                dismissButton = { TextButton(onClick = { showDelete = null }) { Text("বাতিল") } }
            )
        }

        scannedBarcode?.let { code ->
            val found = scannedProduct
            AlertDialog(
                onDismissRequest = { viewModel.clearScanned() },
                title = { Text(if (found != null) "স্ক্যান হয়েছে — স্টক ইন করুন" else "প্রোডাক্ট পাওয়া যায়নি") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Barcode: $code")
                        if (found != null) {
                            Text("${found.brand} ${found.modelName}", fontWeight = FontWeight.Bold)
                            Text("বর্তমান স্টক: ${found.stockQty} পিস")
                            OutlinedTextField(
                                value = stockInQty,
                                onValueChange = { stockInQty = it.filter { c -> c.isDigit() } },
                                label = { Text("কত পিস স্টক ইন করবেন?") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text("এই বারকোড দিয়ে কোনো প্রোডাক্ট নেই। নতুন প্রোডাক্ট হিসেবে যোগ করতে চাইলে Add-এ যান — বারকোড আগে থেকে ভরা থাকবে।")
                        }
                    }
                },
                confirmButton = {
                    if (found != null) {
                        TextButton(onClick = {
                            val qty = stockInQty.toIntOrNull() ?: 0
                            if (qty > 0) viewModel.stockIn(found, qty, "স্ক্যান করে স্টক ইন")
                            stockInQty = "1"; viewModel.clearScanned()
                        }) { Text("স্টক ইন করুন") }
                    } else {
                        TextButton(onClick = {
                            viewModel.setPendingBarcode(code); viewModel.clearScanned(); onAdd()
                        }) { Text("নতুন প্রোডাক্ট যোগ করুন") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        if (found != null) { viewModel.setQuery(code) }
                        viewModel.clearScanned()
                    }) { Text(if (found != null) "লিস্টে খুঁজুন" else "বন্ধ") }
                }
            )
        }
    }
}

@Composable
fun ProductCard(
    p: Product,
    isDayMode: Boolean,
    onOpen: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Product) -> Unit,
    viewModel: ProductViewModel
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(p.id) }
            .testTag("product_card_${p.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDayMode) 2.dp else 0.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Text(
                    "${p.brand} ${p.modelName}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                StockBadge(p)
            }
            Text(
                "${p.variant} • ${p.color}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (p.barcode.isNotEmpty()) {
                Text(
                    "Barcode: ${p.barcode}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("DP: ${formatTk(p.dp)}   RP: ${formatTk(p.rp)}", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text("MRP: ${formatTk(p.mrp)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "লাভ/পিস: ${formatTk(p.profitPerUnit)}   •   স্টক ভ্যালু (DP): ${formatTk(p.totalDpValue)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.adjustStock(p, -1) }) { Icon(Icons.Default.Remove, "Minus") }
                    Text("স্টক: ${p.stockQty}", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { viewModel.adjustStock(p, 1) }) { Icon(Icons.Default.Add, "Plus") }
                }
                Row {
                    IconButton(onClick = { onEdit(p.id) }) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { onDelete(p) }) { Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFDC2626)) }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(6.dp))
            // রিলেটেড লিংক রো
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { viewModel.setBrand(p.brand) },
                    label = { Text(p.brand, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = { onOpen(p.id) },
                    label = { Text("বিস্তারিত", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Info, null, Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = {
                        val targetUrl = p.relatedUrl.ifBlank { ShareUtil.gsmArenaSearchUrl(p) }
                        ShareUtil.openRelatedUrl(context, targetUrl)
                    },
                    label = { Text(if (p.relatedUrl.isNotBlank()) "কাস্টম লিংক" else "স্পেকস ও লিংক", maxLines = 1) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(15.dp)) }
                )
                AssistChip(
                    onClick = { ShareUtil.shareProductText(context, p) },
                    label = { Text("শেয়ার", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Share, null, Modifier.size(15.dp)) }
                )
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    linkHint: String? = null
) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (linkHint != null && onClick != null) {
                    Text(
                        "$linkHint →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(value, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun StockBadge(p: Product) {
    val (label, color) = when {
        p.isOutOfStock -> "Out of Stock" to Color(0xFFDC2626)
        p.isLowStock -> "Low Stock" to Color(0xFFFF6B00)
        else -> "In Stock" to Color(0xFF00A651)
    }
    Surface(color = color.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
        Text(
            label,
            color = color,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}
