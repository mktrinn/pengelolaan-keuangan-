package com.example.model

import com.example.data.local.CardEntity
import com.example.data.local.TransactionEntity

enum class TransactionType(val labelId: String, val mmLabelId: String) {
    EXPENSE("Pengeluaran", "Pengeluaran"),
    INCOME("Pemasukan", "Pendapatan"),
    TRANSFER("Transfer", "Transfer");

    companion object {
        fun fromName(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

const val LOCAL_GUEST_USER_ID = "local_guest"

enum class CardType(
    val labelId: String,
    val emoji: String,
    val issuerHint: String
) {
    DEBIT("Bank / Debit", "🏦", "Mis. BCA, Mandiri, BNI"),
    CREDIT("Kartu Kredit", "💳", "Mis. BCA Visa, Mandiri JCB"),
    EWALLET("E-Wallet", "📱", "Mis. GoPay, OVO, DANA, ShopeePay"),
    STOCK("Saham", "📈", "Mis. Bibit, Stockbit, Ajaib, IPOT"),
    CRYPTO("Crypto", "💠", "Mis. Indodax, Pintu, Binance, Tokocrypto"),
    MERCHANT("Merchant", "🏪", "Mis. Shopee Merchant, GoPay Merchant"),
    CASH("Uang Tunai", "💵", "Mis. Dompet Utama, Brankas"),
    COIN("Uang Koin", "🪙", "Mis. Celengan Koin, Receh");

    companion object {
        fun fromName(raw: String?): CardType =
            entries.firstOrNull { it.name == raw } ?: DEBIT
    }
}

enum class AppIconStyle(
    val aliasClassName: String,
    val labelId: String,
    val bgStartHex: Long,
    val bgEndHex: Long,
    val badgeEmoji: String
) {
    EMERALD("com.example.LauncherEmerald", "Emerald Klasik", 0xFF059669L, 0xFF064E3BL, "💼"),
    OCEAN("com.example.LauncherOcean", "Ocean Sapphire", 0xFF2563EBL, 0xFF1E3A8AL, "💎"),
    GOLD("com.example.LauncherGold", "Sultan Gold", 0xFFD97706L, 0xFF1C1917L, "🪙"),
    CORAL("com.example.LauncherCoral", "Sunset Coral", 0xFFE11D48L, 0xFFF97316L, "🌸"),
    MIDNIGHT("com.example.LauncherMidnight", "Minimalis Gelap", 0xFF1E293BL, 0xFF0F172AL, "⚡");

    companion object {
        fun fromName(raw: String?): AppIconStyle =
            entries.firstOrNull { it.name == raw } ?: EMERALD
    }
}

enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val displayName: String,
    val fractionDigits: Int
) {
    IDR("IDR", "Rp", "Rupiah Indonesia", 0),
    USD("USD", "US$", "Dolar AS", 2),
    SGD("SGD", "S$", "Dolar Singapura", 2),
    MYR("MYR", "RM", "Ringgit Malaysia", 2),
    EUR("EUR", "€", "Euro", 2),
    JPY("JPY", "JP¥", "Yen Jepang", 0);

    companion object {
        fun fromCode(raw: String?): CurrencyCode =
            entries.firstOrNull { it.code == raw } ?: IDR
    }
}

enum class ThemeMode(val labelId: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap");

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AppThemePreset(
    val labelId: String,
    val accentHex: Long,
    val secondaryHex: Long
) {
    EMERALD("Emerald Mint", 0xFF059669L, 0xFF0D9488L),
    OCEAN("Ocean Sapphire", 0xFF2563EBL, 0xFF0284C7L),
    CORAL("Sunset Coral", 0xFFE11D48L, 0xFFF97316L),
    LAVENDER("Royal Lavender", 0xFF7C3AEDL, 0xFFEC4899L),
    AMBER("Amber Gold", 0xFFD97706L, 0xFFB45309L),
    SLATE("Monochrome Slate", 0xFF334155L, 0xFF475569L);

    companion object {
        fun fromName(raw: String?): AppThemePreset =
            entries.firstOrNull { it.name == raw } ?: EMERALD
    }
}

data class BackgroundCustomization(
    val photoPath: String? = null,
    val applyOnOverviewHeader: Boolean = true,
    val applyOnOverviewPage: Boolean = false,
    val applyOnCardsPage: Boolean = true,
    val applyOnAnalyticsPage: Boolean = false,
    val overlayAlpha: Float = 0.78f
)

data class CardWithBalance(
    val card: CardEntity,
    val currentBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val transactionCount: Int
)

data class TransactionWithDetails(
    val transaction: TransactionEntity,
    val cardName: String,
    val targetCardName: String?,
    val categoryIconKey: String,
    val categoryColorHex: Long,
    val categoryEmoji: String = ""
)

data class MonthlyChartPoint(
    val year: Int,
    val month: Int, // 1..12
    val label: String,
    val income: Double,
    val expense: Double
)

data class DailyChartPoint(
    val dayOfMonth: Int,
    val income: Double,
    val expense: Double
)

data class CategoryBreakdown(
    val categoryId: String,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val amount: Double,
    val percentage: Float,
    val transactionCount: Int
)

data class MonthlyAnalytics(
    val year: Int,
    val month: Int,
    val currencyCode: CurrencyCode,
    val totalIncome: Double,
    val totalExpense: Double,
    val netCashFlow: Double,
    val dailyAverageExpense: Double,
    val sixMonthTrend: List<MonthlyChartPoint>,
    val dailyTrend: List<DailyChartPoint>,
    val categoryBreakdowns: List<CategoryBreakdown>
)

data class SyncSummary(
    val pushedCount: Int,
    val pulledCount: Int,
    val syncedAtMillis: Long
)

enum class BackupFormat(val label: String, val extension: String, val mimeType: String) {
    PDF("Laporan PDF (.pdf)", "pdf", "application/pdf"),
    CSV("Spreadsheet CSV (.csv)", "csv", "text/csv"),
    MMBAK("Backup Money Manager (.mmbak)", "mmbak", "application/octet-stream"),
    SQLITE("Database SQLite (.sqlite)", "sqlite", "application/octet-stream")
}

data class RestorePreview(
    val sourceFormat: String,
    val cardCount: Int,
    val transactionCount: Int,
    val categoryCount: Int
)
