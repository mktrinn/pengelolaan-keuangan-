package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CardEntity
import com.example.data.local.TransactionEntity
import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CurrencyCode
import com.example.ui.MainUiState
import com.example.ui.RemoteSyncUiState
import com.example.ui.components.BankCardVisual
import com.example.ui.components.SelectivePhotoBackground
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTextLarge
import com.example.ui.theme.MoneyTextMedium
import com.example.util.CurrencyFormatter
import java.io.File

@Composable
fun OverviewScreen(
    uiState: MainUiState,
    remoteSyncState: RemoteSyncUiState,
    userDisplayName: String,
    onSyncNow: () -> Unit,
    onAddCardClick: () -> Unit,
    onEditCardClick: (CardEntity) -> Unit,
    onViewAllCards: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onQuickAddTransaction: () -> Unit,
    onOpenThemeSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val defaultCur = uiState.defaultCurrency
    val visibleCards = uiState.visibleCards
    val hiddenAssetCount = (uiState.cards.size - visibleCards.size).coerceAtLeast(0)
    val balancesByCurrency = visibleCards
        .groupBy { CurrencyCode.fromCode(it.card.currency) }
        .mapValues { (_, list) -> list.sumOf { it.currentBalance } }
    val primaryBalance = balancesByCurrency[defaultCur] ?: 0.0

    val monthIncome = uiState.analytics?.totalIncome ?: 0.0
    val monthExpense = uiState.analytics?.totalExpense ?: 0.0

    val bgCustom = uiState.backgroundCustomization
    val headerBgFile = remember(bgCustom.photoPath, bgCustom.applyOnOverviewHeader) {
        bgCustom.photoPath
            ?.takeIf { bgCustom.applyOnOverviewHeader && it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() }
    }

    SelectivePhotoBackground(
        customization = bgCustom,
        enabledForSection = bgCustom.applyOnOverviewPage,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Greeting & Sync Status Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo, ${userDisplayName.ifBlank { "Sahabat SakuKu" }}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = CurrencyFormatter.formatMonthYear(uiState.selectedYear, uiState.selectedMonth),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = onOpenThemeSettings,
                            modifier = Modifier.testTag("overview_theme_button")
                        ) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = "Tema & Latar Kustom",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = onSyncNow,
                            modifier = Modifier.testTag("overview_sync_button")
                        ) {
                            when (remoteSyncState) {
                                RemoteSyncUiState.Syncing -> CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                RemoteSyncUiState.LocalOnly -> Icon(
                                    Icons.Rounded.CloudOff,
                                    contentDescription = "Mode Lokal — Ketuk Cadangan untuk masuk Google",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                is RemoteSyncUiState.Error -> Icon(
                                    Icons.Rounded.CloudOff,
                                    contentDescription = "Sinkronisasi cloud tertunda",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                is RemoteSyncUiState.Active -> Icon(
                                    Icons.Rounded.CloudDone,
                                    contentDescription = "Cloud tersinkron",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                RemoteSyncUiState.Idle -> Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = "Sinkronkan ke cloud",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Consolidated Balance Hero Card (optionally backed by user's custom header photo)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (headerBgFile != null) {
                        AsyncImage(
                            model = headerBgFile,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.42f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                        )
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Total Saldo (${defaultCur.code})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Text(
                            text = CurrencyFormatter.format(primaryBalance, defaultCur),
                            style = MoneyTextLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        val otherCurrencies = balancesByCurrency.filterKeys { it != defaultCur }
                        if (otherCurrencies.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(otherCurrencies.entries.toList()) { (cur, amt) ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = CurrencyFormatter.format(amt, cur),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryPill(
                                label = "Pemasukan Bulan Ini",
                                value = CurrencyFormatter.format(monthIncome, defaultCur),
                                isIncome = true,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryPill(
                                label = "Pengeluaran Bulan Ini",
                                value = CurrencyFormatter.format(monthExpense, defaultCur),
                                isIncome = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // My Bank Cards Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aset Saya (${visibleCards.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (hiddenAssetCount > 0) {
                            Text(
                                text = "$hiddenAssetCount aset disembunyikan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        TextButton(onClick = onAddCardClick) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Aset")
                        }
                        TextButton(onClick = onViewAllCards) {
                            Text("Semua")
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visibleCards, key = { it.card.id }) { cw ->
                        BankCardVisual(
                            name = cw.card.name,
                            bankName = cw.card.bankName,
                            lastFourDigits = cw.card.lastFourDigits,
                            cardType = CardType.fromName(cw.card.cardType),
                            currency = CurrencyCode.fromCode(cw.card.currency),
                            balance = cw.currentBalance,
                            gradientPresetId = cw.card.gradientPresetId,
                            customImageModel = cw.card.customImagePath?.let { File(it) },
                            modifier = Modifier.width(292.dp),
                            onClick = { onEditCardClick(cw.card) }
                        )
                    }
                }
            }
        }

        // Recent Transactions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaksi Terbaru",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onViewAllTransactions) {
                    Text("Lihat Semua")
                }
            }
        }

        if (uiState.transactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_state),
                            contentDescription = "Belum ada transaksi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Text(
                            text = "Belum Ada Transaksi",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Catat pemasukan atau pengeluaran pertama Anda untuk melihat saldo kartu dan grafik bulanan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onQuickAddTransaction) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Catat Transaksi")
                        }
                    }
                }
            }
        } else {
            items(uiState.transactions.take(8), key = { it.transaction.id }) { detail ->
                TransactionRowItem(
                    detail = detail,
                    onClick = { onEditTransaction(detail.transaction) }
                )
            }
        }
    }
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = if (isIncome) IncomeEmerald else ExpenseRose,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MoneyTextMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isIncome) IncomeEmerald else ExpenseRose,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
