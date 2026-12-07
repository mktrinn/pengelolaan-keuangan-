package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CurrencyCode
import com.example.ui.MainUiState
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.MonthlyBarChart
import com.example.ui.components.SelectivePhotoBackground
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTextMedium
import com.example.ui.theme.MoneyTextSmall
import com.example.util.CurrencyFormatter
import com.example.util.DefaultCategories
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: MainUiState,
    onShiftMonth: (Int) -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    modifier: Modifier = Modifier
) {
    val analytics = uiState.analytics
    val currency = uiState.analyticsCurrency

    SelectivePhotoBackground(
        customization = uiState.backgroundCustomization,
        enabledForSection = uiState.backgroundCustomization.applyOnAnalyticsPage,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Grafik Analisis",
                    style = MaterialTheme.typography.headlineSmall
                )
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
                            text = CurrencyFormatter.formatMonthYear(uiState.selectedYear, uiState.selectedMonth),
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(onClick = { onShiftMonth(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan berikutnya")
                        }
                    }
                }
            }
        }

        // Currency Filter Chips for Multi-Currency Analytics
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CurrencyCode.entries) { cur ->
                    FilterChip(
                        selected = currency == cur,
                        onClick = { onSelectCurrency(cur) },
                        label = { Text("${cur.code} (${cur.symbol})") }
                    )
                }
            }
        }

        if (analytics != null) {
            // KPI Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiCard(
                            title = "Pemasukan",
                            value = CurrencyFormatter.format(analytics.totalIncome, currency),
                            valueColor = IncomeEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiCard(
                            title = "Pengeluaran",
                            value = CurrencyFormatter.format(analytics.totalExpense, currency),
                            valueColor = ExpenseRose,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiCard(
                            title = "Arus Kas Bersih",
                            value = CurrencyFormatter.format(analytics.netCashFlow, currency, showSign = true),
                            valueColor = if (analytics.netCashFlow >= 0) IncomeEmerald else ExpenseRose,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiCard(
                            title = "Rata-rata / Hari",
                            value = CurrencyFormatter.format(analytics.dailyAverageExpense, currency),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 6-Month Cashflow Bar Chart
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tren 6 Bulan Terakhir",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ketuk batang bulan untuk melihat detail pemasukan & pengeluaran",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MonthlyBarChart(
                            points = analytics.sixMonthTrend,
                            currency = currency
                        )
                    }
                }
            }

            // Category Donut Breakdown
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Distribusi Pengeluaran per Kategori",
                            style = MaterialTheme.typography.titleMedium
                        )
                        CategoryDonutChart(
                            breakdowns = analytics.categoryBreakdowns,
                            totalExpense = analytics.totalExpense,
                            currency = currency
                        )

                        if (analytics.categoryBreakdowns.isEmpty()) {
                            Text(
                                text = "Belum ada pengeluaran tercatat di bulan ini untuk mata uang ${currency.code}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            analytics.categoryBreakdowns.forEach { cat ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            color = Color(cat.colorHex).copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = DefaultCategories.iconForKey(cat.iconKey),
                                                    contentDescription = cat.categoryName,
                                                    tint = Color(cat.colorHex),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cat.categoryName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${cat.transactionCount} transaksi • ${(cat.percentage * 100f).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = CurrencyFormatter.format(cat.amount, currency),
                                            style = MoneyTextSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { cat.percentage.coerceIn(0f, 1f) },
                                        color = Color(cat.colorHex),
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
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
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MoneyTextMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
        }
    }
}
