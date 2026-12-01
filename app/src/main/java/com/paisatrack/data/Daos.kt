package com.paisatrack.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TxnDao {
    @Query("SELECT * FROM txns WHERE hidden = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<Txn>>

    @Query("SELECT * FROM txns WHERE id = :id")
    fun observe(id: Long): Flow<Txn?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(txn: Txn): Long

    @Update
    suspend fun update(txn: Txn)

    @Query("DELETE FROM txns WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM txns WHERE ref = :ref AND type = :type AND amountPaise = :amount")
    suspend fun countByRef(ref: String, type: String, amount: Long): Int

    @Query(
        "SELECT COUNT(*) FROM txns WHERE type = :type AND amountPaise = :amount " +
            "AND timestamp BETWEEN :start AND :end AND account IS :account",
    )
    suspend fun countNear(type: String, amount: Long, start: Long, end: Long, account: String?): Int

    @Query(
        "SELECT * FROM txns WHERE type = :type AND amountPaise = :amount AND timestamp BETWEEN :start AND :end " +
            "AND source = 'SMS' AND hidden = 0 AND category != 'Transfer' " +
            "AND account IS NOT NULL AND account != :notAccount",
    )
    suspend fun findOpposite(type: String, amount: Long, start: Long, end: Long, notAccount: String): List<Txn>

    @Query("UPDATE txns SET category = :category WHERE merchantKey = :merchantKey AND type = :type")
    suspend fun setCategoryForMerchant(merchantKey: String, type: String, category: String)
}

@Dao
interface RuleDao {
    @Query("SELECT * FROM rules")
    suspend fun all(): List<MerchantRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: MerchantRule)
}
