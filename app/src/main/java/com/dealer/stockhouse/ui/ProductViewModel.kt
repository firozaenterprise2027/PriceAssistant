package com.dealer.stockhouse.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dealer.stockhouse.data.AppDatabase
import com.dealer.stockhouse.data.Product
import com.dealer.stockhouse.data.ProductRepository
import com.dealer.stockhouse.data.SeedData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class StockFilter { ALL, IN_STOCK, LOW_STOCK, OUT_OF_STOCK }
enum class SortBy { NEWEST, NAME, DP_LOW_HIGH, DP_HIGH_LOW, MRP_LOW_HIGH, STOCK_LOW_HIGH }
enum class PriceField { DP, RP, MRP }

@OptIn(ExperimentalCoroutinesApi::class)
class ProductViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("dealer_stock_prefs", android.content.Context.MODE_PRIVATE)
    private val _isDayMode = MutableStateFlow(prefs.getBoolean("day_mode", true))
    val isDayMode: StateFlow<Boolean> = _isDayMode.asStateFlow()
    fun toggleDayMode() {
        val next = !_isDayMode.value
        _isDayMode.value = next
        prefs.edit().putBoolean("day_mode", next).apply()
    }

    private val repository: ProductRepository
    init {
        val db = AppDatabase.getDatabase(app)
        repository = ProductRepository(db.productDao(), db.stockMovementDao())
    }

    // Stock In/Out History
    val allMovements = repository.allMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI-কে জানানো হয়: শেষ এক্সপোর্ট/ইমপোর্টের ফলাফল
    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()
    fun clearMessage() { _message.value = "" }

    // ---- 360° Search State ----
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedBrand = MutableStateFlow("All")
    val selectedBrand: StateFlow<String> = _selectedBrand.asStateFlow()

    private val _stockFilter = MutableStateFlow(StockFilter.ALL)
    val stockFilter: StateFlow<StockFilter> = _stockFilter.asStateFlow()

    private val _sortBy = MutableStateFlow(SortBy.NEWEST)
    val sortBy: StateFlow<SortBy> = _sortBy.asStateFlow()

    // Price range filter — DP / RP / MRP যেকোনো একটার ভিত্তিতে
    private val _minPrice = MutableStateFlow<Double?>(null)
    private val _maxPrice = MutableStateFlow<Double?>(null)
    private val _priceField = MutableStateFlow(PriceField.DP)
    val priceField: StateFlow<PriceField> = _priceField.asStateFlow()

    // Scan-to-Stock-In: স্ক্যান করা বারকোড + পাওয়া প্রোডাক্ট (null = পাওয়া যায়নি)
    private val _scannedBarcode = MutableStateFlow<String?>(null)
    val scannedBarcode: StateFlow<String?> = _scannedBarcode.asStateFlow()
    private val _scannedProduct = MutableStateFlow<Product?>(null)
    val scannedProduct: StateFlow<Product?> = _scannedProduct.asStateFlow()
    // Add ফর্মে বারকোড আগে থেকে ভরার জন্য
    private val _pendingBarcode = MutableStateFlow("")
    val pendingBarcode: StateFlow<String> = _pendingBarcode.asStateFlow()
    fun clearScanned() { _scannedBarcode.value = null; _scannedProduct.value = null }
    fun setPendingBarcode(b: String) { _pendingBarcode.value = b }
    fun clearPendingBarcode() { _pendingBarcode.value = "" }

    val brands: StateFlow<List<String>> =
        repository.allBrands
            .map { listOf("All") + it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    // Search + Brand + Stock + Price + Sort — সব একসাথে
    val products: StateFlow<List<Product>> = combine(
        _query.flatMapLatest { repository.search(it) },
        combine(_selectedBrand, _stockFilter, _sortBy) { brand, stock, sort -> Triple(brand, stock, sort) },
        combine(_minPrice, _maxPrice, _priceField) { minP, maxP, field -> Triple(minP, maxP, field) }
    ) { list, (brand, stock, sort), (minP, maxP, field) ->
        var result = list
        if (brand != "All") result = result.filter { it.brand == brand }
        result = when (stock) {
            StockFilter.ALL -> result
            StockFilter.IN_STOCK -> result.filter { it.isInStock }
            StockFilter.LOW_STOCK -> result.filter { it.isLowStock }
            StockFilter.OUT_OF_STOCK -> result.filter { it.isOutOfStock }
        }
        fun priceOf(p: Product) = when (field) { PriceField.DP -> p.dp; PriceField.RP -> p.rp; PriceField.MRP -> p.mrp }
        minP?.let { min -> result = result.filter { p -> priceOf(p) >= min } }
        maxP?.let { max -> result = result.filter { p -> priceOf(p) <= max } }
        result = when (sort) {
            SortBy.NEWEST -> result.sortedByDescending { it.createdAt }
            SortBy.NAME -> result.sortedBy { it.modelName }
            SortBy.DP_LOW_HIGH -> result.sortedBy { it.dp }
            SortBy.DP_HIGH_LOW -> result.sortedByDescending { it.dp }
            SortBy.MRP_LOW_HIGH -> result.sortedBy { it.mrp }
            SortBy.STOCK_LOW_HIGH -> result.sortedBy { it.stockQty }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dashboard হিসাব — শুধু ফিল্টার করা লিস্ট নয়, পুরো স্টকের হিসাব চাইলে allProducts ব্যবহার করুন
    val allProductsForStats: StateFlow<List<Product>> =
        repository.allProducts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---- CRUD ----
    fun setQuery(q: String) { _query.value = q }
    fun setBrand(b: String) { _selectedBrand.value = b }
    fun setStockFilter(f: StockFilter) { _stockFilter.value = f }
    fun setSortBy(s: SortBy) { _sortBy.value = s }
    fun setPriceRange(min: Double?, max: Double?) { _minPrice.value = min; _maxPrice.value = max }
    fun setPriceField(f: PriceField) { _priceField.value = f }
    fun clearFilters() {
        _query.value = ""; _selectedBrand.value = "All"
        _stockFilter.value = StockFilter.ALL; _sortBy.value = SortBy.NEWEST
        _minPrice.value = null; _maxPrice.value = null; _priceField.value = PriceField.DP
    }

    // স্ক্যান করা বারকোড দিয়ে প্রোডাক্ট খোঁজা — পেলে Stock-In ডায়ালগ, না পেলে Add ফর্ম
    // স্ক্যানার স্ক্রিনেই IMEI Luhn ভ্যালিডেশন হয়; এখানে আবার সেফটি চেক + DB লুকআপ
    fun onBarcodeScanned(code: String) = viewModelScope.launch {
        val normalized = com.dealer.stockhouse.util.ImeiValidator.normalize(code).ifEmpty { code.trim() }
        _scannedBarcode.value = normalized
        _scannedProduct.value = repository.getByBarcode(normalized) ?: repository.getByBarcode(code.trim())
        if (_scannedProduct.value == null) {
            _message.value = "এই বারকোডের প্রোডাক্ট পাওয়া যায়নি: $normalized"
        }
    }

    // ডুপ্লিকেট Barcode চেক — Add/Edit-এ সেভের আগে ডাকা হয়
    suspend fun findDuplicateBarcode(barcode: String, excludeId: Int = 0): Product? {
        if (barcode.isBlank()) return null
        val found = repository.getByBarcode(barcode.trim())
        return if (found != null && found.id != excludeId) found else null
    }

    fun movementsForProduct(id: Int) = repository.movementsForProduct(id)

    fun addProduct(p: Product) = viewModelScope.launch {
        repository.add(p)
        _message.value = "সেভ হয়েছে: ${p.brand} ${p.modelName}"
        // নতুন প্রোডাক্টের স্টকও হিস্ট্রিতে IN হিসেবে থাকে
        if (p.stockQty > 0) {
            repository.addMovement(
                com.dealer.stockhouse.data.StockMovement(
                    productId = 0, productName = "${p.brand} ${p.modelName}",
                    type = "IN", qty = p.stockQty, previousQty = 0, newQty = p.stockQty,
                    note = "নতুন প্রোডাক্ট যোগ"
                )
            )
        }
    }
    fun updateProduct(p: Product) = viewModelScope.launch {
        repository.update(p)
        _message.value = "আপডেট হয়েছে: ${p.brand} ${p.modelName}"
    }
    fun deleteProduct(p: Product) = viewModelScope.launch {
        repository.delete(p)
        _message.value = "ডিলিট হয়েছে: ${p.brand} ${p.modelName}"
    }

    // এখন adjustStock হিস্ট্রিসহ — +/- করলেই History-তে রেকর্ড হয়
    fun adjustStock(product: Product, delta: Int, note: String = "") = viewModelScope.launch {
        repository.adjustStockWithHistory(product, delta, note)
    }

    // স্পষ্ট Stock In / Out: যেমন ১০ পিস মাল এলো, বা ৫ পিস বিক্রি হলো
    fun stockIn(product: Product, qty: Int, note: String = "স্টক ইন") = adjustStock(product, qty, note)
    fun stockOut(product: Product, qty: Int, note: String = "স্টক আউট") = adjustStock(product, -qty, note)

    // ---- Excel Import ----
    fun importFromExcel(uri: android.net.Uri, context: android.content.Context) = viewModelScope.launch {
        try {
            val parsed = com.dealer.stockhouse.util.ExcelUtil.parseExcel(context, uri)
            var inserted = 0; var updated = 0; var skipped = 0
            val db = AppDatabase.getDatabase(context)
            val dao = db.productDao()
            for (p in parsed) {
                val existing = if (p.barcode.isNotBlank()) dao.getByBarcode(p.barcode)
                    else dao.getByBrandModelVariant(p.brand, p.modelName, p.variant)
                if (existing == null) {
                    dao.insert(p); inserted++
                } else {
                    // দাম/স্টক আপডেট হয়, পুরোনো ID ও createdAt থাকে
                    dao.update(p.copy(id = existing.id, createdAt = existing.createdAt)); updated++
                }
            }
            _message.value = "ইমপোর্ট সম্পন্ন: নতুন ${inserted}টি, আপডেট ${updated}টি, বাদ ${skipped}টি"
        } catch (e: Exception) {
            _message.value = "ইমপোর্ট ব্যর্থ: ${e.message}"
        }
    }

    // Export: list = null হলে সব, না হলে ফিল্টার করা লিস্ট
    fun exportExcel(context: android.content.Context, list: List<Product>? = null, share: Boolean = false) = viewModelScope.launch {
        try {
            val data = list ?: repository.getAllOnce()
            val file = com.dealer.stockhouse.util.ExcelUtil.exportToExcel(context, data)
            _message.value = "Excel এক্সপোর্ট হয়েছে (${data.size}টি): ${file.name}"
            if (share) com.dealer.stockhouse.util.ShareUtil.shareFile(context, file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        } catch (e: Exception) {
            _message.value = "Excel এক্সপোর্ট ব্যর্থ: ${e.message}"
        }
    }

    fun exportPdf(context: android.content.Context, list: List<Product>? = null, share: Boolean = false) = viewModelScope.launch {
        try {
            val data = list ?: repository.getAllOnce()
            val file = com.dealer.stockhouse.util.PdfUtil.exportToPdf(context, data)
            _message.value = "PDF এক্সপোর্ট হয়েছে (${data.size}টি): ${file.name}"
            if (share) com.dealer.stockhouse.util.ShareUtil.shareFile(context, file, "application/pdf")
        } catch (e: Exception) {
            _message.value = "PDF এক্সপোর্ট ব্যর্থ: ${e.message}"
        }
    }

    // Backup / Restore (JSON)
    fun backup(context: android.content.Context, share: Boolean = false) = viewModelScope.launch {
        try {
            val all = repository.getAllOnce()
            val movements = repository.allMovements.first()
            val file = com.dealer.stockhouse.util.BackupUtil.backupToJson(context, all, movements)
            _message.value = "ব্যাকআপ হয়েছে (${all.size}টি প্রোডাক্ট): ${file.name}"
            if (share) com.dealer.stockhouse.util.ShareUtil.shareFile(context, file, "application/json")
        } catch (e: Exception) {
            _message.value = "ব্যাকআপ ব্যর্থ: ${e.message}"
        }
    }

    fun restoreFromJson(uri: android.net.Uri, context: android.content.Context) = viewModelScope.launch {
        try {
            val parsed = com.dealer.stockhouse.util.BackupUtil.parseBackup(context, uri)
            var inserted = 0; var updated = 0
            val db = AppDatabase.getDatabase(context)
            val dao = db.productDao()
            for (p in parsed.products) {
                val existing = if (p.barcode.isNotBlank()) dao.getByBarcode(p.barcode)
                    else dao.getByBrandModelVariant(p.brand, p.modelName, p.variant)
                if (existing == null) { dao.insert(p); inserted++ }
                else { dao.update(p.copy(id = existing.id, createdAt = existing.createdAt)); updated++ }
            }
            // হিস্ট্রিও ফিরিয়ে আনা হয় (id নতুন হবে, productId পুরোনো থাকতে পারে — নাম দিয়ে বোঝা যায়)
            parsed.movements.forEach { repository.addMovement(it.copy(id = 0)) }
            _message.value = "রিস্টোর সম্পন্ন: নতুন ${inserted}টি, আপডেট ${updated}টি, হিস্ট্রি ${parsed.movements.size}টি"
        } catch (e: Exception) {
            _message.value = "রিস্টোর ব্যর্থ: ${e.message}"
        }
    }

    fun exportTemplate(context: android.content.Context) = viewModelScope.launch {
        try {
            val file = com.dealer.stockhouse.util.ExcelUtil.templateFile(context)
            _message.value = "টেমপ্লেট তৈরি: ${file.name} — এতে ডেটা ভরে ইমপোর্ট করুন"
        } catch (e: Exception) {
            _message.value = "টেমপ্লেট ব্যর্থ: ${e.message}"
        }
    }

    suspend fun getProduct(id: Int) = repository.getById(id)

    fun seedIfEmpty() = viewModelScope.launch {
        // প্রথম রানে ডেটা না থাকলে স্যাম্পল ঢোকান
        val current = repository.allProducts.first()
        if (current.isEmpty()) {
            SeedData.sampleProducts().forEach { repository.add(it) }
        }
    }
}
