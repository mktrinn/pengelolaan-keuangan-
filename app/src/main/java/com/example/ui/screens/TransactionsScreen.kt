package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.model.TransactionType
import com.example.ui.MainUiState
import com.example.ui.components.TransactionRowItem
import com.example.util.CurrencyFormatter
import java.util.Calendar

@Composable
fun TransactionsScreen(
    uiState: MainUiState,
    initialFilterCardId: String? = null,
    onClearCardFilter: () -> Unit = {},
    onShiftMonth: (Int) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenCategoryManager: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var filterBySelectedMonth by remember { mutableStateOf(true) }

    val filtered = remember(
        uiState.transactions,
        searchQuery,
        selectedTypeFilter,
        initialFilterCardId,
        filterBySelectedMonth,
        uiState.selectedYear,
        uiState.selectedMonth
    ) {
        val cal = Calendar.getInstance()
        uiState.transactions.filter { detail ->
            val tx = detail.transaction
            val matchesMonth = if (filterBySelectedMonth) {
                cal.timeInMillis = tx.timestamp
                cal.get(Calendar.YEAR) == uiState.selectedYear &&
                    (cal.get(Calendar.MONTH) + 1) == uiState.selectedMonth
            } else true
            val matchesType = selectedTypeFilter == null || tx.type == selectedTypeFilter?.name
            val matchesCard = initialFilterCardId == null ||
                tx.cardId == initialFilterCardId ||
                tx.targetCardId == initialFilterCardId
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.categoryName.lowercase().contains(q) ||
                tx.subCategoryName.orEmpty().lowercase().contains(q) ||
                tx.note.lowercase().contains(q) ||
                detail.cardName.lowercase().contains(q)

            matchesMonth && matchesType && matchesCard && matchesSearch
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Transaksi",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenCategoryManager,
                    modifier = Modifier.testTag("transactions_category_manager_button")
                ) {
                    Icon(
                        Icons.Rounded.Category,
                        contentDescription = "Kelola kategori & sub-kategori",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 1.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onShiftMonth(-1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
                        }
                        Text(
                            text = if (filterBySelectedMonth) {
                                CurrencyFormatter.formatMonthYear(uiState.selectedYear, uiState.selectedMonth)
                            } else {
                                "Semua Waktu"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(onClick = { onShiftMonth(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan berikutnya")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari judul, kategori, atau kartu...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = !filterBySelectedMonth,
                        onClick = { filterBySelectedMonth = !filterBySelectedMonth },
                        label = { Text(if (filterBySelectedMonth) "Bulan Ini" else "Semua Waktu") }
                    )
                }
                if (initialFilterCardId != null) {
                    val cardName = uiState.cards.firstOrNull { it.card.id == initialFilterCardId }?.card?.name ?: "Kartu"
                    item {
                        FilterChip(
                            selected = true,
                            onClick = onClearCardFilter,
                            label = { Text("Kartu: $cardName ✕") }
                        )
                    }
                }
                item {
                    FilterChip(
                        selected = selectedTypeFilter == null,
                        onClick = { selectedTypeFilter = null },
                        label = { Text("Semua") }
                    )
                }
                items(TransactionType.entries) { t ->
                    FilterChip(
                        selected = selectedTypeFilter == t,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == t) null else t
                        },
                        label = { Text(t.labelId) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_state),
                    contentDescription = "Tidak ada transaksi ditemukan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(130.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.size(14.dp))
                Text(
                    text = "Belum ada transaksi cocok",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Ubah filter bulan/kata kunci atau tekan tombol + untuk mencatat transaksi baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.transaction.id }) { detail ->
                    TransactionRowItem(
                        detail = detail,
                        onClick = { onEditTransaction(detail.transaction) }
                    )
                }
            }
        }
    }
}
