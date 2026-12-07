package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CurrencyCode
import com.example.model.TransactionType
import com.example.model.TransactionWithDetails
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTextMedium
import com.example.ui.theme.TransferAmber
import com.example.util.CurrencyFormatter
import com.example.util.DefaultCategories

@Composable
fun TransactionRowItem(
    detail: TransactionWithDetails,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tx = detail.transaction
    val type = TransactionType.fromName(tx.type)
    val cur = CurrencyCode.fromCode(tx.currency)

    val accentColor = when (type) {
        TransactionType.INCOME -> IncomeEmerald
        TransactionType.EXPENSE -> ExpenseRose
        TransactionType.TRANSFER -> TransferAmber
    }
    val amountPrefix = when (type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.TRANSFER -> ""
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("transaction_item_${tx.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color(detail.categoryColorHex).copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (detail.categoryEmoji.isNotBlank() && type != TransactionType.TRANSFER) {
                        Text(
                            text = detail.categoryEmoji,
                            fontSize = 20.sp
                        )
                    } else {
                        Icon(
                            imageVector = if (type == TransactionType.TRANSFER) {
                                Icons.Rounded.SwapHoriz
                            } else {
                                DefaultCategories.iconForKey(detail.categoryIconKey)
                            },
                            contentDescription = tx.categoryName,
                            tint = if (type == TransactionType.TRANSFER) TransferAmber else Color(detail.categoryColorHex),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (type == TransactionType.TRANSFER) {
                        append("Transfer")
                    } else {
                        append(tx.categoryName)
                        if (!tx.subCategoryName.isNullOrBlank()) {
                            append(" / ")
                            append(tx.subCategoryName)
                        }
                    }
                    append(" • ")
                    append(detail.cardName)
                    if (type == TransactionType.TRANSFER && detail.targetCardName != null) {
                        append(" → ")
                        append(detail.targetCardName)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$amountPrefix${CurrencyFormatter.format(tx.amount, cur)}",
                    style = MoneyTextMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor
                )
                Text(
                    text = CurrencyFormatter.formatDate(tx.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
