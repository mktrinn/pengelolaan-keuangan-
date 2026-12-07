package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CurrencyCode
import com.example.model.TransactionType
import com.example.ui.theme.MmExpenseCoral
import com.example.ui.theme.MmIncomeBlue
import com.example.ui.theme.MmTransferSlate
import com.example.ui.theme.MoneyTextMedium
import com.example.util.CurrencyFormatter
import java.util.Calendar

private enum class RecorderFocusField {
    TOTAL,
    FEE,
    CATEGORY,
    ASSET,
    TARGET_ASSET,
    NONE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionRecorderScreen(
    existing: TransactionEntity?,
    initialType: TransactionType? = null,
    cards: List<CardWithBalance>,
    categories: List<CategoryEntity>,
    defaultCurrency: CurrencyCode,
    subCategoryEnabled: Boolean,
    onDismiss: () -> Unit,
    onOpenCategoryManager: (TransactionType) -> Unit,
    onOpenAddCard: () -> Unit,
    onQuickAddSubCategory: (parentCategory: CategoryEntity, name: String) -> Unit,
    onSave: (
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
        timestamp: Long,
        closeAfterSave: Boolean
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val focusManager = LocalFocusManager.current

    var type by remember(existing, initialType) {
        mutableStateOf(
            existing?.let { TransactionType.fromName(it.type) } ?: initialType ?: TransactionType.EXPENSE
        )
    }
    var timestamp by remember(existing) {
        mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis())
    }

    var selectedCardId by remember(existing, cards) {
        mutableStateOf(existing?.cardId ?: cards.firstOrNull()?.card?.id.orEmpty())
    }
    var targetCardId by remember(existing, cards) {
        mutableStateOf(
            existing?.targetCardId ?: cards.firstOrNull { it.card.id != selectedCardId }?.card?.id
        )
    }

    val selectedCardObj = cards.firstOrNull { it.card.id == selectedCardId }?.card
    var currency by remember(existing, selectedCardObj) {
        mutableStateOf(
            existing?.let { CurrencyCode.fromCode(it.currency) }
                ?: selectedCardObj?.let { CurrencyCode.fromCode(it.currency) }
                ?: defaultCurrency
        )
    }

    var amountExpr by remember(existing) {
        mutableStateOf(
            if (existing != null) {
                if (existing.amount % 1.0 == 0.0) existing.amount.toLong().toString()
                else existing.amount.toString()
            } else ""
        )
    }
    var showFeeRow by remember(existing) {
        mutableStateOf((existing?.feeAmount ?: 0.0) > 0.0)
    }
    var feeExpr by remember(existing) {
        mutableStateOf(
            if ((existing?.feeAmount ?: 0.0) > 0.0) {
                val f = existing!!.feeAmount
                if (f % 1.0 == 0.0) f.toLong().toString() else f.toString()
            } else ""
        )
    }

    val parentCategories = remember(categories, type) {
        val targetType = if (type == TransactionType.INCOME) TransactionType.INCOME.name else TransactionType.EXPENSE.name
        categories.filter { it.type == targetType && it.parentId == null }
    }
    var selectedParentId by remember(existing, parentCategories) {
        mutableStateOf(
            existing?.categoryId?.takeIf { id -> parentCategories.any { it.id == id } }
                ?: parentCategories.firstOrNull()?.id.orEmpty()
        )
    }
    var selectedSubCategoryId by remember(existing) {
        mutableStateOf(existing?.subCategoryId)
    }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var activeField by remember(existing) {
        mutableStateOf(if (existing == null) RecorderFocusField.TOTAL else RecorderFocusField.NONE)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var quickSubParent by remember { mutableStateOf<CategoryEntity?>(null) }
    var quickSubName by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeField != RecorderFocusField.NONE) {
            activeField = RecorderFocusField.NONE
        } else {
            onDismiss()
        }
    }

    val activeAccent = when (type) {
        TransactionType.INCOME -> MmIncomeBlue
        TransactionType.EXPENSE -> MmExpenseCoral
        TransactionType.TRANSFER -> MmTransferSlate
    }

