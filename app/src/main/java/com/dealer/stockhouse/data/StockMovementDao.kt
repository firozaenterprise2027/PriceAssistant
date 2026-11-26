package com.dealer.stockhouse.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    fun getAllMovements(): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY createdAt DESC")
    fun getMovementsForProduct(productId: Int): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements WHERE type = :type ORDER BY createdAt DESC")
    fun getMovementsByType(type: String): Flow<List<StockMovement>>

    @Insert
    suspend fun insert(movement: StockMovement): Long

    @Query("DELETE FROM stock_movements")
    suspend fun clearAll()
}
