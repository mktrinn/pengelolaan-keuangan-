package com.example.data.local

import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CategoryBreakdown
import com.example.model.CurrencyCode
import com.example.model.DailyChartPoint
import com.example.model.MonthlyAnalytics
import com.example.model.MonthlyChartPoint
import com.example.model.TransactionType
import com.example.model.TransactionWithDetails
import com.example.util.CurrencyFormatter
import com.example.util.DefaultCategories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import java.util.UUID

class FinanceRepository(
    private val db: SakuKuDatabase
) {
    private val cardDao = db.cardDao()
    private val txDao = db.transactionDao()
    private val categoryDao = db.categoryDao()

    suspend fun ensureDefaults(userId: String) {
        val existingCats = categoryDao.getAllCategoriesIncludingDeleted(userId)
        if (existingCats.isEmpty()) {
            categoryDao.upsertCategories(DefaultCategories.defaultsForUser(userId))
        } else {
            // Seed default sub-categories and emojis for users migrating from v1
            val hasAnySubCategory = existingCats.any { it.parentId != null }
            if (!hasAnySubCategory) {
                val defaultMap = DefaultCategories.defaultsForUser(userId).associateBy { it.id }
                val updatedTop = existingCats.mapNotNull { cat ->
                    val def = defaultMap[cat.id]
                    if (def != null && cat.emoji.isBlank()) {
                        cat.copy(emoji = def.emoji, sortOrder = def.sortOrder)
                    } else null
                }
                if (updatedTop.isNotEmpty()) {
                    categoryDao.upsertCategories(updatedTop)
                }
                val existingIds = existingCats.map { it.id }.toSet()
                val subsToSeed = DefaultCategories.subCategoryDefaultsOnly(userId)
                    .filter { it.parentId in existingIds && it.id !in existingIds }
                if (subsToSeed.isNotEmpty()) {
                    categoryDao.upsertCategories(subsToSeed)
                }
            }
        }
        if (cardDao.getAllCardsIncludingDeleted(userId).isEmpty()) {
            val now = System.currentTimeMillis()
            cardDao.upsertCard(
                CardEntity(
                    id = "card_cash_$userId",
                    userId = userId,
                    name = "Dompet Utama",
                    bankName = "Tunai",
                    lastFourDigits = "0001",
                    cardType = CardType.CASH.name,
                    currency = CurrencyCode.IDR.code,
                    initialBalance = 0.0,
                    gradientPresetId = 0,
                    customImagePath = null,
                    customPhotoKey = null,
                    isDeleted = false,
                    clientUpdatedAt = now,
                    isSynced = false
                )
            )
        }
    }

    fun observeCardsWithBalances(userId: String): Flow<List<CardWithBalance>> =
        combine(
            cardDao.observeCards(userId),
            txDao.observeTransactions(userId)
        ) { cards, transactions ->
            cards.map { card ->
                var income = 0.0
                var expense = 0.0
                var transferIn = 0.0
                var transferOut = 0.0
                var count = 0

                transactions.forEach { tx ->
                    val type = TransactionType.fromName(tx.type)
                    when {
                        type == TransactionType.INCOME && tx.cardId == card.id -> {
                            income += tx.amount
                            count++
                        }
                        type == TransactionType.EXPENSE && tx.cardId == card.id -> {
                            expense += tx.amount
                            count++
                        }
                        type == TransactionType.TRANSFER && tx.cardId == card.id -> {
                            transferOut += (tx.amount + tx.feeAmount)
                            count++
                        }
                        type == TransactionType.TRANSFER && tx.targetCardId == card.id -> {
                            transferIn += tx.amount
                            count++
                        }
                    }
                }

                val currentBalance = card.initialBalance + income + transferIn - expense - transferOut
                CardWithBalance(
                    card = card,
                    currentBalance = currentBalance,
                    totalIncome = income,
                    totalExpense = expense,
                    transactionCount = count
                )
            }
        }

    fun observeTransactionsWithDetails(userId: String): Flow<List<TransactionWithDetails>> =
        combine(
            txDao.observeTransactions(userId),
            cardDao.observeCards(userId),
            categoryDao.observeCategories(userId)
        ) { transactions, cards, categories ->
            val cardMap = cards.associateBy { it.id }
            val catMap = categories.associateBy { it.id }
            transactions.map { tx ->
                val cat = catMap[tx.categoryId]
                val subCat = tx.subCategoryId?.let { catMap[it] }
                TransactionWithDetails(
                    transaction = tx,
                    cardName = cardMap[tx.cardId]?.name ?: "Kartu Terhapus",
                    targetCardName = tx.targetCardId?.let { cardMap[it]?.name ?: "Kartu Tujuan" },
                    categoryIconKey = cat?.iconKey ?: if (tx.type == TransactionType.TRANSFER.name) "wallet" else "category",
                    categoryColorHex = cat?.colorHex ?: 0xFF059669L,
                    categoryEmoji = subCat?.emoji?.ifBlank { cat?.emoji.orEmpty() } ?: cat?.emoji.orEmpty()
                )
            }
        }

    fun observeCategories(userId: String): Flow<List<CategoryEntity>> =
        categoryDao.observeCategories(userId)

    suspend fun saveCard(
        existingId: String?,
        userId: String,
        name: String,
        bankName: String,
        lastFourDigits: String,
        cardType: CardType,
        currency: CurrencyCode,
        initialBalance: Double,
        gradientPresetId: Int,
        customImagePath: String?,
        customPhotoKey: String?,
        isHidden: Boolean = false
    ): CardEntity {
        val now = System.currentTimeMillis()
        val card = CardEntity(
            id = existingId ?: "card_${UUID.randomUUID()}",
            userId = userId,
            name = name.trim().take(60),
            bankName = bankName.trim().take(50),
            lastFourDigits = lastFourDigits.filter { it.isDigit() }.takeLast(4),
            cardType = cardType.name,
            currency = currency.code,
            initialBalance = initialBalance,
            gradientPresetId = gradientPresetId,
            customImagePath = customImagePath,
            customPhotoKey = customPhotoKey,
            isHidden = isHidden,
            isDeleted = false,
            clientUpdatedAt = now,
            isSynced = false
        )
        cardDao.upsertCard(card)
        return card
    }

    suspend fun setCardHidden(cardId: String, hidden: Boolean) {
        cardDao.setCardHidden(cardId, hidden, System.currentTimeMillis())
    }

    suspend fun migrateGuestDataIfNeeded(guestUserId: String, targetUserId: String) {
        if (guestUserId == targetUserId) return
        val guestTxs = txDao.getActiveTransactions(guestUserId)
        val guestCards = cardDao.getActiveCards(guestUserId)
        val hasMeaningfulCards = guestCards.size > 1 || guestCards.any {
            it.id != "card_cash_$guestUserId" || it.initialBalance != 0.0 || it.customImagePath != null
        }
        if (guestTxs.isEmpty() && !hasMeaningfulCards) return

        val now = System.currentTimeMillis()
        val cardIdMap = mutableMapOf<String, String>()
        val migratedCards = guestCards.map { c ->
            val newId = if (c.id == "card_cash_$guestUserId") "card_cash_$targetUserId" else c.id
            cardIdMap[c.id] = newId
            c.copy(
                id = newId,
                userId = targetUserId,
                isSynced = false,
                clientUpdatedAt = now
            )
        }
        if (migratedCards.isNotEmpty()) {
            cardDao.upsertCards(migratedCards)
        }

        val migratedTxs = guestTxs.map { tx ->
            tx.copy(
                userId = targetUserId,
                cardId = cardIdMap[tx.cardId] ?: tx.cardId,
                targetCardId = tx.targetCardId?.let { cardIdMap[it] ?: it },
                isSynced = false,
                clientUpdatedAt = now
            )
        }
        if (migratedTxs.isNotEmpty()) {
            txDao.upsertTransactions(migratedTxs)
        }

        val guestCats = categoryDao.getAllCategoriesIncludingDeleted(guestUserId)
            .filter { !it.isDeleted && it.id.startsWith("cat_") && !it.id.contains("_sub_") }
        val customGuestCats = categoryDao.getAllCategoriesIncludingDeleted(guestUserId)
            .filter { !it.isDeleted && !it.id.startsWith("cat_") }
        if (customGuestCats.isNotEmpty()) {
            categoryDao.upsertCategories(
                customGuestCats.map { it.copy(userId = targetUserId, isSynced = false, clientUpdatedAt = now) }
            )
        }

        // Clean up migrated guest copies to avoid double migration later
        txDao.deleteAllForUser(guestUserId)
        cardDao.deleteAllForUser(guestUserId)
        categoryDao.deleteAllForUser(guestUserId)
        if (guestCats.isEmpty()) Unit
    }

    suspend fun deleteCard(cardId: String) {
        cardDao.softDeleteCard(cardId, System.currentTimeMillis())
    }

    suspend fun saveTransaction(
        existingId: String?,
        userId: String,
        cardId: String,
        targetCardId: String?,
        type: TransactionType,
        amount: Double,
        currency: CurrencyCode,
        categoryId: String,
        categoryName: String,
        subCategoryId: String?,
        subCategoryName: String?,
        feeAmount: Double,
        title: String,
        note: String,
        timestamp: Long
    ): TransactionEntity {
        val now = System.currentTimeMillis()
        val entity = TransactionEntity(
            id = existingId ?: "tx_${UUID.randomUUID()}",
            userId = userId,
            cardId = cardId,
            targetCardId = if (type == TransactionType.TRANSFER) targetCardId else null,
            type = type.name,
            amount = amount,
            currency = currency.code,
            categoryId = categoryId,
            categoryName = categoryName.trim().take(60),
            title = title.trim().take(100),
            note = note.trim().take(300),
            timestamp = timestamp,
            isDeleted = false,
            clientUpdatedAt = now,
            isSynced = false,
            subCategoryId = if (type == TransactionType.TRANSFER) null else subCategoryId,
            subCategoryName = if (type == TransactionType.TRANSFER) null else subCategoryName?.trim()?.take(60),
            feeAmount = if (type == TransactionType.TRANSFER) feeAmount.coerceAtLeast(0.0) else 0.0
        )
        txDao.upsertTransaction(entity)
        return entity
    }

    suspend fun deleteTransaction(txId: String) {
        txDao.softDeleteTransaction(txId, System.currentTimeMillis())
    }

    suspend fun saveCategory(
        existingId: String?,
        userId: String,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long,
        parentId: String?,
        emoji: String,
        sortOrder: Int = 50
    ): CategoryEntity {
        val now = System.currentTimeMillis()
        val category = CategoryEntity(
            id = existingId ?: "cat_${UUID.randomUUID()}",
            userId = userId,
            name = name.trim().take(60),
            type = if (type == TransactionType.INCOME) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
            iconKey = iconKey,
            colorHex = colorHex,
            isDeleted = false,
            clientUpdatedAt = now,
            isSynced = false,
            parentId = parentId,
            emoji = emoji.take(8),
            sortOrder = sortOrder
        )
        categoryDao.upsertCategory(category)
        return category
    }

    suspend fun deleteCategory(categoryId: String) {
        categoryDao.softDeleteCategoryAndChildren(categoryId, System.currentTimeMillis())
    }

    fun computeMonthlyAnalytics(
        transactions: List<TransactionWithDetails>,
        year: Int,
        month: Int, // 1..12
        currencyCode: CurrencyCode
    ): MonthlyAnalytics {
        val cal = Calendar.getInstance()
        val matchingCurrencyTx = transactions.filter {
            it.transaction.currency == currencyCode.code
        }

        val currentMonthTx = matchingCurrencyTx.filter { item ->
            cal.timeInMillis = item.transaction.timestamp
            cal.get(Calendar.YEAR) == year && (cal.get(Calendar.MONTH) + 1) == month
        }

        var totalIncome = 0.0
        var totalExpense = 0.0
        val categorySums = mutableMapOf<String, MutableList<TransactionWithDetails>>()

        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dailyIncome = DoubleArray(daysInMonth + 1)
        val dailyExpense = DoubleArray(daysInMonth + 1)

        currentMonthTx.forEach { detail ->
            val tx = detail.transaction
            cal.timeInMillis = tx.timestamp
            val day = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, daysInMonth)
            when (TransactionType.fromName(tx.type)) {
                TransactionType.INCOME -> {
                    totalIncome += tx.amount
                    dailyIncome[day] += tx.amount
                }
                TransactionType.EXPENSE -> {
                    totalExpense += tx.amount
                    dailyExpense[day] += tx.amount
                    categorySums.getOrPut(tx.categoryId) { mutableListOf() }.add(detail)
                }
                TransactionType.TRANSFER -> Unit
            }
        }

        val dailyTrend = (1..daysInMonth).map { d ->
            DailyChartPoint(dayOfMonth = d, income = dailyIncome[d], expense = dailyExpense[d])
        }

        val sixMonthTrend = (5 downTo 0).map { offset ->
            val mCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val tYear = mCal.get(Calendar.YEAR)
            val tMonth = mCal.get(Calendar.MONTH) + 1
            var mIncome = 0.0
            var mExpense = 0.0
            matchingCurrencyTx.forEach { detail ->
                cal.timeInMillis = detail.transaction.timestamp
                if (cal.get(Calendar.YEAR) == tYear && (cal.get(Calendar.MONTH) + 1) == tMonth) {
                    when (TransactionType.fromName(detail.transaction.type)) {
                        TransactionType.INCOME -> mIncome += detail.transaction.amount
                        TransactionType.EXPENSE -> mExpense += detail.transaction.amount
                        TransactionType.TRANSFER -> Unit
                    }
                }
            }
            MonthlyChartPoint(
                year = tYear,
                month = tMonth,
                label = CurrencyFormatter.formatShortMonth(tYear, tMonth),
                income = mIncome,
                expense = mExpense
            )
        }

        val categoryBreakdowns = categorySums.entries.map { (catId, list) ->
            val sum = list.sumOf { it.transaction.amount }
            val first = list.first()
            CategoryBreakdown(
                categoryId = catId,
                categoryName = first.transaction.categoryName,
                iconKey = first.categoryIconKey,
                colorHex = first.categoryColorHex,
                amount = sum,
                percentage = if (totalExpense > 0.0) (sum / totalExpense).toFloat() else 0f,
                transactionCount = list.size
            )
        }.sortedByDescending { it.amount }

        val nowCal = Calendar.getInstance()
        val elapsedDays = if (nowCal.get(Calendar.YEAR) == year && (nowCal.get(Calendar.MONTH) + 1) == month) {
            nowCal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        } else {
            daysInMonth
        }

        return MonthlyAnalytics(
            year = year,
            month = month,
            currencyCode = currencyCode,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netCashFlow = totalIncome - totalExpense,
            dailyAverageExpense = totalExpense / elapsedDays,
            sixMonthTrend = sixMonthTrend,
            dailyTrend = dailyTrend,
            categoryBreakdowns = categoryBreakdowns
        )
    }
}
