package com.dealer.stockhouse.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Int): Product?

    // 360° Search: brand, model, variant, color, barcode, supplier — সবখানে খোঁজে
    @Query("""
        SELECT * FROM products
        WHERE brand LIKE '%' || :query || '%'
           OR modelName LIKE '%' || :query || '%'
           OR variant LIKE '%' || :query || '%'
           OR color LIKE '%' || :query || '%'
           OR barcode LIKE '%' || :query || '%'
           OR supplier LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
    """)
    fun searchProducts(query: String): Flow<List<Product>>

    @Query("SELECT DISTINCT brand FROM products ORDER BY brand ASC")
    fun getAllBrands(): Flow<List<String>>

    // Excel Import-এর জন্য: Barcode দিয়ে খোঁজা (থাকলে Update, না থাকলে Insert)
    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): Product?

    @Query("SELECT * FROM products WHERE brand = :brand AND modelName = :model AND variant = :variant LIMIT 1")
    suspend fun getByBrandModelVariant(brand: String, model: String, variant: String): Product?

    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    suspend fun getAllProductsOnce(): List<Product>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: Product): Long

    @Update
    suspend fun update(product: Product)

    @Delete
    suspend fun delete(product: Product)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: Int)
}
