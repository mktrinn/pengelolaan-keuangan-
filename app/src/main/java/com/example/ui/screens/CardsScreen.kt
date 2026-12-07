package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CardEntity
import com.example.model.CardType
import com.example.model.CurrencyCode
import com.example.ui.MainUiState
import com.example.ui.components.AssetVisibilityBottomSheet
import com.example.ui.components.BankCardVisual
import com.example.ui.components.SelectivePhotoBackground
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTextSmall
import com.example.util.CurrencyFormatter
import java.io.File

@Composable
fun CardsScreen(
    uiState: MainUiState,
    onAddCardClick: (CardType?) -> Unit,
    onEditCardClick: (CardEntity) -> Unit,
    onViewCardTransactions: (String) -> Unit,
    onToggleCardHidden: (String, Boolean) -> Unit = { _, _ -> },
    onToggleTypeHidden: (CardType, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedTypeFilter by remember { mutableStateOf<CardType?>(null) }
    var showHiddenItems by remember { mutableStateOf(true) }
    var showVisibilitySheet by remember { mutableStateOf(false) }

    val hiddenCount = uiState.cards.count { cw ->
        cw.card.isHidden || CardType.fromName(cw.card.cardType) in uiState.hiddenCardTypes
    }

    val displayedCards = remember(uiState.cards, uiState.hiddenCardTypes, selectedTypeFilter, showHiddenItems) {
        uiState.cards.filter { cw ->
            val type = CardType.fromName(cw.card.cardType)
            val isHidden = cw.card.isHidden || type in uiState.hiddenCardTypes
            val passHidden = showHiddenItems || !isHidden
            val passType = selectedTypeFilter == null || type == selectedTypeFilter
            passHidden && passType
        }
    }

    SelectivePhotoBackground(
        customization = uiState.backgroundCustomization,
        enabledForSection = uiState.backgroundCustomization.applyOnCardsPage,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aset, Kartu & Dompet",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Bank, e-wallet, saham, crypto, merchant, tunai & koin",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onAddCardClick(selectedTypeFilter) },
                            modifier = Modifier.testTag("add_card_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Aset")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showVisibilitySheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_asset_visibility_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Atur Tampilan Aset")
                        }
                        FilterChip(
                            selected = showHiddenItems,
                            onClick = { showHiddenItems = !showHiddenItems },
                            label = { Text("Tersembunyi ($hiddenCount)") },
                            modifier = Modifier.testTag("toggle_show_hidden_chip")
                        )
                    }

                    LazyRow(
                        modifier = Modifier.testTag("asset_type_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == null,
                                onClick = { selectedTypeFilter = null },
                                label = { Text("Semua (${uiState.cards.size})") }
                            )
                        }
                        items(CardType.entries) { type ->
                            val count = uiState.cards.count { CardType.fromName(it.card.cardType) == type }
                            FilterChip(
                                selected = selectedTypeFilter == type,
                                onClick = {
                                    selectedTypeFilter = if (selectedTypeFilter == type) null else type
                                },
                                label = { Text("${type.emoji} ${type.labelId} ($count)") },
                                modifier = Modifier.testTag("filter_asset_type_${type.name}")
                            )
                        }
                    }
                }
            }

            if (displayedCards.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Belum ada aset untuk filter ini",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tambahkan aset baru atau tampilkan kembali jenis aset yang disembunyikan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = { onAddCardClick(selectedTypeFilter) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Tambah ${selectedTypeFilter?.labelId ?: "Aset"}")
                            }
                        }
                    }
                }
            } else {
                items(displayedCards, key = { it.card.id }) { cw ->
                    val type = CardType.fromName(cw.card.cardType)
                    val cur = CurrencyCode.fromCode(cw.card.currency)
                    val isTypeHidden = type in uiState.hiddenCardTypes
                    val isItemHidden = cw.card.isHidden || isTypeHidden

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BankCardVisual(
                                name = cw.card.name,
                                bankName = cw.card.bankName,
                                lastFourDigits = cw.card.lastFourDigits,
                                cardType = type,
                                currency = cur,
                                balance = cw.currentBalance,
                                gradientPresetId = cw.card.gradientPresetId,
                                customImageModel = cw.card.customImagePath?.let { File(it) },
                                isHidden = isItemHidden,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onEditCardClick(cw.card) }
                            )

                            if (isItemHidden) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isTypeHidden) {
                                            "Jenis ${type.labelId} sedang disembunyikan dari beranda & catat transaksi."
                                        } else {
                                            "Aset ini disembunyikan dari beranda & catat transaksi."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Total Masuk",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(cw.totalIncome, cur),
                                        style = MoneyTextSmall,
                                        color = IncomeEmerald
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total Keluar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(cw.totalExpense, cur),
                                        style = MoneyTextSmall,
                                        color = ExpenseRose
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onEditCardClick(cw.card) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Foto & Info")
                                }
                                OutlinedButton(
                                    onClick = { onViewCardTransactions(cw.card.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mutasi (${cw.transactionCount})")
                                }
                                IconButton(
                                    onClick = { onToggleCardHidden(cw.card.id, !cw.card.isHidden) },
                                    modifier = Modifier.testTag("toggle_hide_card_${cw.card.id}")
                                ) {
                                    Icon(
                                        imageVector = if (cw.card.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (cw.card.isHidden) "Tampilkan aset" else "Sembunyikan aset",
                                        tint = if (cw.card.isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVisibilitySheet) {
        AssetVisibilityBottomSheet(
            cards = uiState.cards,
            hiddenCardTypes = uiState.hiddenCardTypes,
            onToggleTypeHidden = onToggleTypeHidden,
            onToggleCardHidden = onToggleCardHidden,
            onQuickAddOfType = { type -> onAddCardClick(type) },
            onDismiss = { showVisibilitySheet = false }
        )
    }
}

