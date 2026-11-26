package com.dealer.stockhouse.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
@Database(entities = [Product::class, StockMovement::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun stockMovementDao(): StockMovementDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                // FIX (Audit): খালি SeedCallback মুছে দেওয়া হয়েছে।
                // স্যাম্পল ডেটা ProductViewModel.seedIfEmpty() থেকে ঢোকে।
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dealer_stock_house.db"
                )
                    // v1 -> v2: stock_movements টেবিল যোগ হয়েছে।
                    // পুরোনো অ্যাপ আপডেট করলে ডেটা মুছে নতুন টেবিল বানাবে — প্রোডাকশনে Migration লিখতে হবে।
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object SeedData {
    fun sampleProducts() = listOf(
        Product(brand = "Samsung", modelName = "Galaxy A55 5G", variant = "8GB / 256GB", color = "Awesome Navy", barcode = "8806095", dp = 38500.0, rp = 42500.0, mrp = 44999.0, stockQty = 12, minStockAlert = 3, supplier = "Samsung Dealer"),
        Product(brand = "Samsung", modelName = "Galaxy A15", variant = "6GB / 128GB", color = "Black", barcode = "8806096", dp = 18500.0, rp = 20500.0, mrp = 21999.0, stockQty = 2, minStockAlert = 3, supplier = "Samsung Dealer"),
        Product(brand = "Xiaomi", modelName = "Redmi Note 13 Pro", variant = "8GB / 256GB", color = "Ocean Teal", barcode = "69375", dp = 27500.0, rp = 30500.0, mrp = 32999.0, stockQty = 18, minStockAlert = 4, supplier = "Xiaomi BD"),
        Product(brand = "Xiaomi", modelName = "Redmi 13C", variant = "6GB / 128GB", color = "Glacier White", barcode = "69376", dp = 12500.0, rp = 13999.0, mrp = 14999.0, stockQty = 0, minStockAlert = 5, supplier = "Xiaomi BD"),
        Product(brand = "Oppo", modelName = "Reno 11", variant = "12GB / 256GB", color = "Wave Green", barcode = "69410", dp = 42500.0, rp = 46999.0, mrp = 49999.0, stockQty = 7, minStockAlert = 2, supplier = "Oppo Dealer"),
        Product(brand = "Vivo", modelName = "V30", variant = "12GB / 256GB", color = "Peacock Green", barcode = "69420", dp = 45500.0, rp = 49999.0, mrp = 52999.0, stockQty = 9, minStockAlert = 3, supplier = "Vivo Dealer"),
        Product(brand = "Realme", modelName = "12 Pro+", variant = "12GB / 256GB", color = "Submarine Blue", barcode = "69430", dp = 33500.0, rp = 36999.0, mrp = 39999.0, stockQty = 15, minStockAlert = 3, supplier = "Realme BD"),
        Product(brand = "Infinix", modelName = "Note 40", variant = "8GB / 256GB", color = "Gold", barcode = "69440", dp = 19500.0, rp = 21999.0, mrp = 23999.0, stockQty = 20, minStockAlert = 5, supplier = "Infinix Dealer")
    )
}