    val evaluatedAmount by remember(amountExpr) {
        mutableDoubleStateOf(evaluateSimpleMath(amountExpr))
    }
    val evaluatedFee by remember(feeExpr) {
        mutableDoubleStateOf(evaluateSimpleMath(feeExpr))
    }

    val selectedParent = parentCategories.firstOrNull { it.id == selectedParentId }
    val selectedSub = selectedSubCategoryId?.let { subId ->
        categories.firstOrNull { it.id == subId && it.parentId == selectedParent?.id }
    }
    val categoryDisplay = when {
        selectedParent == null -> "Pilih kategori"
        selectedSub != null && subCategoryEnabled -> {
            val pEmoji = selectedParent.emoji.takeIf { it.isNotBlank() }?.plus(" ") ?: ""
            val sEmoji = selectedSub.emoji.takeIf { it.isNotBlank() }?.plus(" ") ?: ""
            "$pEmoji${selectedParent.name}  /  $sEmoji${selectedSub.name}"
        }
        else -> {
            val pEmoji = selectedParent.emoji.takeIf { it.isNotBlank() }?.plus(" ") ?: ""
            "$pEmoji${selectedParent.name}"
        }
    }

    val selectedSourceCard = cards.firstOrNull { it.card.id == selectedCardId }
    val selectedTargetCard = cards.firstOrNull { it.card.id == targetCardId }

    fun submit(closeAfterSave: Boolean) {
        val finalAmount = evaluateSimpleMath(amountExpr)
        if (finalAmount <= 0.0) {
            validationError = "Masukkan nominal transaksi lebih dari 0."
            activeField = RecorderFocusField.TOTAL
            return
        }
        if (selectedSourceCard == null) {
            validationError = "Tambahkan minimal 1 kartu/aset terlebih dahulu."
            activeField = RecorderFocusField.ASSET
            return
        }
        if (type == TransactionType.TRANSFER && (targetCardId == null || targetCardId == selectedCardId)) {
            validationError = "Pilih aset tujuan yang berbeda untuk transfer."
            activeField = RecorderFocusField.TARGET_ASSET
            return
        }
        validationError = null

        val finalCatId = if (type == TransactionType.TRANSFER) "cat_transfer" else (selectedParent?.id ?: "cat_other_exp")
        val finalCatName = if (type == TransactionType.TRANSFER) "Transfer Antar Aset" else (selectedParent?.name ?: "Lainnya")
        val finalSubId = if (type == TransactionType.TRANSFER || !subCategoryEnabled) null else selectedSub?.id
        val finalSubName = if (type == TransactionType.TRANSFER || !subCategoryEnabled) null else selectedSub?.name
        val finalFee = if (type == TransactionType.TRANSFER && showFeeRow) evaluateSimpleMath(feeExpr) else 0.0
        val defaultTitle = when {
            title.isNotBlank() -> title.trim()
            type == TransactionType.TRANSFER -> "Transfer ke ${selectedTargetCard?.card?.name ?: "Aset"}"
            !finalSubName.isNullOrBlank() -> finalSubName
            else -> finalCatName
        }

        onSave(
            selectedCardId,
            targetCardId,
            type,
            finalAmount,
            currency,
            finalCatId,
            finalCatName,
            finalSubId,
            finalSubName,
            finalFee,
            defaultTitle,
            note,
            timestamp,
            closeAfterSave
        )
        if (!closeAfterSave) {
            amountExpr = ""
            feeExpr = ""
            title = ""
            note = ""
            activeField = RecorderFocusField.TOTAL
        }
    }

