package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cards",
    indices = [Index(value = ["userId"])]
)
data class CardEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val bankName: String,
    val lastFourDigits: String,
    val cardType: String,
    val currency: String,
    val initialBalance: Double,
    val gradientPresetId: Int,
    val customImagePath: String? = null,
    val customPhotoKey: String? = null,
    val isHidden: Boolean = false,
    val isDeleted: Boolean = false,
    val clientUpdatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["cardId"]),
        Index(value = ["timestamp"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val cardId: String,
    val targetCardId: String? = null,
    val type: String,
    val amount: Double,
    val currency: String,
    val categoryId: String,
    val categoryName: String,
    val title: String,
    val note: String = "",
    val timestamp: Long,
    val isDeleted: Boolean = false,
    val clientUpdatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val subCategoryId: String? = null,
    val subCategoryName: String? = null,
    val feeAmount: Double = 0.0
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["parentId"])
    ]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorHex: Long,
    val isDeleted: Boolean = false,
    val clientUpdatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val parentId: String? = null,
    val emoji: String = "",
    val sortOrder: Int = 0
)
