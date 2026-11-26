package com.dealer.stockhouse.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stock In / Out History
 * প্রতিবার স্টক বাড়লে/কমলে একটা রেকর্ড থাকে — কবে, কত, কেন, আগের স্টক কত ছিল
 */
@Entity(tableName = "stock_movements")
data class StockMovement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val productName: String,      // "Samsung Galaxy A55" — প্রোডাক্ট ডিলিট হলেও হিস্ট্রি বোঝা যায়
    val type: String,              // "IN" বা "OUT"
    val qty: Int,                  // কত পিস বাড়ল/কমল
    val previousQty: Int,
    val newQty: Int,
    val note: String = "",         // যেমন: "নতুন মাল এলো", "বিক্রি", "লিস্ট থেকে +/-"
    val createdAt: Long = System.currentTimeMillis()
) {
    val isIn: Boolean get() = type == "IN"
}