    // Clean, solid-background screen (intentionally NO custom photo wallpaper here!)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("recorder_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    text = type.mmLabelId,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (existing != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_tx_button")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus transaksi",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 3 Outlined Tabs (Pendapatan | Pengeluaran | Transfer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    TransactionType.INCOME,
                    TransactionType.EXPENSE,
                    TransactionType.TRANSFER
                ).forEach { tabType ->
                    val isSelected = type == tabType
                    val tabColor = when (tabType) {
                        TransactionType.INCOME -> MmIncomeBlue
                        TransactionType.EXPENSE -> MmExpenseCoral
                        TransactionType.TRANSFER -> MmTransferSlate
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) tabColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) tabColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                type = tabType
                                validationError = null
                                if (tabType != TransactionType.TRANSFER) {
                                    val newTarget = if (tabType == TransactionType.INCOME) TransactionType.INCOME.name else TransactionType.EXPENSE.name
                                    val match = categories.firstOrNull { it.type == newTarget && it.parentId == null }
                                    selectedParentId = match?.id.orEmpty()
                                    selectedSubCategoryId = null
                                }
                            }
                            .testTag("type_tab_${tabType.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tabType.mmLabelId,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) tabColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Scrollable Form Ledger + Secondary Section
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(2.dp))

                // Tanggal & Jam
                LedgerFormRow(
                    label = "Tanggal",
                    isActive = false,
                    accentColor = activeAccent,
                    onClick = {
                        focusManager.clearFocus()
                        showDatePicker = true
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = CurrencyFormatter.formatShortDateWithDay(timestamp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.clickable {
                                focusManager.clearFocus()
                                showDatePicker = true
                            }
                        )
                        Text(
                            text = CurrencyFormatter.formatTime24(timestamp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable {
                                focusManager.clearFocus()
                                showTimePicker = true
                            }
                        )
                    }
                }

                // Total (+ Biaya button on Transfer)
                LedgerFormRow(
                    label = "Total",
                    isActive = activeField == RecorderFocusField.TOTAL,
                    accentColor = activeAccent,
                    onClick = {
                        focusManager.clearFocus()
                        activeField = RecorderFocusField.TOTAL
                    },
                    modifier = Modifier.testTag("tx_amount_input")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val displayAmount = if (amountExpr.isBlank()) {
                                CurrencyFormatter.format(0.0, currency)
                            } else if (amountExpr.contains('+') || amountExpr.drop(1).contains('-')) {
                                "${currency.symbol} $amountExpr  (= ${CurrencyFormatter.format(evaluatedAmount, currency)})"
                            } else {
                                CurrencyFormatter.format(evaluatedAmount, currency)
                            }
                            Text(
                                text = displayAmount,
                                style = MoneyTextMedium.copy(fontSize = 18.sp),
                                color = if (amountExpr.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else activeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (type == TransactionType.TRANSFER) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (showFeeRow) activeAccent.copy(alpha = 0.14f) else Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        focusManager.clearFocus()
                                        showFeeRow = !showFeeRow
                                        if (showFeeRow) activeField = RecorderFocusField.FEE
                                    }
                            ) {
                                Text(
                                    text = "Biaya",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showFeeRow) activeAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (type == TransactionType.TRANSFER && showFeeRow) {
                    LedgerFormRow(
                        label = "Biaya",
                        isActive = activeField == RecorderFocusField.FEE,
                        accentColor = activeAccent,
                        onClick = {
                            focusManager.clearFocus()
                            activeField = RecorderFocusField.FEE
                        }
                    ) {
                        Text(
                            text = CurrencyFormatter.format(evaluatedFee, currency),
                            style = MoneyTextMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                if (type == TransactionType.TRANSFER) {
                    // Uang keluar -> Uang masuk + Swap button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LedgerFormRow(
                                label = "Uang keluar",
                                isActive = activeField == RecorderFocusField.ASSET,
                                accentColor = activeAccent,
                                onClick = {
                                    focusManager.clearFocus()
                                    activeField = RecorderFocusField.ASSET
                                }
                            ) {
                                Text(
                                    text = selectedSourceCard?.let {
                                        "${cardEmoji(CardType.fromName(it.card.cardType))} ${it.card.name}"
                                    } ?: "Pilih aset asal",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selectedSourceCard != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LedgerFormRow(
                                label = "Uang masuk",
                                isActive = activeField == RecorderFocusField.TARGET_ASSET,
                                accentColor = activeAccent,
                                onClick = {
                                    focusManager.clearFocus()
                                    activeField = RecorderFocusField.TARGET_ASSET
                                }
                            ) {
                                Text(
                                    text = selectedTargetCard?.let {
                                        "${cardEmoji(CardType.fromName(it.card.cardType))} ${it.card.name}"
                                    } ?: "Pilih aset tujuan",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selectedTargetCard != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val oldSource = selectedCardId
                                val oldTarget = targetCardId
                                if (oldTarget != null) {
                                    selectedCardId = oldTarget
                                    targetCardId = oldSource
                                }
                            }
                        ) {
                            Icon(
                                Icons.Rounded.SwapVert,
                                contentDescription = "Tukar aset asal dan tujuan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Kategori (+ Sub-kategori)
                    LedgerFormRow(
                        label = "Kategori",
                        isActive = activeField == RecorderFocusField.CATEGORY,
                        accentColor = activeAccent,
                        onClick = {
                            focusManager.clearFocus()
                            activeField = RecorderFocusField.CATEGORY
                        },
                        modifier = Modifier.testTag("tx_category_row")
                    ) {
                        Text(
                            text = categoryDisplay,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedParent != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Aset / Kartu Bank
                    LedgerFormRow(
                        label = "Aset",
                        isActive = activeField == RecorderFocusField.ASSET,
                        accentColor = activeAccent,
                        onClick = {
                            focusManager.clearFocus()
                            activeField = RecorderFocusField.ASSET
                        },
                        modifier = Modifier.testTag("tx_asset_row")
                    ) {
                        Text(
                            text = selectedSourceCard?.let {
                                "${cardEmoji(CardType.fromName(it.card.cardType))} ${it.card.name} (${CurrencyFormatter.formatCompact(it.currentBalance, CurrencyCode.fromCode(it.card.currency))})"
                            } ?: "Pilih kartu / aset",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedSourceCard != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Catatan (Title)
                LedgerFormRow(
                    label = "Catatan",
                    isActive = false,
                    accentColor = activeAccent,
                    onClick = null
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 15.sp
                        ),
                        cursorBrush = SolidColor(activeAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (it.isFocused) activeField = RecorderFocusField.NONE }
                            .testTag("tx_title_input"),
                        decorationBox = { inner ->
                            Box {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "Contoh: Makan siang / Gaji",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Tags & Deskripsi section
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("#Penting", "#Rutinan", "#Kerja", "#Keluarga", "#Reimburse")) { tag ->
                                val tagged = note.contains(tag)
                                FilterChip(
                                    selected = tagged,
                                    onClick = {
                                        note = if (tagged) {
                                            note.replace(tag, "").trim()
                                        } else {
                                            if (note.isBlank()) tag else "${note.trim()} $tag"
                                        }
                                    },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it.take(300) },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(activeAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) activeField = RecorderFocusField.NONE },
                            decorationBox = { inner ->
                                Box {
                                    if (note.isEmpty()) {
                                        Text(
                                            text = "Deskripsi tambahan (opsional)...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = validationError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(10.dp))
            }

            // Pinned Simpan + Lanjut Bar (always visible right above the docked keypad/picker)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { submit(closeAfterSave = true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_tx_button")
                ) {
                    Text(
                        text = if (existing == null) "Simpan" else "Perbarui",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (existing == null) {
                    OutlinedButton(
                        onClick = { submit(closeAfterSave = false) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_continue_tx_button")
                    ) {
                        Text("Lanjut")
                    }
                }
            }

            // Docked Smart Bottom Input Panel (Keypad / Category Split / Asset Grid)
            when (activeField) {
                RecorderFocusField.TOTAL, RecorderFocusField.FEE -> {
                    val isFee = activeField == RecorderFocusField.FEE
                    MoneyManagerKeypadPanel(
                        headerTitle = if (isFee) "Biaya Admin" else "Total",
                        accentColor = activeAccent,
                        selectedCurrency = currency,
                        onSelectCurrency = { currency = it },
                        currentExpression = if (isFee) feeExpr else amountExpr,
                        onExpressionChange = { updated ->
                            if (isFee) feeExpr = updated else amountExpr = updated
                        },
                        onDone = {
                            if (isFee) {
                                feeExpr = formatEvaluatedExpr(evaluateSimpleMath(feeExpr))
                                activeField = RecorderFocusField.ASSET
                            } else {
                                val valNum = evaluateSimpleMath(amountExpr)
                                amountExpr = if (valNum > 0) formatEvaluatedExpr(valNum) else ""
                                activeField = if (type == TransactionType.TRANSFER) {
                                    RecorderFocusField.ASSET
                                } else {
                                    RecorderFocusField.CATEGORY
                                }
                            }
                        },
                        onClose = { activeField = RecorderFocusField.NONE }
                    )
                }

                RecorderFocusField.CATEGORY -> {
                    CategorySplitPickerPanel(
                        parentCategories = parentCategories,
                        allCategories = categories,
                        selectedParentId = selectedParentId,
                        selectedSubCategoryId = selectedSubCategoryId,
                        subCategoryEnabled = subCategoryEnabled,
                        accentColor = activeAccent,
                        onSelectParent = { parent, hasSubs ->
                            selectedParentId = parent.id
                            if (!subCategoryEnabled || !hasSubs) {
                                selectedSubCategoryId = null
                                activeField = RecorderFocusField.ASSET
                            }
                        },
                        onSelectSub = { parent, sub ->
                            selectedParentId = parent.id
                            selectedSubCategoryId = sub?.id
                            activeField = RecorderFocusField.ASSET
                        },
                        onAddSubCategory = { parent ->
                            quickSubParent = parent
                            quickSubName = ""
                        },
                        onEditCategories = { onOpenCategoryManager(type) },
                        onClose = { activeField = RecorderFocusField.NONE }
                    )
                }

                RecorderFocusField.ASSET, RecorderFocusField.TARGET_ASSET -> {
                    val isTarget = activeField == RecorderFocusField.TARGET_ASSET
                    AssetGridPickerPanel(
                        title = when {
                            isTarget -> "Uang masuk"
                            type == TransactionType.TRANSFER -> "Uang keluar"
                            else -> "Aset"
                        },
                        cards = cards,
                        selectedCardId = if (isTarget) targetCardId else selectedCardId,
                        accentColor = activeAccent,
                        onSelectCard = { cw ->
                            if (isTarget) {
                                targetCardId = cw.card.id
                                activeField = RecorderFocusField.NONE
                            } else {
                                selectedCardId = cw.card.id
                                currency = CurrencyCode.fromCode(cw.card.currency)
                                if (type == TransactionType.TRANSFER) {
                                    if (targetCardId == cw.card.id) {
                                        targetCardId = cards.firstOrNull { it.card.id != cw.card.id }?.card?.id
                                    }
                                    activeField = RecorderFocusField.TARGET_ASSET
                                } else {
                                    activeField = RecorderFocusField.NONE
                                }
                            }
                        },
                        onAddCard = onOpenAddCard,
                        onClose = { activeField = RecorderFocusField.NONE }
                    )
                }

                RecorderFocusField.NONE -> Unit
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { pickedDate ->
                        val oldCal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        val newCal = Calendar.getInstance().apply {
                            timeInMillis = pickedDate
                            set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                            set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                        }
                        timestamp = newCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = timestamp
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                    }
                    timestamp = updated.timeInMillis
                    showTimePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }

    if (quickSubParent != null) {
        val parent = quickSubParent!!
        AlertDialog(
            onDismissRequest = { quickSubParent = null },
            title = { Text("Tambah Sub-Kategori (${parent.name})") },
            text = {
                OutlinedTextField(
                    value = quickSubName,
                    onValueChange = { quickSubName = it.take(50) },
                    label = { Text("Nama Sub-Kategori") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (quickSubName.isNotBlank()) {
                        onQuickAddSubCategory(parent, quickSubName.trim())
                        quickSubParent = null
                    }
                }) { Text("Tambah") }
            },
            dismissButton = {
                TextButton(onClick = { quickSubParent = null }) { Text("Batal") }
            }
        )
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Transaksi?") },
            text = { Text("Saldo kartu terkait akan otomatis disesuaikan kembali.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun LedgerFormRow(
    label: String,
    isActive: Boolean,
    accentColor: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(86.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
        HorizontalDivider(
            thickness = if (isActive) 1.8.dp else 1.dp,
            color = if (isActive) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun MoneyManagerKeypadPanel(
    headerTitle: String,
    accentColor: Color,
    selectedCurrency: CurrencyCode,
    onSelectCurrency: (CurrencyCode) -> Unit,
    currentExpression: String,
    onExpressionChange: (String) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup papan angka", modifier = Modifier.size(18.dp))
                }
            }

            // Currency Quick Switch Bar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CurrencyCode.entries) { cur ->
                    val chosen = selectedCurrency == cur
                    Surface(
                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectCurrency(cur) }
                    ) {
                        Text(
                            text = cur.symbol,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (chosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 4x4 Numeric Grid
            fun appendToken(token: String) {
                if (currentExpression.length >= 18) return
                when (token) {
                    "+", "-" -> {
                        if (currentExpression.isNotEmpty() &&
                            currentExpression.last() != '+' &&
                            currentExpression.last() != '-' &&
                            currentExpression.last() != '.'
                        ) {
                            onExpressionChange(currentExpression + token)
                        }
                    }
                    "." -> {
                        val lastSeg = currentExpression.split('+', '-').lastOrNull().orEmpty()
                        if (!lastSeg.contains('.')) {
                            onExpressionChange(if (lastSeg.isEmpty()) "${currentExpression}0." else "$currentExpression.")
                        }
                    }
                    "000" -> {
                        if (currentExpression.isNotEmpty() && currentExpression.last().isDigit()) {
                            onExpressionChange(currentExpression + "000")
                        }
                    }
                    else -> onExpressionChange(currentExpression + token)
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                KeypadRow(
                    cells = listOf("1", "2", "3", "BACK"),
                    accentColor = accentColor,
                    onKey = { key ->
                        if (key == "BACK") {
                            onExpressionChange(currentExpression.dropLast(1))
                        } else {
                            appendToken(key)
                        }
                    }
                )
                KeypadRow(
                    cells = listOf("4", "5", "6", "-"),
                    accentColor = accentColor,
                    onKey = ::appendToken
                )
                KeypadRow(
                    cells = listOf("7", "8", "9", "+"),
                    accentColor = accentColor,
                    onKey = ::appendToken
                )
                KeypadRow(
                    cells = listOf("000", "0", ".", "DONE"),
                    accentColor = accentColor,
                    onKey = { key ->
                        if (key == "DONE") onDone() else appendToken(key)
                    }
                )
            }
        }
    }
}

@Composable
private fun KeypadRow(
    cells: List<String>,
    accentColor: Color,
    onKey: (String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        cells.forEach { key ->
            val isDone = key == "DONE"
            val isBack = key == "BACK"
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .background(if (isDone) accentColor else MaterialTheme.colorScheme.surface)
                    .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    .clickable { onKey(key) }
                    .testTag("keypad_${key.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isDone -> Text(
                        text = "Selesai",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    isBack -> Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = "Hapus angka",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    else -> Text(
                        text = if (key == ".") "," else key,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CategorySplitPickerPanel(
    parentCategories: List<CategoryEntity>,
    allCategories: List<CategoryEntity>,
    selectedParentId: String,
    selectedSubCategoryId: String?,
    subCategoryEnabled: Boolean,
    accentColor: Color,
    onSelectParent: (CategoryEntity, hasSubs: Boolean) -> Unit,
    onSelectSub: (CategoryEntity, CategoryEntity?) -> Unit,
    onAddSubCategory: (CategoryEntity) -> Unit,
    onEditCategories: () -> Unit,
    onClose: () -> Unit
) {
    val activeParent = parentCategories.firstOrNull { it.id == selectedParentId } ?: parentCategories.firstOrNull()
    val childSubs = remember(allCategories, activeParent?.id) {
        if (activeParent == null) emptyList()
        else allCategories.filter { it.parentId == activeParent.id }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onEditCategories,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("open_category_manager_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Kelola kategori & sub-kategori", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup pemilih kategori", modifier = Modifier.size(18.dp))
                }
            }

            if (!subCategoryEnabled) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(parentCategories, key = { it.id }) { cat ->
                        val isSelected = cat.id == selectedParentId
                        Box(
                            modifier = Modifier
                                .height(62.dp)
                                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                .background(if (isSelected) accentColor.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable { onSelectParent(cat, false) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${cat.emoji} ${cat.name}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left column: Main Categories
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        items(parentCategories, key = { it.id }) { cat ->
                            val hasSubs = allCategories.any { it.parentId == cat.id }
                            val isSelected = cat.id == activeParent?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable { onSelectParent(cat, hasSubs) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${cat.emoji} ${cat.name}".trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasSubs) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        }
                    }

                    // Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    )

                    // Right column: Sub-Categories
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                    ) {
                        if (activeParent != null) {
                            if (childSubs.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectSub(activeParent, null) }
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Umum (${activeParent.name})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selectedSubCategoryId == null && selectedParentId == activeParent.id) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                                }
                            }
                            items(childSubs, key = { it.id }) { sub ->
                                val isSubSelected = selectedSubCategoryId == sub.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSubSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                                        .clickable { onSelectSub(activeParent, sub) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${sub.emoji} ${sub.name}".trim(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSubSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSubSelected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                            }
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onAddSubCategory(activeParent) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Tambah Sub",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accentColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetGridPickerPanel(
    title: String,
    cards: List<CardWithBalance>,
    selectedCardId: String?,
    accentColor: Color,
    onSelectCard: (CardWithBalance) -> Unit,
    onAddCard: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(270.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onAddCard, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah kartu baru", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup pemilih aset", modifier = Modifier.size(18.dp))
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize()
            ) {
                items(cards, key = { it.card.id }) { cw ->
                    val isSelected = cw.card.id == selectedCardId
                    val cur = CurrencyCode.fromCode(cw.card.currency)
                    val emoji = cardEmoji(CardType.fromName(cw.card.cardType))
                    Column(
                        modifier = Modifier
                            .height(74.dp)
                            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                            .background(if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { onSelectCard(cw) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${cw.card.name} $emoji",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = CurrencyFormatter.formatCompact(cw.currentBalance, cur),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun cardEmoji(cardType: CardType): String = cardType.emoji

private fun evaluateSimpleMath(expr: String): Double {
    if (expr.isBlank()) return 0.0
    return runCatching {
        val cleaned = expr.replace(",", ".").trim()
        var total = 0.0
        var currentNum = StringBuilder()
        var op = '+'
        for (i in cleaned.indices) {
            val ch = cleaned[i]
            if ((ch == '+' || ch == '-') && currentNum.isNotEmpty()) {
                val value = currentNum.toString().toDoubleOrNull() ?: 0.0
                total = if (op == '+') total + value else total - value
                currentNum.clear()
                op = ch
            } else if (ch.isDigit() || ch == '.') {
                currentNum.append(ch)
            }
        }
        if (currentNum.isNotEmpty()) {
            val value = currentNum.toString().toDoubleOrNull() ?: 0.0
            total = if (op == '+') total + value else total - value
        }
        total.coerceAtLeast(0.0)
    }.getOrDefault(0.0)
}

private fun formatEvaluatedExpr(value: Double): String {
    if (value <= 0.0) return ""
    return if (value % 1.0 == 0.0) value.toLong().toString() else String.format(java.util.Locale.US, "%.2f", value)
}
