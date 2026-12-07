package com.example.data.export

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.data.local.CardEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.SakuKuDatabase
import com.example.data.local.TransactionEntity
import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CurrencyCode
import com.example.model.RestorePreview
import com.example.model.TransactionType
import com.example.model.TransactionWithDetails
import com.example.util.CurrencyFormatter
import com.example.util.DefaultCategories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID

class BackupExportManager(
    private val context: Context,
    private val db: SakuKuDatabase
) {

    suspend fun exportPdf(
        uri: Uri,
        transactions: List<TransactionWithDetails>,
        cards: List<CardWithBalance>,
        periodLabel: String,
        primaryCurrency: CurrencyCode
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 36f

            val titlePaint = Paint().apply {
                color = Color.rgb(5, 150, 105)
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.rgb(75, 99, 88)
                textSize = 10f
                isAntiAlias = true
            }
            val headerPaint = Paint().apply {
                color = Color.rgb(15, 31, 24)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9.5f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.rgb(209, 250, 229)
                strokeWidth = 1.2f
            }
            val cardBgPaint = Paint().apply {
                color = Color.rgb(245, 250, 247)
            }

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = 48f

            fun newPageIfNeeded(requiredHeight: Float) {
                if (y + requiredHeight > pageHeight - 40f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 44f
                }
            }

            // Header
            canvas.drawText("Laporan Keuangan SakuKu", margin, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Periode: $periodLabel  •  Dicetak: ${CurrencyFormatter.formatDateTime(System.currentTimeMillis())}",
                margin,
                y,
                subPaint
            )
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            // Summary Box
            val currencyFiltered = transactions.filter { it.transaction.currency == primaryCurrency.code }
            val totalIncome = currencyFiltered
                .filter { it.transaction.type == TransactionType.INCOME.name }
                .sumOf { it.transaction.amount }
            val totalExpense = currencyFiltered
                .filter { it.transaction.type == TransactionType.EXPENSE.name }
                .sumOf { it.transaction.amount }
            val net = totalIncome - totalExpense

            canvas.drawRect(margin, y, pageWidth - margin, y + 54f, cardBgPaint)
            canvas.drawText("Ringkasan (${primaryCurrency.code})", margin + 12f, y + 18f, headerPaint)
            canvas.drawText(
                "Pemasukan: ${CurrencyFormatter.format(totalIncome, primaryCurrency)}   |   " +
                    "Pengeluaran: ${CurrencyFormatter.format(totalExpense, primaryCurrency)}   |   " +
                    "Selisih: ${CurrencyFormatter.format(net, primaryCurrency, showSign = true)}",
                margin + 12f,
                y + 38f,
                bodyPaint
            )
            y += 72f

            // Cards Section
            canvas.drawText("Saldo Kartu & Dompet", margin, y, headerPaint)
            y += 14f
            cards.forEach { cw ->
                newPageIfNeeded(18f)
                val cur = CurrencyCode.fromCode(cw.card.currency)
                val suffix = if (cw.card.lastFourDigits.isNotBlank()) " (•••• ${cw.card.lastFourDigits})" else ""
                canvas.drawText("${cw.card.name}$suffix — ${cw.card.bankName}", margin + 4f, y, bodyPaint)
                val balText = CurrencyFormatter.format(cw.currentBalance, cur)
                val balWidth = bodyPaint.measureText(balText)
                canvas.drawText(balText, pageWidth - margin - balWidth, y, bodyPaint)
                y += 16f
            }
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            // Transactions Table Header
            canvas.drawText("Daftar Transaksi (${transactions.size})", margin, y, headerPaint)
            y += 16f
            canvas.drawText("Tanggal", margin, y, headerPaint)
            canvas.drawText("Keterangan", margin + 84f, y, headerPaint)
            canvas.drawText("Kartu", margin + 270f, y, headerPaint)
            canvas.drawText("Nominal", pageWidth - margin - 60f, y, headerPaint)
            y += 8f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f

            transactions.forEach { item ->
                newPageIfNeeded(20f)
                val tx = item.transaction
                val cur = CurrencyCode.fromCode(tx.currency)
                val dateStr = CurrencyFormatter.formatDate(tx.timestamp)
                val catLabel = if (!tx.subCategoryName.isNullOrBlank()) {
                    "${tx.categoryName}/${tx.subCategoryName}"
                } else tx.categoryName
                val desc = "${tx.title.take(24)} (${catLabel.take(16)})"
                val cardStr = item.cardName.take(16)
                val sign = when (TransactionType.fromName(tx.type)) {
                    TransactionType.INCOME -> "+"
                    TransactionType.EXPENSE -> "-"
                    TransactionType.TRANSFER -> "⇄"
                }
                val amountStr = "$sign ${CurrencyFormatter.format(tx.amount, cur)}"

                canvas.drawText(dateStr, margin, y, bodyPaint)
                canvas.drawText(desc, margin + 84f, y, bodyPaint)
                canvas.drawText(cardStr, margin + 270f, y, bodyPaint)
                val amtW = bodyPaint.measureText(amountStr)
                canvas.drawText(amountStr, pageWidth - margin - amtW, y, bodyPaint)
                y += 16f
            }

            pdf.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
            } ?: error("Tidak dapat membuka lokasi tujuan file PDF.")
            pdf.close()
        }
    }

    suspend fun exportCsv(
        uri: Uri,
        transactions: List<TransactionWithDetails>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for Excel
            sb.appendLine("Tanggal,Jenis,Judul,Kategori,Sub-Kategori,Kartu,Kartu Tujuan,Nominal,Biaya,Mata Uang,Catatan")
            transactions.forEach { item ->
                val tx = item.transaction
                val row = listOf(
                    CurrencyFormatter.formatDateTime(tx.timestamp),
                    TransactionType.fromName(tx.type).labelId,
                    tx.title,
                    tx.categoryName,
                    tx.subCategoryName.orEmpty(),
                    item.cardName,
                    item.targetCardName.orEmpty(),
                    tx.amount.toString(),
                    tx.feeAmount.toString(),
                    tx.currency,
                    tx.note
                ).joinToString(",") { escapeCsv(it) }
                sb.appendLine(row)
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Tidak dapat membuka lokasi tujuan file CSV.")
        }
    }

    suspend fun exportSqlite(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            db.transactionDao().checkpointWal(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)"))
            val dbFile = context.getDatabasePath(SakuKuDatabase.DATABASE_NAME)
            require(dbFile.exists()) { "Database SQLite lokal belum tersedia." }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(dbFile).use { input ->
                    input.copyTo(out)
                }
            } ?: error("Tidak dapat membuka lokasi tujuan file SQLite.")
            Unit
        }
    }

    suspend fun exportMmbak(uri: Uri, userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = File(context.cacheDir, "sakuku_export_${System.currentTimeMillis()}.mmbak")
            if (tempFile.exists()) tempFile.delete()

            val cards = db.cardDao().getActiveCards(userId)
            val categories = db.categoryDao().getAllCategoriesIncludingDeleted(userId).filter { !it.isDeleted }
            val transactions = db.transactionDao().getActiveTransactions(userId)

            val sqlite = SQLiteDatabase.openOrCreateDatabase(tempFile, null)
            try {
                sqlite.beginTransaction()
                // SakuKu native tables for lossless restore
                sqlite.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cards (
                        id TEXT PRIMARY KEY, userId TEXT, name TEXT, bankName TEXT,
                        lastFourDigits TEXT, cardType TEXT, currency TEXT,
                        initialBalance REAL, gradientPresetId INTEGER,
                        customPhotoKey TEXT, isHidden INTEGER DEFAULT 0, clientUpdatedAt INTEGER
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id TEXT PRIMARY KEY, userId TEXT, name TEXT, type TEXT,
                        iconKey TEXT, colorHex INTEGER, parentId TEXT,
                        emoji TEXT, sortOrder INTEGER, clientUpdatedAt INTEGER
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transactions (
                        id TEXT PRIMARY KEY, userId TEXT, cardId TEXT, targetCardId TEXT,
                        type TEXT, amount REAL, currency TEXT, categoryId TEXT,
                        categoryName TEXT, subCategoryId TEXT, subCategoryName TEXT,
                        feeAmount REAL, title TEXT, note TEXT, timestamp INTEGER,
                        clientUpdatedAt INTEGER
                    )
                    """.trimIndent()
                )

                // Money Manager (.mmbak) compatibility tables
                sqlite.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tb_account (
                        _id INTEGER PRIMARY KEY AUTOINCREMENT,
                        uid TEXT, name TEXT, bank_name TEXT, balance REAL, currency TEXT
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tb_category (
                        _id INTEGER PRIMARY KEY AUTOINCREMENT,
                        uid TEXT, name TEXT, do_type INTEGER
                    )
                    """.trimIndent()
                )
                sqlite.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tb_transaction (
                        _id INTEGER PRIMARY KEY AUTOINCREMENT,
                        uid TEXT, account_uid TEXT, to_account_uid TEXT,
                        category_name TEXT, do_type INTEGER, money REAL,
                        currency TEXT, content TEXT, memo TEXT, wdate INTEGER
                    )
                    """.trimIndent()
                )

                cards.forEach { c ->
                    sqlite.insert("cards", null, ContentValues().apply {
                        put("id", c.id)
                        put("userId", c.userId)
                        put("name", c.name)
                        put("bankName", c.bankName)
                        put("lastFourDigits", c.lastFourDigits)
                        put("cardType", c.cardType)
                        put("currency", c.currency)
                        put("initialBalance", c.initialBalance)
                        put("gradientPresetId", c.gradientPresetId)
                        put("customPhotoKey", c.customPhotoKey)
                        put("isHidden", if (c.isHidden) 1 else 0)
                        put("clientUpdatedAt", c.clientUpdatedAt)
                    })
                    sqlite.insert("tb_account", null, ContentValues().apply {
                        put("uid", c.id)
                        put("name", c.name)
                        put("bank_name", c.bankName)
                        put("balance", c.initialBalance)
                        put("currency", c.currency)
                    })
                }

                categories.forEach { cat ->
                    sqlite.insert("categories", null, ContentValues().apply {
                        put("id", cat.id)
                        put("userId", cat.userId)
                        put("name", cat.name)
                        put("type", cat.type)
                        put("iconKey", cat.iconKey)
                        put("colorHex", cat.colorHex)
                        put("parentId", cat.parentId)
                        put("emoji", cat.emoji)
                        put("sortOrder", cat.sortOrder)
                        put("clientUpdatedAt", cat.clientUpdatedAt)
                    })
                    sqlite.insert("tb_category", null, ContentValues().apply {
                        put("uid", cat.id)
                        put("name", cat.name)
                        put("do_type", if (cat.type == TransactionType.INCOME.name) 0 else 1)
                    })
                }

                transactions.forEach { tx ->
                    sqlite.insert("transactions", null, ContentValues().apply {
                        put("id", tx.id)
                        put("userId", tx.userId)
                        put("cardId", tx.cardId)
                        put("targetCardId", tx.targetCardId)
                        put("type", tx.type)
                        put("amount", tx.amount)
                        put("currency", tx.currency)
                        put("categoryId", tx.categoryId)
                        put("categoryName", tx.categoryName)
                        put("subCategoryId", tx.subCategoryId)
                        put("subCategoryName", tx.subCategoryName)
                        put("feeAmount", tx.feeAmount)
                        put("title", tx.title)
                        put("note", tx.note)
                        put("timestamp", tx.timestamp)
                        put("clientUpdatedAt", tx.clientUpdatedAt)
                    })
                    val doType = when (TransactionType.fromName(tx.type)) {
                        TransactionType.INCOME -> 0
                        TransactionType.EXPENSE -> 1
                        TransactionType.TRANSFER -> 2
                    }
                    sqlite.insert("tb_transaction", null, ContentValues().apply {
                        put("uid", tx.id)
                        put("account_uid", tx.cardId)
                        put("to_account_uid", tx.targetCardId)
                        put("category_name", tx.categoryName)
                        put("do_type", doType)
                        put("money", tx.amount)
                        put("currency", tx.currency)
                        put("content", tx.title)
                        put("memo", tx.note)
                        put("wdate", tx.timestamp)
                    })
                }

                sqlite.setTransactionSuccessful()
            } finally {
                if (sqlite.inTransaction()) sqlite.endTransaction()
                sqlite.close()
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out)
                }
            } ?: error("Tidak dapat membuka lokasi tujuan file .mmbak.")
            tempFile.delete()
            Unit
        }
    }

    suspend fun inspectBackup(uri: Uri, userId: String): Result<RestorePreview> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = readBackupFile(uri, userId)
            RestorePreview(
                sourceFormat = parsed.sourceFormat,
                cardCount = parsed.cards.size,
                transactionCount = parsed.transactions.size,
                categoryCount = parsed.categories.size
            )
        }
    }

    suspend fun restoreBackup(
        uri: Uri,
        userId: String,
        replaceExisting: Boolean
    ): Result<RestorePreview> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = readBackupFile(uri, userId)
            val now = System.currentTimeMillis()
            if (replaceExisting) {
                db.transactionDao().getActiveTransactions(userId).forEach {
                    db.transactionDao().softDeleteTransaction(it.id, now)
                }
                db.cardDao().getActiveCards(userId).forEach {
                    db.cardDao().softDeleteCard(it.id, now)
                }
            }
            if (parsed.categories.isNotEmpty()) {
                db.categoryDao().upsertCategories(parsed.categories)
            } else if (db.categoryDao().getAllCategoriesIncludingDeleted(userId).isEmpty()) {
                db.categoryDao().upsertCategories(DefaultCategories.defaultsForUser(userId))
            }
            if (parsed.cards.isNotEmpty()) {
                db.cardDao().upsertCards(parsed.cards)
            }
            if (parsed.transactions.isNotEmpty()) {
                db.transactionDao().upsertTransactions(parsed.transactions)
            }
            RestorePreview(
                sourceFormat = parsed.sourceFormat,
                cardCount = parsed.cards.size,
                transactionCount = parsed.transactions.size,
                categoryCount = parsed.categories.size
            )
        }
    }

    private data class ParsedBackup(
        val sourceFormat: String,
        val cards: List<CardEntity>,
        val transactions: List<TransactionEntity>,
        val categories: List<CategoryEntity>
    )

    private fun readBackupFile(uri: Uri, targetUserId: String): ParsedBackup {
        val tempFile = File(context.cacheDir, "sakuku_restore_${System.currentTimeMillis()}.sqlite")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { out -> input.copyTo(out) }
            } ?: error("Gagal membaca file cadangan.")

            val header = ByteArray(16)
            FileInputStream(tempFile).use { it.read(header) }
            val headerStr = String(header, Charsets.US_ASCII)
            require(headerStr.startsWith("SQLite format 3")) {
                "File yang dipilih bukan format SQLite atau .mmbak yang valid."
            }

            val sqlite = SQLiteDatabase.openDatabase(tempFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            return sqlite.use { sdb ->
                val tables = mutableSetOf<String>()
                sdb.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) tables.add(c.getString(0))
                }

                val now = System.currentTimeMillis()
                if (tables.contains("cards") && tables.contains("transactions")) {
                    val cards = mutableListOf<CardEntity>()
                    val hasDeletedCol = hasColumn(sdb, "cards", "isDeleted")
                    sdb.rawQuery("SELECT * FROM cards", null).use { c ->
                        while (c.moveToNext()) {
                            val deleted = if (hasDeletedCol) c.getIntOrDefault("isDeleted", 0) == 1 else false
                            if (!deleted) {
                                cards.add(
                                    CardEntity(
                                        id = c.getStringOrDefault("id", "card_${UUID.randomUUID()}"),
                                        userId = targetUserId,
                                        name = c.getStringOrDefault("name", "Kartu"),
                                        bankName = c.getStringOrDefault("bankName", "Bank"),
                                        lastFourDigits = c.getStringOrDefault("lastFourDigits", ""),
                                        cardType = c.getStringOrDefault("cardType", CardType.DEBIT.name),
                                        currency = c.getStringOrDefault("currency", CurrencyCode.IDR.code),
                                        initialBalance = c.getDoubleOrDefault("initialBalance", 0.0),
                                        gradientPresetId = c.getIntOrDefault("gradientPresetId", 0),
                                        customImagePath = null,
                                        customPhotoKey = c.getStringOrNull("customPhotoKey"),
                                        isHidden = c.getIntOrDefault("isHidden", 0) == 1,
                                        isDeleted = false,
                                        clientUpdatedAt = now,
                                        isSynced = false
                                    )
                                )
                            }
                        }
                    }

                    val categories = mutableListOf<CategoryEntity>()
                    if (tables.contains("categories")) {
                        val hasCatDel = hasColumn(sdb, "categories", "isDeleted")
                        sdb.rawQuery("SELECT * FROM categories", null).use { c ->
                            while (c.moveToNext()) {
                                val deleted = if (hasCatDel) c.getIntOrDefault("isDeleted", 0) == 1 else false
                                if (!deleted) {
                                    categories.add(
                                        CategoryEntity(
                                            id = c.getStringOrDefault("id", "cat_${UUID.randomUUID()}"),
                                            userId = targetUserId,
                                            name = c.getStringOrDefault("name", "Kategori"),
                                            type = c.getStringOrDefault("type", TransactionType.EXPENSE.name),
                                            iconKey = c.getStringOrDefault("iconKey", "category"),
                                            colorHex = c.getLongOrDefault("colorHex", 0xFF059669L),
                                            isDeleted = false,
                                            clientUpdatedAt = now,
                                            isSynced = false,
                                            parentId = c.getStringOrNull("parentId"),
                                            emoji = c.getStringOrDefault("emoji", ""),
                                            sortOrder = c.getIntOrDefault("sortOrder", 0)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    val transactions = mutableListOf<TransactionEntity>()
                    val hasTxDel = hasColumn(sdb, "transactions", "isDeleted")
                    sdb.rawQuery("SELECT * FROM transactions", null).use { c ->
                        while (c.moveToNext()) {
                            val deleted = if (hasTxDel) c.getIntOrDefault("isDeleted", 0) == 1 else false
                            if (!deleted) {
                                transactions.add(
                                    TransactionEntity(
                                        id = c.getStringOrDefault("id", "tx_${UUID.randomUUID()}"),
                                        userId = targetUserId,
                                        cardId = c.getStringOrDefault("cardId", cards.firstOrNull()?.id ?: "card_cash_$targetUserId"),
                                        targetCardId = c.getStringOrNull("targetCardId"),
                                        type = c.getStringOrDefault("type", TransactionType.EXPENSE.name),
                                        amount = c.getDoubleOrDefault("amount", 0.0).coerceAtLeast(1.0),
                                        currency = c.getStringOrDefault("currency", CurrencyCode.IDR.code),
                                        categoryId = c.getStringOrDefault("categoryId", "cat_other_exp"),
                                        categoryName = c.getStringOrDefault("categoryName", "Lainnya"),
                                        title = c.getStringOrDefault("title", "Transaksi"),
                                        note = c.getStringOrDefault("note", ""),
                                        timestamp = c.getLongOrDefault("timestamp", now),
                                        isDeleted = false,
                                        clientUpdatedAt = now,
                                        isSynced = false,
                                        subCategoryId = c.getStringOrNull("subCategoryId"),
                                        subCategoryName = c.getStringOrNull("subCategoryName"),
                                        feeAmount = c.getDoubleOrDefault("feeAmount", 0.0)
                                    )
                                )
                            }
                        }
                    }

                    ParsedBackup(
                        sourceFormat = "SakuKu SQLite / .mmbak",
                        cards = cards,
                        transactions = transactions,
                        categories = categories
                    )
                } else if (tables.contains("tb_transaction")) {
                    // External Money Manager (.mmbak) SQLite parsing
                    val cards = mutableListOf<CardEntity>()
                    if (tables.contains("tb_account")) {
                        sdb.rawQuery("SELECT * FROM tb_account", null).use { c ->
                            while (c.moveToNext()) {
                                val uid = c.getStringOrNull("uid") ?: "card_mm_${c.getLongOrDefault("_id", 0L)}"
                                cards.add(
                                    CardEntity(
                                        id = uid,
                                        userId = targetUserId,
                                        name = c.getStringOrDefault("name", "Akun Impor"),
                                        bankName = c.getStringOrDefault("bank_name", "Money Manager"),
                                        lastFourDigits = "",
                                        cardType = CardType.DEBIT.name,
                                        currency = CurrencyCode.fromCode(c.getStringOrNull("currency")).code,
                                        initialBalance = c.getDoubleOrDefault("balance", 0.0),
                                        gradientPresetId = cards.size % 6,
                                        isDeleted = false,
                                        clientUpdatedAt = now,
                                        isSynced = false
                                    )
                                )
                            }
                        }
                    }
                    val fallbackCardId = cards.firstOrNull()?.id ?: "card_cash_$targetUserId"
                    val transactions = mutableListOf<TransactionEntity>()
                    sdb.rawQuery("SELECT * FROM tb_transaction", null).use { c ->
                        while (c.moveToNext()) {
                            val doType = c.getIntOrDefault("do_type", 1)
                            val type = when (doType) {
                                0 -> TransactionType.INCOME
                                2 -> TransactionType.TRANSFER
                                else -> TransactionType.EXPENSE
                            }
                            val txId = c.getStringOrNull("uid") ?: "tx_mm_${c.getLongOrDefault("_id", 0L)}_${UUID.randomUUID().toString().take(6)}"
                            transactions.add(
                                TransactionEntity(
                                    id = txId,
                                    userId = targetUserId,
                                    cardId = c.getStringOrNull("account_uid") ?: fallbackCardId,
                                    targetCardId = c.getStringOrNull("to_account_uid"),
                                    type = type.name,
                                    amount = c.getDoubleOrDefault("money", 0.0).coerceAtLeast(1.0),
                                    currency = CurrencyCode.fromCode(c.getStringOrNull("currency")).code,
                                    categoryId = if (type == TransactionType.INCOME) "cat_other_inc" else "cat_other_exp",
                                    categoryName = c.getStringOrDefault("category_name", "Impor .mmbak"),
                                    title = c.getStringOrDefault("content", "Transaksi Impor"),
                                    note = c.getStringOrDefault("memo", ""),
                                    timestamp = c.getLongOrDefault("wdate", now),
                                    isDeleted = false,
                                    clientUpdatedAt = now,
                                    isSynced = false
                                )
                            )
                        }
                    }
                    ParsedBackup(
                        sourceFormat = "Money Manager (.mmbak)",
                        cards = cards,
                        transactions = transactions,
                        categories = emptyList()
                    )
                } else {
                    error("Struktur tabel di file tidak dikenali sebagai cadangan SakuKu atau Money Manager.")
                }
            }
        } finally {
            tempFile.delete()
        }
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, col: String): Boolean {
        db.rawQuery("PRAGMA table_info('$table')", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == col) return true
            }
        }
        return false
    }

    private fun android.database.Cursor.getStringOrDefault(col: String, default: String): String {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else default
    }

    private fun android.database.Cursor.getStringOrNull(col: String): String? {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else null
    }

    private fun android.database.Cursor.getIntOrDefault(col: String, default: Int): Int {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else default
    }

    private fun android.database.Cursor.getLongOrDefault(col: String, default: Long): Long {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else default
    }

    private fun android.database.Cursor.getDoubleOrDefault(col: String, default: Double): Double {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getDouble(idx) else default
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
