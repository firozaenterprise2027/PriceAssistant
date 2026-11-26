package com.dealer.stockhouse.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.ui.PriceField
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.ui.SortBy
import com.dealer.stockhouse.ui.StockFilter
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
    // Excel Import: ফাইল পিকার — .xlsx সিলেক্ট করলেই ইমপোর্ট শুরু
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.importFromExcel(uri, context)
    }
    // Backup Restore: JSON ফাইল পিকার
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.restoreFromJson(uri, context)
    }
    LaunchedEffect(message) {
        if (message.isNotEmpty()) { snackbarHostState.showSnackbar(message); viewModel.clearMessage() }
    }

    LaunchedEffect(Unit) { viewModel.seedIfEmpty() }

    // FIX (Audit-2): ড্যাশবোর্ড আগে সবসময় পুরো স্টকের হিসাব দেখাত, ফিল্টার করলেও বদলাত না।
    // এখন ড্যাশবোর্ড ফিল্টার করা লিস্টের (products) হিসাব দেখায়, আর নিচে মোট স্টকের হিসাবও থাকে।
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
            TopAppBar(title = { Text("Dealer Stock House", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    // Barcode স্ক্যানার
                    IconButton(onClick = onScan) { Icon(Icons.Default.QrCodeScanner, "Scan Barcode") }
                    // Stock History
                    IconButton(onClick = onHistory) { Icon(Icons.Default.History, "Stock History") }
                    IconButton(onClick = { showSort = true }) { Icon(Icons.Default.Sort, "Sort") }
                    // FIX (Audit): Clear-এ এখন Min/Max টেক্সট ফিল্ডও মুছে যায়
                    IconButton(onClick = { viewModel.clearFilters(); minPriceText = ""; maxPriceText = "" }) { Icon(Icons.Default.ClearAll, "Clear") }
                    // Export / Import মেনু
                    Box {
                        IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, "More") }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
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
                })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Add Product") }
        }
    ) { pad ->
        // FIX (Audit): ট্যাবলেটে কনটেন্ট 900dp-এ সীমাবদ্ধ, মাঝখানে থাকে — পুরো চওড়া হয়ে যায় না
        BoxWithConstraints(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val isWide = maxWidth >= 600.dp
            Column(Modifier.widthIn(max = 900.dp).fillMaxWidth().padding(12.dp)) {

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(if (isFiltered) "দেখাচ্ছে" else "মোট প্রোডাক্ট", "${products.size}", Modifier.weight(1f))
                    StatCard("মোট স্টক", "${products.sumOf { it.stockQty }} পিস", Modifier.weight(1f))
                    StatCard("Low / Out", "$lowCount / $outCount", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("DP ভ্যালু", formatTk(totalDpValue), Modifier.weight(1f))
                    StatCard("MRP ভ্যালু", formatTk(totalMrpValue), Modifier.weight(1f))
                }
                // ফিল্টার চালু থাকলে বোঝা যায় এটা ফিল্টারের হিসাব, আর মোট কত ছিল তাও দেখা যায়
                Text(
                    if (isFiltered) "ফিল্টার করা হিসাব • মোট: ${all.size} প্রোডাক্ট, ${all.sumOf { it.stockQty }} পিস, DP ${formatTk(all.sumOf { it.totalDpValue })}"
                    else "মোট স্টকের হিসাব",
                    style = MaterialTheme.typography.bodySmall, color = Color.Gray,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.setQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("খুঁজুন: ব্র্যান্ড, মডেল, কালার, বারকোড, সাপ্লায়ার...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { viewModel.setQuery("") }) { Icon(Icons.Default.Close, null) } },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))

                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    brands.forEach { b ->
                        FilterChip(selected = brand == b, onClick = { viewModel.setBrand(b) }, label = { Text(b) })
                    }
                }
                Spacer(Modifier.height(8.dp))

                // FIX (Audit): স্টক ফিল্টার Row-এ horizontalScroll ছিল না — ছোট ফোনে "Out of Stock" কাটা যেত
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StockFilter.values().forEach { f ->
                        FilterChip(
                            selected = stockFilter == f,
                            onClick = { viewModel.setStockFilter(f) },
                            label = { Text(when (f) { StockFilter.ALL -> "সব"; StockFilter.IN_STOCK -> "In Stock"; StockFilter.LOW_STOCK -> "Low Stock"; StockFilter.OUT_OF_STOCK -> "Out of Stock" }) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                // দামের রেঞ্জ কোন দামের ভিত্তিতে — DP / RP / MRP
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("দামের রেঞ্জ:", modifier = Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall)
                    PriceField.values().forEach { f ->
                        FilterChip(selected = priceField == f, onClick = { viewModel.setPriceField(f) }, label = { Text(f.name) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minPriceText, onValueChange = {
                        minPriceText = it
                        viewModel.setPriceRange(it.toDoubleOrNull(), maxPriceText.toDoubleOrNull())
                    }, label = { Text("Min ${priceField.name} ৳") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = maxPriceText, onValueChange = {
                        maxPriceText = it
                        viewModel.setPriceRange(minPriceText.toDoubleOrNull(), it.toDoubleOrNull())
                    }, label = { Text("Max ${priceField.name} ৳") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Spacer(Modifier.height(8.dp))
                // FIX (Audit-2): কোন সর্ট চালু আছে, লিস্টেই দেখা যায় — চিপে ট্যাপ করলে সর্ট ডায়ালগ খোলে
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${products.size}টি প্রোডাক্ট পাওয়া গেছে", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.weight(1f))
                    AssistChip(
                        onClick = { showSort = true },
                        label = { Text("সাজানো: $sortLabel") },
                        leadingIcon = { Icon(Icons.Default.Sort, null, modifier = Modifier.size(16.dp)) }
                    )
                    if (sortBy != SortBy.NEWEST) {
                        IconButton(onClick = { viewModel.setSortBy(SortBy.NEWEST) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, "সর্ট মুছুন") }
                    }
                }
                // চালু ফিল্টারগুলোর সারাংশ — ব্র্যান্ড / স্টক / দাম / সার্চ
                if (isFiltered) {
                    Text(
                        "ফিল্টার: " + listOfNotNull(
                            query.takeIf { it.isNotBlank() }?.let { "খুঁজুন: '$it'" },
                            brand.takeIf { it != "All" }?.let { "ব্র্যান্ড: $it" },
                            if (stockFilter != StockFilter.ALL) "স্টক: ${when (stockFilter) { StockFilter.IN_STOCK -> "In Stock"; StockFilter.LOW_STOCK -> "Low Stock"; else -> "Out of Stock" }}" else null,
                            if (minPriceText.isNotBlank() || maxPriceText.isNotBlank()) "DP: ${minPriceText.ifEmpty { "০" }} – ${maxPriceText.ifEmpty { "∞" }}" else null
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall, color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // FIX (Audit): LazyColumn-এ weight(1f) ছিল না — ছোট/ল্যান্ডস্কেপ স্ক্রিনে লিস্টের উচ্চতা নিয়ে সমস্যা হতো।
                // ট্যাবলেট/ওয়াইড স্ক্রিনে 2-কলাম গ্রিড, ফোনে 1-কলাম লিস্ট।
                if (isWide) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(top = 8.dp)
                    ) {
                        items(products, key = { it.id }) { p ->
                            ProductCard(p, onOpen, onEdit, { showDelete = it }, viewModel)
                        }
                        if (products.isEmpty()) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) { Text("কোনো প্রোডাক্ট পাওয়া যায়নি। ফিল্টার বদলে দেখুন বা নতুন প্রোডাক্ট যোগ করুন।", modifier = Modifier.padding(16.dp)) }
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                        items(products, key = { it.id }) { p ->
                            ProductCard(p, onOpen, onEdit, { showDelete = it }, viewModel)
                        }
                        if (products.isEmpty()) {
                            item { Text("কোনো প্রোডাক্ট পাওয়া যায়নি। ফিল্টার বদলে দেখুন বা নতুন প্রোডাক্ট যোগ করুন।", modifier = Modifier.padding(16.dp)) }
                        }
                    }
                }
            }
        }

        if (showSort) {
            AlertDialog(onDismissRequest = { showSort = false }, title = { Text("সাজান (Sort)") },
                text = {
                    Column {
                        SortBy.values().forEach { s ->
                            Row(Modifier.fillMaxWidth().clickable { viewModel.setSortBy(s); showSort = false }.padding(10.dp)) {
                                RadioButton(selected = sortBy == s, onClick = { viewModel.setSortBy(s); showSort = false })
                                Text(when (s) { SortBy.NEWEST -> "নতুন আগে"; SortBy.NAME -> "নাম A-Z"; SortBy.DP_LOW_HIGH -> "DP কম → বেশি"; SortBy.DP_HIGH_LOW -> "DP বেশি → কম"; SortBy.MRP_LOW_HIGH -> "MRP কম → বেশি"; SortBy.STOCK_LOW_HIGH -> "স্টক কম → বেশি" })
                            }
                        }
                    }
                }, confirmButton = { TextButton(onClick = { showSort = false }) { Text("বন্ধ") } })
        }

        showDelete?.let { p ->
            AlertDialog(onDismissRequest = { showDelete = null }, title = { Text("ডিলিট করবেন?") },
                text = { Text("${p.brand} ${p.modelName} মুছে যাবে।") },
                confirmButton = { TextButton(onClick = { viewModel.deleteProduct(p); showDelete = null }) { Text("ডিলিট", color = Color.Red) } },
                dismissButton = { TextButton(onClick = { showDelete = null }) { Text("বাতিল") } })
        }

        // Scan-to-Stock-In ডায়ালগ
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
                                singleLine = true, modifier = Modifier.fillMaxWidth()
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
fun ProductCard(p: Product, onOpen: (Int) -> Unit, onEdit: (Int) -> Unit, onDelete: (Product) -> Unit, viewModel: ProductViewModel) {
    Card(Modifier.fillMaxWidth().clickable { onOpen(p.id) }) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                // FIX: লম্বা নামে ব্যাজ চাপা পড়ত — title-এ weight + ellipsis
                Text("${p.brand} ${p.modelName}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                StockBadge(p)
            }
            Text("${p.variant} • ${p.color}", color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (p.barcode.isNotEmpty()) Text("Barcode: ${p.barcode}", color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            // FIX: এক লাইনে ৩টি দাম ছোট ফোনে কাটা যেত — ২ লাইনে ভাগ করা
            Text("DP: ${formatTk(p.dp)}   RP: ${formatTk(p.rp)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("MRP: ${formatTk(p.mrp)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("লাভ/পিস: ${formatTk(p.profitPerUnit)}   •   স্টক ভ্যালু (DP): ${formatTk(p.totalDpValue)}", color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.adjustStock(p, -1) }) { Icon(Icons.Default.Remove, "Minus") }
                    Text("স্টক: ${p.stockQty}", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { viewModel.adjustStock(p, 1) }) { Icon(Icons.Default.Add, "Plus") }
                }
                Row {
                    IconButton(onClick = { onEdit(p.id) }) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { onDelete(p) }) { Icon(Icons.Default.Delete, "Delete", tint = Color.Red) }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    // FIX: বড় টাকার অঙ্কে টেক্সট কাটা যেত — maxLines + ellipsis
    Card(modifier) { Column(Modifier.padding(10.dp)) { Text(title, style = MaterialTheme.typography.bodySmall, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(value, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
}

@Composable
fun StockBadge(p: Product) {
    val (label, color) = when {
        p.isOutOfStock -> "Out of Stock" to Color.Red
        p.isLowStock -> "Low Stock" to Color(0xFFFF6B00)
        else -> "In Stock" to Color(0xFF00A651)
    }
    Surface(color = color.copy(alpha = 0.12f), shape = MaterialTheme.shapes.small) {
        Text(label, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), maxLines = 1)
    }
}
