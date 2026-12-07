package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.CategoryEntity
import com.example.model.TransactionType

object DefaultCategories {

    val emojiChoices: List<String> = listOf(
        "🍜", "☕", "🏪", "🚕", "🎬", "🧾", "🩺", "👕",
        "📚", "🏠", "📦", "🎉", "⛽", "💈", "📄", "💰",
        "🤑", "📜", "🎁", "🧧", "🌸", "💵", "💳", "📈"
    )

    fun defaultsForUser(userId: String): List<CategoryEntity> {
        val now = System.currentTimeMillis()
        val list = mutableListOf<CategoryEntity>()
        var order = 0

        fun addParent(
            id: String,
            name: String,
            type: TransactionType,
            iconKey: String,
            colorHex: Long,
            emoji: String,
            subs: List<Pair<String, String>> = emptyList()
        ) {
            list.add(
                CategoryEntity(
                    id = id,
                    userId = userId,
                    name = name,
                    type = type.name,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    isDeleted = false,
                    clientUpdatedAt = now,
                    isSynced = false,
                    parentId = null,
                    emoji = emoji,
                    sortOrder = order++
                )
            )
            subs.forEachIndexed { idx, (subSuffix, subTitle) ->
                val parts = subTitle.split("|", limit = 2)
                val subEmoji = if (parts.size == 2) parts[0] else ""
                val subName = if (parts.size == 2) parts[1] else subTitle
                list.add(
                    CategoryEntity(
                        id = "${id}_sub_$subSuffix",
                        userId = userId,
                        name = subName,
                        type = type.name,
                        iconKey = iconKey,
                        colorHex = colorHex,
                        isDeleted = false,
                        clientUpdatedAt = now,
                        isSynced = false,
                        parentId = id,
                        emoji = subEmoji,
                        sortOrder = idx
                    )
                )
            }
        }

        // Expense Categories & Subcategories (Money Manager style)
        addParent(
            id = "cat_food",
            name = "Makanan & Minuman",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorHex = 0xFF059669,
            emoji = "🍜",
            subs = listOf(
                "lunch" to "🍽️|Makan Siang",
                "dinner" to "🍛|Makan Malam",
                "coffee" to "☕|Kafe & Jajan",
                "drink" to "🧋|Minuman",
                "delivery" to "🛵|Pesan Antar",
                "water" to "💧|Air Mineral"
            )
        )
        addParent(
            id = "cat_store",
            name = "Toko & Minimarket",
            type = TransactionType.EXPENSE,
            iconKey = "store",
            colorHex = 0xFF2563EB,
            emoji = "🏪",
            subs = listOf(
                "alfamart" to "🏪|Alfamart",
                "indomaret" to "🏬|Indomaret",
                "warung" to "🏡|Warung",
                "mall" to "🛍️|Mall",
                "apotek" to "💊|Apotek"
            )
        )
        addParent(
            id = "cat_transport",
            name = "Transportasi",
            type = TransactionType.EXPENSE,
            iconKey = "car",
            colorHex = 0xFF0D9488,
            emoji = "🚕",
            subs = listOf(
                "goride" to "🛵|GoRide / GrabBike",
                "gocar" to "🚗|GoCar / GrabCar",
                "bus" to "🚌|Bus / Trans",
                "train" to "🚆|Kereta / KRL",
                "fuel" to "⛽|Bensin",
                "park" to "🅿️|Parkir & Tol"
            )
        )
        addParent(
            id = "cat_entertainment",
            name = "Hiburan & Budaya",
            type = TransactionType.EXPENSE,
            iconKey = "movie",
            colorHex = 0xFF7C3AED,
            emoji = "🎬",
            subs = listOf(
                "movie" to "🎞️|Bioskop",
                "music" to "🎵|Musik",
                "subs" to "📱|Langganan Apps",
                "game" to "🎮|Game & Top Up",
                "books" to "📚|Buku"
            )
        )
        addParent(
            id = "cat_bills",
            name = "Tagihan & Utilitas",
            type = TransactionType.EXPENSE,
            iconKey = "receipt",
            colorHex = 0xFFD97706,
            emoji = "🧾",
            subs = listOf(
                "pln" to "⚡|Listrik PLN",
                "wifi" to "📶|Internet & WiFi",
                "pulsa" to "📱|Pulsa & Data",
                "pdam" to "🚿|PDAM"
            )
        )
        addParent(
            id = "cat_health",
            name = "Kesehatan",
            type = TransactionType.EXPENSE,
            iconKey = "health",
            colorHex = 0xFFE11D48,
            emoji = "🩺",
            subs = listOf(
                "doctor" to "🏥|Rumah Sakit & Dokter",
                "med" to "💊|Obat-obatan",
                "bpjs" to "🪪|BPJS",
                "gym" to "🏋️|Gym & Olahraga"
            )
        )
        addParent(
            id = "cat_shopping",
            name = "Belanja & Pakaian",
            type = TransactionType.EXPENSE,
            iconKey = "shopping",
            colorHex = 0xFF0284C7,
            emoji = "👕",
            subs = listOf(
                "clothes" to "👕|Pakaian",
                "shoes" to "👟|Sepatu & Sandal",
                "package" to "📦|Shopee / Tokopedia",
                "barber" to "💈|Perawatan & Barber"
            )
        )
        addParent(
            id = "cat_education",
            name = "Pendidikan",
            type = TransactionType.EXPENSE,
            iconKey = "school",
            colorHex = 0xFF0891B2,
            emoji = "📚",
            subs = listOf(
                "tuition" to "🎓|Sekolah / Kuliah",
                "supplies" to "✏️|Alat Tulis & Buku",
                "course" to "💻|Kursus"
            )
        )
        addParent(
            id = "cat_home",
            name = "Rumah Tangga & Jasa",
            type = TransactionType.EXPENSE,
            iconKey = "home",
            colorHex = 0xFF65A30D,
            emoji = "🏠",
            subs = listOf(
                "laundry" to "🧺|Laundry",
                "kitchen" to "🍳|Dapur & Kebersihan",
                "service" to "🔧|Servis & Perbaikan"
            )
        )
        addParent(
            id = "cat_other_exp",
            name = "Lainnya",
            type = TransactionType.EXPENSE,
            iconKey = "category",
            colorHex = 0xFF64748B,
            emoji = "📄"
        )

        // Income Categories & Subcategories
        addParent(
            id = "cat_salary",
            name = "Gaji",
            type = TransactionType.INCOME,
            iconKey = "bank",
            colorHex = 0xFF059669,
            emoji = "💰",
            subs = listOf(
                "main" to "💼|Gaji Pokok",
                "overtime" to "⏰|Lembur & Tunjangan"
            )
        )
        addParent(
            id = "cat_allowance",
            name = "Uang Saku",
            type = TransactionType.INCOME,
            iconKey = "money",
            colorHex = 0xFF10B981,
            emoji = "🤑",
            subs = listOf(
                "pocket" to "💵|Kiriman",
                "change" to "🪙|Kembalian"
            )
        )
        addParent(
            id = "cat_business",
            name = "Penjualan & Jasa",
            type = TransactionType.INCOME,
            iconKey = "store",
            colorHex = 0xFF0D9488,
            emoji = "📜",
            subs = listOf(
                "freelance" to "🔧|Jasa / Freelance",
                "goods" to "📦|Jual Barang",
                "pulsa_sell" to "📱|Resell Pulsa & Kuota",
                "invest_sell" to "📈|Profit Saham / Kripto"
            )
        )
        addParent(
            id = "cat_bonus",
            name = "Hadiah & Bonus",
            type = TransactionType.INCOME,
            iconKey = "gift",
            colorHex = 0xFFD97706,
            emoji = "🎁",
            subs = listOf(
                "thr" to "🎉|Bonus & THR",
                "family" to "👨‍👩‍👧|Keluarga",
                "other" to "🎊|Hadiah Lain"
            )
        )
        addParent(
            id = "cat_cashback",
            name = "Cashback",
            type = TransactionType.INCOME,
            iconKey = "gift",
            colorHex = 0xFFE11D48,
            emoji = "🧧"
        )
        addParent(
            id = "cat_invest",
            name = "Bunga & Investasi",
            type = TransactionType.INCOME,
            iconKey = "trending",
            colorHex = 0xFF2563EB,
            emoji = "🌸",
            subs = listOf(
                "interest" to "🏦|Bunga Tabungan",
                "dividend" to "📊|Dividen"
            )
        )
        addParent(
            id = "cat_other_inc",
            name = "Pemasukan Lain",
            type = TransactionType.INCOME,
            iconKey = "money",
            colorHex = 0xFF10B981,
            emoji = "💵"
        )

        return list
    }

    fun subCategoryDefaultsOnly(userId: String): List<CategoryEntity> =
        defaultsForUser(userId).filter { it.parentId != null }

    fun iconForKey(key: String): ImageVector = when (key) {
        "restaurant" -> Icons.Rounded.Restaurant
        "car" -> Icons.Rounded.DirectionsCar
        "shopping" -> Icons.Rounded.ShoppingBag
        "receipt" -> Icons.AutoMirrored.Rounded.ReceiptLong
        "health" -> Icons.Rounded.LocalHospital
        "movie" -> Icons.Rounded.Movie
        "school" -> Icons.Rounded.School
        "home" -> Icons.Rounded.Home
        "bank" -> Icons.Rounded.AccountBalance
        "gift" -> Icons.Rounded.CardGiftcard
        "store" -> Icons.Rounded.Storefront
        "trending" -> Icons.Rounded.TrendingUp
        "money" -> Icons.Rounded.AttachMoney
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        else -> Icons.Rounded.Category
    }
}
