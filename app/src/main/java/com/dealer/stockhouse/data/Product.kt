package com.dealer.stockhouse.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Mobile Brand Dealer Stock House - Product
 * DP = Dealer Price (ডিলার কেনা দাম), RP = Retail Price, MRP = Maximum Retail Price
 * এটা ERP নয় — শুধু স্টক / প্রোডাক্ট ম্যানেজমেন্ট।
 */
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val brand: String,              // Samsung, Xiaomi, Oppo, Vivo, Realme, Infinix...
    val modelName: String,          // Galaxy A55, Redmi Note 13 Pro...
    val variant: String = "",       // 8GB / 256GB
    val color: String = "",         // Black, Blue...
    val barcode: String = "",       // Barcode / IMEI / Serial (optional, search-able)
    val dp: Double = 0.0,           // Dealer Price
    val rp: Double = 0.0,           // Retail Price
    val mrp: Double = 0.0,          // MRP
    val stockQty: Int = 0,          // বর্তমান স্টক
    val minStockAlert: Int = 2,     // এর নিচে গেলে Low Stock
    val supplier: String = "",      // কোন ডিলার / সাপ্লায়ার থেকে নেওয়া
    val relatedUrl: String = "",    // প্রোডাক্টের রিলেটেড লিংক (ঐচ্ছিক)
    val createdAt: Long = System.currentTimeMillis()
) {
    val isOutOfStock: Boolean get() = stockQty <= 0
    val isLowStock: Boolean get() = stockQty in 1..minStockAlert
    val isInStock: Boolean get() = stockQty > minStockAlert
    val stockStatus: String
        get() = when {
            isOutOfStock -> "Out of Stock"
            isLowStock -> "Low Stock"
            else -> "In Stock"
        }
    // মোট স্টক ভ্যালু
    val totalDpValue: Double get() = dp * stockQty
    val totalMrpValue: Double get() = mrp * stockQty
    val profitPerUnit: Double get() = rp - dp
}
