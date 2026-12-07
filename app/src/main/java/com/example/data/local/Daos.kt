package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards WHERE userId = :userId AND isDeleted = 0 ORDER BY clientUpdatedAt ASC")
    fun observeCards(userId: String): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE userId = :userId")
    suspend fun getAllCardsIncludingDeleted(userId: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE userId = :userId AND isDeleted = 0")
    suspend fun getActiveCards(userId: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE userId = :userId AND isSynced = 0")
    suspend fun getUnsyncedCards(userId: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :cardId LIMIT 1")
    suspend fun getCardById(cardId: String): CardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCard(card: CardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCards(cards: List<CardEntity>)

    @Query("UPDATE cards SET isHidden = :hidden, clientUpdatedAt = :updatedAt, isSynced = 0 WHERE id = :cardId")
    suspend fun setCardHidden(cardId: String, hidden: Boolean, updatedAt: Long)

    @Query("UPDATE cards SET isDeleted = 1, clientUpdatedAt = :updatedAt, isSynced = 0 WHERE id = :cardId")
    suspend fun softDeleteCard(cardId: String, updatedAt: Long)

    @Query("UPDATE cards SET isSynced = 1 WHERE id = :cardId")
    suspend fun markCardSynced(cardId: String)

    @Query("DELETE FROM cards WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE userId = :userId AND isDeleted = 0 ORDER BY timestamp DESC, clientUpdatedAt DESC")
    fun observeTransactions(userId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId")
    suspend fun getAllTransactionsIncludingDeleted(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND isDeleted = 0 ORDER BY timestamp DESC")
    suspend fun getActiveTransactions(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND isSynced = 0")
    suspend fun getUnsyncedTransactions(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :txId LIMIT 1")
    suspend fun getTransactionById(txId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET isDeleted = 1, clientUpdatedAt = :updatedAt, isSynced = 0 WHERE id = :txId")
    suspend fun softDeleteTransaction(txId: String, updatedAt: Long)

    @Query("UPDATE transactions SET isSynced = 1 WHERE id = :txId")
    suspend fun markTransactionSynced(txId: String)

    @Query("DELETE FROM transactions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @RawQuery
    suspend fun checkpointWal(query: SupportSQLiteQuery): Int
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE userId = :userId AND isDeleted = 0 ORDER BY type ASC, sortOrder ASC, name ASC")
    fun observeCategories(userId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE userId = :userId")
    suspend fun getAllCategoriesIncludingDeleted(userId: String): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE userId = :userId AND isSynced = 0")
    suspend fun getUnsyncedCategories(userId: String): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :categoryId LIMIT 1")
    suspend fun getCategoryById(categoryId: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET isDeleted = 1, clientUpdatedAt = :updatedAt, isSynced = 0 WHERE id = :categoryId OR parentId = :categoryId")
    suspend fun softDeleteCategoryAndChildren(categoryId: String, updatedAt: Long)

    @Query("UPDATE categories SET isSynced = 1 WHERE id = :categoryId")
    suspend fun markCategorySynced(categoryId: String)

    @Query("DELETE FROM categories WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}
