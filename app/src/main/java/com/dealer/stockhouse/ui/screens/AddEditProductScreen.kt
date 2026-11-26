package com.dealer.stockhouse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.ui.ProductViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    viewModel: ProductViewModel,
    productId: Int?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var variant by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var dp by remember { mutableStateOf("") }
    var rp by remember { mutableStateOf("") }
    var mrp by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var minAlert by remember { mutableStateOf("2") }
    var supplier by remember { mutableStateOf("") }
    var relatedUrl by remember { mutableStateOf("") }
    var existing by remember { mutableStateOf<Product?>(null) }
    var error by remember { mutableStateOf("") }
    val pendingBarcode by viewModel.pendingBarcode.collectAsState()

    // স্ক্যান থেকে Add-এ এলে বারকোড আগে থেকে ভরা থাকে
    LaunchedEffect(pendingBarcode) {
        if (productId == null && pendingBarcode.isNotBlank() && barcode.isBlank()) {
            barcode = pendingBarcode
            viewModel.clearPendingBarcode()
        }
    }

    LaunchedEffect(productId) {
        if (productId != null) {
            scope.launch {
                val p = viewModel.getProduct(productId)
                existing = p
                p?.let {
                    brand = it.brand; model = it.modelName; variant = it.variant
                    color = it.color; barcode = it.barcode
                    dp = it.dp.toString(); rp = it.rp.toString(); mrp = it.mrp.toString()
                    stock = it.stockQty.toString(); minAlert = it.minStockAlert.toString()
                    supplier = it.supplier; relatedUrl = it.relatedUrl
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(if (productId == null) "নতুন প্রোডাক্ট যোগ করুন" else "প্রোডাক্ট এডিট করুন") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(brand, { brand = it }, label = { Text("ব্র্যান্ড *  (Samsung / Xiaomi / Oppo...)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(model, { model = it }, label = { Text("মডেল *  (Galaxy A55, Redmi Note 13...)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(variant, { variant = it }, label = { Text("ভ্যারিয়েন্ট  (8GB / 256GB)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(color, { color = it }, label = { Text("কালার") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode / IMEI / Serial") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(dp, { dp = it }, label = { Text("DP — Dealer Price (৳) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(rp, { rp = it }, label = { Text("RP — Retail Price (৳) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(mrp, { mrp = it }, label = { Text("MRP (৳) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            val dpV = dp.toDoubleOrNull() ?: 0.0
            val rpV = rp.toDoubleOrNull() ?: 0.0
            if (dpV > 0 && rpV > 0) Text("লাভ/পিস: ${formatTk(rpV - dpV)}", color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(stock, { stock = it }, label = { Text("স্টক পরিমাণ (পিস) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(minAlert, { minAlert = it }, label = { Text("Low Stock অ্যালার্ট — কত পিসের নিচে গেলে সতর্ক করবে") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(supplier, { supplier = it }, label = { Text("সাপ্লায়ার / ডিলার") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(relatedUrl, { relatedUrl = it }, label = { Text("রিলেটেড লিংক (URL — ঐচ্ছিক)") }, placeholder = { Text("https://...") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))

            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)

            Button(onClick = {
                if (brand.isBlank() || model.isBlank()) { error = "ব্র্যান্ড ও মডেল অবশ্যই দিতে হবে।"; return@Button }
                scope.launch {
                    // 0) IMEI ভ্যালিডেশন — Barcode 15 ডিজিটের সংখ্যা হলে সেটা IMEI হিসেবে Luhn চেক হয়
                    val bc = barcode.trim()
                    if (bc.length == 15 && bc.all { it.isDigit() } && !com.dealer.stockhouse.util.ImeiValidator.isValid(bc)) {
                        error = "ভুল IMEI — Check Digit মিলছে না (${com.dealer.stockhouse.util.ImeiValidator.messageFor(com.dealer.stockhouse.util.ImeiValidator.validate(bc))})"
                        return@launch
                    }
                    // 1) ডুপ্লিকেট Barcode চেক (নিজের প্রোডাক্ট বাদে)
                    val dup = viewModel.findDuplicateBarcode(bc, existing?.id ?: 0)
                    if (dup != null) {
                        error = "এই Barcode দিয়ে আরেকটি প্রোডাক্ট আছে: ${dup.brand} ${dup.modelName}"
                        return@launch
                    }
                    // 2) দামের ভ্যালিডেশন
                    val dpD = dp.toDoubleOrNull(); val rpD = rp.toDoubleOrNull(); val mrpD = mrp.toDoubleOrNull()
                    if (dpD == null || rpD == null || mrpD == null) { error = "DP, RP, MRP সঠিক সংখ্যায় দিন।"; return@launch }
                    if (dpD < 0 || rpD < 0 || mrpD < 0) { error = "দাম নেগেটিভ হতে পারবে না।"; return@launch }
                    if (!(dpD <= rpD && rpD <= mrpD)) { error = "দাম হতে হবে: DP ≤ RP ≤ MRP।"; return@launch }
                    val stockInt = stock.toIntOrNull() ?: 0
                    if (stockInt < 0) { error = "স্টক নেগেটিভ হতে পারবে না।"; return@launch }
                    // 3) সেভ
                    val product = Product(
                        id = existing?.id ?: 0,
                        brand = brand.trim(), modelName = model.trim(), variant = variant.trim(),
                        color = color.trim(), barcode = barcode.trim(),
                        dp = dpD, rp = rpD, mrp = mrpD,
                        stockQty = stockInt,
                        minStockAlert = minAlert.toIntOrNull() ?: 2,
                        supplier = supplier.trim(),
                        relatedUrl = relatedUrl.trim(),
                        createdAt = existing?.createdAt ?: System.currentTimeMillis()
                    )
                    if (existing == null) viewModel.addProduct(product) else viewModel.updateProduct(product)
                    onBack()
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (productId == null) "সেভ করুন" else "আপডেট করুন")
            }
        }
    }
}
