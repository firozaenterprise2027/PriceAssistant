package com.dealer.stockhouse.data

import kotlinx.coroutines.flow.Flow

class ProductRepository(
    private val dao: ProductDao,
    private val movementDao: StockMovementDao? = null
) {
    val allProducts: Flow<List<Product>> = dao.getAllProducts()
    val allBrands: Flow<List<String>> = dao.getAllBrands()
    val allMovements: Flow<List<StockMovement>> =
        movementDao?.getAllMovements() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    fun search(query: String): Flow<List<Product>> =
        if (query.isBlank()) allProducts else dao.searchProducts(query.trim())

    suspend fun getById(id: Int) = dao.getProductById(id)
    suspend fun getByBarcode(barcode: String) = dao.getByBarcode(barcode)
    suspend fun getAllOnce() = dao.getAllProductsOnce()
    suspend fun add(product: Product) = dao.insert(product)
    suspend fun update(product: Product) = dao.update(product)
    suspend fun delete(product: Product) = dao.delete(product)
    suspend fun deleteById(id: Int) = dao.deleteById(id)

    // Stock In/Out + History একসাথে: স্টক বদল + হিস্ট্রি রেকর্ড
    suspend fun adjustStockWithHistory(product: Product, delta: Int, note: String = ""): Int {
        val newQty = (product.stockQty + delta).coerceAtLeast(0)
        val actualDelta = newQty - product.stockQty
        if (actualDelta != 0) {
            update(product.copy(stockQty = newQty))
            movementDao?.insert(
                StockMovement(
                    productId = product.id,
                    productName = "${product.brand} ${product.modelName}",
                    type = if (actualDelta > 0) "IN" else "OUT",
                    qty = kotlin.math.abs(actualDelta),
                    previousQty = product.stockQty,
                    newQty = newQty,
                    note = note.ifEmpty { "লিস্ট থেকে +/-" }
                )
            )
        }
        return newQty
    }

    suspend fun addMovement(m: StockMovement) = movementDao?.insert(m)
    fun movementsForProduct(id: Int): Flow<List<StockMovement>> =
        movementDao?.getMovementsForProduct(id) ?: kotlinx.coroutines.flow.flowOf(emptyList())
}
