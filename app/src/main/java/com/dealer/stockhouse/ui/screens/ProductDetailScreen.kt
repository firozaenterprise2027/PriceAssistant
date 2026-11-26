package com.dealer.stockhouse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.ui.ProductViewModel
import com.dealer.stockhouse.util.ShareUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    viewModel: ProductViewModel,
    productId: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onFilterBrand: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val allProducts by viewModel.allProductsForStats.collectAsState()
    val isDayMode by viewModel.isDayMode.collectAsState()
    val history by viewModel.movementsForProduct(productId).collectAsState(initial = emptyList())
    var product by remember { mutableStateOf<Product?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(productId, allProducts) {
        product = allProducts.find { it.id == productId }
            ?: viewModel.getProduct(productId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("প্রোডাক্ট বিস্তারিত") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleDayMode() }) {
                        Icon(
                            if (isDayMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = if (isDayMode) "Night Mode" else "Day Mode"
                        )
                    }
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFDC2626)) }
                }
            )
        }
    ) { pad ->
        val p = product
        if (p == null) {
            Box(Modifier.padding(pad).padding(16.dp)) { Text("লোড হচ্ছে...") }
        } else {
            Column(
                Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${p.brand} ${p.modelName}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                StockBadge(p)
                HorizontalDivider()
                DetailRow("ভ্যারিয়েন্ট", p.variant.ifEmpty { "-" })
                DetailRow("কালার", p.color.ifEmpty { "-" })
                DetailRow("Barcode / IMEI", p.barcode.ifEmpty { "-" })
                DetailRow("সাপ্লায়ার", p.supplier.ifEmpty { "-" })
                HorizontalDivider()
                DetailRow("DP (Dealer Price)", formatTk(p.dp))
                DetailRow("RP (Retail Price)", formatTk(p.rp))
                DetailRow("MRP", formatTk(p.mrp))
                DetailRow("লাভ / পিস (RP - DP)", formatTk(p.profitPerUnit))
                HorizontalDivider()
                DetailRow("স্টক", "${p.stockQty} পিস")
                DetailRow("Low Stock লিমিট", "${p.minStockAlert} পিস")
                DetailRow("মোট DP ভ্যালু", formatTk(p.totalDpValue))
                DetailRow("মোট MRP ভ্যালু", formatTk(p.totalMrpValue))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val n = (p.stockQty - 1).coerceAtLeast(0)
                            product = p.copy(stockQty = n)
                            viewModel.adjustStock(p, -1)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("স্টক -1") }
                    Button(
                        onClick = {
                            product = p.copy(stockQty = p.stockQty + 1)
                            viewModel.adjustStock(p, 1)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("স্টক +1") }
                }

                // রিলেটেড লিংকসমূহ কার্ড
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("রিলেটেড লিংকসমূহ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        if (p.relatedUrl.isNotBlank()) {
                            RelatedLinkRow(
                                icon = Icons.Default.Link,
                                label = "কাস্টম প্রোডাক্ট লিংক",
                                subtitle = p.relatedUrl,
                                onClick = { ShareUtil.openRelatedUrl(context, p.relatedUrl) }
                            )
                        }
                        RelatedLinkRow(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            label = "GSMArena-তে স্পেকস দেখুন",
                            subtitle = "${p.brand} ${p.modelName}",
                            onClick = { ShareUtil.openRelatedUrl(context, ShareUtil.gsmArenaSearchUrl(p)) }
                        )
                        RelatedLinkRow(
                            icon = Icons.Default.Search,
                            label = "Google-এ দাম ও রিভিউ খুঁজুন",
                            subtitle = "${p.brand} ${p.modelName} price in Bangladesh",
                            onClick = { ShareUtil.openRelatedUrl(context, ShareUtil.googleSearchUrl("${p.brand} ${p.modelName} price in Bangladesh")) }
                        )
                        RelatedLinkRow(
                            icon = Icons.Default.FilterList,
                            label = "${p.brand} ব্র্যান্ডের সব প্রোডাক্ট দেখুন",
                            subtitle = "স্টক লিস্টে ফিল্টার করুন",
                            onClick = { onFilterBrand(p.brand) }
                        )
                        RelatedLinkRow(
                            icon = Icons.Default.Share,
                            label = "প্রোডাক্ট তথ্য ও দাম শেয়ার করুন",
                            subtitle = "WhatsApp / Messenger / SMS",
                            onClick = { ShareUtil.shareProductText(context, p) }
                        )
                    }
                }

                HorizontalDivider()
                Text("এই প্রোডাক্টের স্টক হিস্ট্রি", fontWeight = FontWeight.Bold)
                if (history.isEmpty()) {
                    Text("এখনো কোনো হিস্ট্রি নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    history.take(5).forEach { m ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (m.isIn) "IN +${m.qty}" else "OUT -${m.qty}", color = if (m.isIn) Color(0xFF00A651) else Color(0xFFDC2626))
                            Text("${m.previousQty} → ${m.newQty} পিস", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (m.note.isNotEmpty()) Text(m.note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    if (history.size > 5) Text("আরও ${history.size - 5}টি — History স্ক্রিনে দেখুন", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("ডিলিট করবেন?") },
                text = { Text("এই প্রোডাক্টটি স্থায়ীভাবে মুছে যাবে।") },
                confirmButton = { TextButton(onClick = { product?.let { viewModel.deleteProduct(it) }; confirmDelete = false; onBack() }) { Text("ডিলিট", color = Color.Red) } },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("বাতিল") } }
            )
        }
    }
}

@Composable
private fun RelatedLinkRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}
