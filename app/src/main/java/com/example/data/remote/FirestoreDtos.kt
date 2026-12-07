package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.CardEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.model.CardType
import com.example.model.CurrencyCode
import com.example.model.TransactionType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CardSyncDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val bankName: String = "",
    val lastFourDigits: String = "",
    val cardType: String = CardType.DEBIT.name,
    val currency: String = CurrencyCode.IDR.code,
    val initialBalance: Double = 0.0,
    val gradientPresetId: Int = 0,
    val customPhotoKey: String? = null,
    val hidden: Boolean = false,
    val deleted: Boolean = false,
    val clientUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(existingLocalPath: String?): CardEntity = CardEntity(
        id = id,
        userId = userId,
        name = name,
        bankName = bankName,
        lastFourDigits = lastFourDigits,
        cardType = CardType.fromName(cardType).name,
        currency = CurrencyCode.fromCode(currency).code,
        initialBalance = initialBalance,
        gradientPresetId = gradientPresetId,
        customImagePath = existingLocalPath,
        customPhotoKey = customPhotoKey,
        isHidden = hidden,
        isDeleted = deleted,
        clientUpdatedAt = clientUpdatedAt,
        isSynced = true
    )

    companion object {
        fun toCreateMap(entity: CardEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "name" to entity.name.take(60).ifBlank { "Aset" },
            "bankName" to entity.bankName.take(50).ifBlank { "Aset" },
            "lastFourDigits" to entity.lastFourDigits.take(4),
            "cardType" to CardType.fromName(entity.cardType).name,
            "currency" to CurrencyCode.fromCode(entity.currency).code,
            "initialBalance" to entity.initialBalance,
            "gradientPresetId" to entity.gradientPresetId.coerceIn(0, 20),
            "customPhotoKey" to entity.customPhotoKey?.take(120),
            "hidden" to entity.isHidden,
            "deleted" to entity.isDeleted,
            "clientUpdatedAt" to entity.clientUpdatedAt.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

        fun toUpdateMap(entity: CardEntity): Map<String, Any> = mapOf(
            "name" to entity.name.take(60).ifBlank { "Aset" },
            "bankName" to entity.bankName.take(50).ifBlank { "Aset" },
            "lastFourDigits" to entity.lastFourDigits.take(4),
            "cardType" to CardType.fromName(entity.cardType).name,
            "currency" to CurrencyCode.fromCode(entity.currency).code,
            "initialBalance" to entity.initialBalance,
            "gradientPresetId" to entity.gradientPresetId.coerceIn(0, 20),
            "customPhotoKey" to entity.customPhotoKey?.take(120),
            "hidden" to entity.isHidden,
            "deleted" to entity.isDeleted,
            "clientUpdatedAt" to entity.clientUpdatedAt.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class TransactionSyncDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val targetCardId: String? = null,
    val type: String = TransactionType.EXPENSE.name,
    val amount: Double = 0.0,
    val currency: String = CurrencyCode.IDR.code,
    val categoryId: String = "",
    val categoryName: String = "",
    val subCategoryId: String? = null,
    val subCategoryName: String? = null,
    val feeAmount: Double = 0.0,
    val title: String = "",
    val note: String = "",
    val timestamp: Long = 0L,
    val deleted: Boolean = false,
    val clientUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): TransactionEntity = TransactionEntity(
        id = id,
        userId = userId,
        cardId = cardId,
        targetCardId = targetCardId,
        type = TransactionType.fromName(type).name,
        amount = amount,
        currency = CurrencyCode.fromCode(currency).code,
        categoryId = categoryId,
        categoryName = categoryName,
        title = title,
        note = note,
        timestamp = timestamp,
        isDeleted = deleted,
        clientUpdatedAt = clientUpdatedAt,
        isSynced = true,
        subCategoryId = subCategoryId,
        subCategoryName = subCategoryName,
        feeAmount = feeAmount
    )

    companion object {
        fun toCreateMap(entity: TransactionEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "cardId" to entity.cardId,
            "targetCardId" to entity.targetCardId,
            "type" to TransactionType.fromName(entity.type).name,
            "amount" to entity.amount.coerceAtLeast(0.01),
            "currency" to CurrencyCode.fromCode(entity.currency).code,
            "categoryId" to entity.categoryId.ifBlank { "cat_other_exp" },
            "categoryName" to entity.categoryName.take(60).ifBlank { "Lainnya" },
            "subCategoryId" to entity.subCategoryId,
            "subCategoryName" to entity.subCategoryName?.take(60),
            "feeAmount" to entity.feeAmount.coerceAtLeast(0.0),
            "title" to entity.title.take(100).ifBlank { "Transaksi" },
            "note" to entity.note.take(300),
            "timestamp" to entity.timestamp.coerceAtLeast(0L),
            "deleted" to entity.isDeleted,
            "clientUpdatedAt" to entity.clientUpdatedAt.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

        fun toUpdateMap(entity: TransactionEntity): Map<String, Any> = mapOf(
            "cardId" to entity.cardId,
            "targetCardId" to entity.targetCardId,
            "type" to TransactionType.fromName(entity.type).name,
            "amount" to entity.amount.coerceAtLeast(0.01),
            "currency" to CurrencyCode.fromCode(entity.currency).code,
            "categoryId" to entity.categoryId.ifBlank { "cat_other_exp" },
            "categoryName" to entity.categoryName.take(60).ifBlank { "Lainnya" },
            "subCategoryId" to entity.subCategoryId,
            "subCategoryName" to entity.subCategoryName?.take(60),
            "feeAmount" to entity.feeAmount.coerceAtLeast(0.0),
            "title" to entity.title.take(100).ifBlank { "Transaksi" },
            "note" to entity.note.take(300),
            "timestamp" to entity.timestamp.coerceAtLeast(0L),
            "deleted" to entity.isDeleted,
            "clientUpdatedAt" to entity.clientUpdatedAt.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class CategorySyncDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF059669L,
    val parentId: String? = null,
    val emoji: String = "",
    val sortOrder: Int = 0,
    val deleted: Boolean = false,
    val clientUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): CategoryEntity = CategoryEntity(
        id = id,
        userId = userId,
        name = name,
        type = TransactionType.fromName(type).name,
        iconKey = iconKey,
        colorHex = colorHex,
        isDeleted = deleted,
        clientUpdatedAt = clientUpdatedAt,
        isSynced = true,
        parentId = parentId,
        emoji = emoji,
        sortOrder = sortOrder
    )

    companion object {
        fun toCreateMap(entity: CategoryEntity, uid: String): Map<String, Any> = mapOf(
            "userId" to uid,
            "name" to entity.name.take(60).ifBlank { "Kategori" },
            "type" to if (entity.type == TransactionType.INCOME.name) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
            "iconKey" to entity.iconKey.take(40).ifBlank { "category" },
            "colorHex" to entity.colorHex,
            "parentId" to entity.parentId,
            "emoji" to entity.emoji.take(12),
            "sortOrder" to entity.sortOrder.coerceIn(0, 10000),
            "deleted" to entity.isDeleted,
            "clientUpdatedAt" to entity.clientUpdatedAt.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

        fun toUpdateMap(entity: CategoryEntity): Map<String, Any> = mapOf(
            "name" to entity.name.take(60).ifBlank { "Kategori" },
            "type" to if (entity.type == TransactionType.INCOME.name) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
            "iconKey" to entity.iconKey.take(40).ifBlank { "category" },
            "colorHex" to entity.colorHex,
            "parentId" to entity.parentId,
            "emoji" to entity.emoji.take(12),
            "sortOrder" to entity.sortOrder.coerceIn(0, 10000),
            "deleted" to entity.isDeleted,
            "clientUpdatedAt" to entity.clientUpdatedAt.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
    }
}
