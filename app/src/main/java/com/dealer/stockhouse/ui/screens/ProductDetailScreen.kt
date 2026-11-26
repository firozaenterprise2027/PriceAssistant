package com.dealer.stockhouse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.ui.ProductViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(viewModel: ProductViewModel, productId: Int, onBack: () -> Unit, onEdit: () -> Unit) {
    val scope = rememberCoroutineScope()
    // FIX (Audit): আগে Detail একবারই লোড হতো — Edit থেকে ফিরলে পুরোনো ডেটা দেখাত।
    // এখন Room Flow থেকে সরাসরি দেখে, এডিট/স্টক বদলালেই অটো আপডেট হয়।
    val allProducts by viewModel.allProductsForStats.collectAsState()
    val history by viewModel.movementsForProduct(productId).collectAsState(initial = emptyList())
    var product by remember { mutableStateOf<Product?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(productId, allProducts) {
        product = allProducts.find { it.id == productId }
            ?: viewModel.getProduct(productId)
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("প্রোডাক্ট বিস্তারিত") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete", tint = Color.Red) }
                })
        }
    ) { pad ->
        val p = product
        if (p == null) {
            Box(Modifier.padding(pad).padding(16.dp)) { Text("লোড হচ্ছে...") }
        } else {
            // FIX (Audit): Detail-এ scroll ছিল না — ছোট ফোন/ল্যান্ডস্কেপে নিচের বাটন দেখা যেত না
            Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${p.brand} ${p.modelName}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                StockBadge(p)
                Divider()
                DetailRow("ভ্যারিয়েন্ট", p.variant.ifEmpty { "-" })
                DetailRow("কালার", p.color.ifEmpty { "-" })
                DetailRow("Barcode / IMEI", p.barcode.ifEmpty { "-" })
                DetailRow("সাপ্লায়ার", p.supplier.ifEmpty { "-" })
                Divider()
                DetailRow("DP (Dealer Price)", formatTk(p.dp))
                DetailRow("RP (Retail Price)", formatTk(p.rp))
                DetailRow("MRP", formatTk(p.mrp))
                DetailRow("লাভ / পিস (RP - DP)", formatTk(p.profitPerUnit))
                Divider()
                DetailRow("স্টক", "${p.stockQty} পিস")
                DetailRow("Low Stock লিমিট", "${p.minStockAlert} পিস")
                DetailRow("মোট DP ভ্যালু", formatTk(p.totalDpValue))
                DetailRow("মোট MRP ভ্যালু", formatTk(p.totalMrpValue))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // FIX (Audit): +/- চাপলে UI তৎক্ষণাৎ আপডেট হয় — DB রিফেচের অপেক্ষা করতে হয় না
                    OutlinedButton(onClick = { val n = (p.stockQty - 1).coerceAtLeast(0); product = p.copy(stockQty = n); viewModel.adjustStock(p, -1) }, modifier = Modifier.weight(1f)) { Text("স্টক -1") }
                    Button(onClick = { product = p.copy(stockQty = p.stockQty + 1); viewModel.adjustStock(p, 1) }, modifier = Modifier.weight(1f)) { Text("স্টক +1") }
                }
                Text("টিপস: স্টক কমলে/বাড়লে লিস্ট থেকেও + / - করা যায়। Low Stock হলে লিস্টে কমলা ব্যাজ দেখাবে।", color = Color.Gray)
                Divider()
                Text("এই প্রোডাক্টের স্টক হিস্ট্রি", fontWeight = FontWeight.Bold)
                if (history.isEmpty()) {
                    Text("এখনো কোনো হিস্ট্রি নেই।", color = Color.Gray)
                } else {
                    history.take(5).forEach { m ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (m.isIn) "IN +${m.qty}" else "OUT -${m.qty}", color = if (m.isIn) Color(0xFF00A651) else Color.Red)
                            Text("${m.previousQty} → ${m.newQty} পিস", color = Color.Gray)
                        }
                        if (m.note.isNotEmpty()) Text(m.note, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                    if (history.size > 5) Text("আরও ${history.size - 5}টি — History স্ক্রিনে দেখুন", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (confirmDelete) {
            AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("ডিলিট করবেন?") },
                text = { Text("এই প্রোডাক্টটি স্থায়ীভাবে মুছে যাবে।") },
                confirmButton = { TextButton(onClick = { product?.let { viewModel.deleteProduct(it) }; confirmDelete = false; onBack() }) { Text("ডিলিট", color = Color.Red) } },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("বাতিল") } })
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray); Text(value, fontWeight = FontWeight.Medium)
    }
}
