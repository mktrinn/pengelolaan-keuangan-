package com.example.util

import com.example.model.CurrencyCode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val idLocale = Locale("id", "ID")

    fun format(amount: Double, currency: CurrencyCode, showSign: Boolean = false): String {
        val symbols = DecimalFormatSymbols(idLocale).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val pattern = if (currency.fractionDigits == 0) "#,##0" else "#,##0.00"
        val formatter = DecimalFormat(pattern, symbols)
        val absFormatted = formatter.format(abs(amount))
        val prefix = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        return "$prefix${currency.symbol} $absFormatted"
    }

    fun formatCompact(amount: Double, currency: CurrencyCode): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000 -> String.format(idLocale, "%s%.1fM", sign, absVal / 1_000_000_000.0)
            absVal >= 1_000_000 -> String.format(idLocale, "%s%.1fJt", sign, absVal / 1_000_000.0)
            absVal >= 1_000 -> String.format(idLocale, "%s%.0fRb", sign, absVal / 1_000.0)
            else -> "${sign}${currency.symbol}${absVal.toInt()}"
        }
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
        return sdf.format(Date(millis))
    }

    fun formatShortDateWithDay(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yy (EEE)", idLocale)
        return sdf.format(Date(millis))
    }

    fun formatTime24(millis: Long): String {
        val sdf = SimpleDateFormat("HH.mm", idLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
        return sdf.format(Date(millis))
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = SimpleDateFormat("MMMM yyyy", idLocale)
        return sdf.format(cal.time).replaceFirstChar { it.uppercase(idLocale) }
    }

    fun formatShortMonth(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = SimpleDateFormat("MMM", idLocale)
        return sdf.format(cal.time).replaceFirstChar { it.uppercase(idLocale) }
    }
}
