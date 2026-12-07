package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesDataStore
import com.example.data.local.SakuKuDatabase
import com.example.model.CardType
import com.example.model.CurrencyCode
import com.example.model.LOCAL_GUEST_USER_ID
import com.example.model.TransactionType
import com.example.util.CurrencyFormatter
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class SakuKuWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetsAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SakuKuWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgetsAsync(context, manager, ids)
            }
        }
    }

    private fun updateWidgetsAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(context)
                }
                val userId = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                    ?: LOCAL_GUEST_USER_ID

                val prefs = PreferencesDataStore(context.applicationContext)
                val defaultCurrency = prefs.defaultCurrencyFlow.first()
                val hiddenTypes = prefs.hiddenCardTypesFlow.first()

                val db = SakuKuDatabase.getInstance(context.applicationContext)
                val allCards = db.cardDao().getActiveCards(userId)
                val visibleCards = allCards.filter { card ->
                    !card.isHidden && CardType.fromName(card.cardType) !in hiddenTypes
                }
                val allTxs = db.transactionDao().getActiveTransactions(userId)

                val visibleCurrencyCards = visibleCards.filter {
                    CurrencyCode.fromCode(it.currency) == defaultCurrency
                }

                var totalBalance = 0.0
                visibleCurrencyCards.forEach { card ->
                    var cardNet = card.initialBalance
                    allTxs.forEach { tx ->
                        when (TransactionType.fromName(tx.type)) {
                            TransactionType.INCOME -> if (tx.cardId == card.id) cardNet += tx.amount
                            TransactionType.EXPENSE -> if (tx.cardId == card.id) cardNet -= tx.amount
                            TransactionType.TRANSFER -> {
                                if (tx.cardId == card.id) cardNet -= (tx.amount + tx.feeAmount)
                                if (tx.targetCardId == card.id) cardNet += tx.amount
                            }
                        }
                    }
                    totalBalance += cardNet
                }

                val nowCal = Calendar.getInstance()
                val curYear = nowCal.get(Calendar.YEAR)
                val curMonth = nowCal.get(Calendar.MONTH) + 1
                var monthIncome = 0.0
                var monthExpense = 0.0
                val txCal = Calendar.getInstance()
                allTxs.forEach { tx ->
                    if (tx.currency == defaultCurrency.code) {
                        txCal.timeInMillis = tx.timestamp
                        if (txCal.get(Calendar.YEAR) == curYear && (txCal.get(Calendar.MONTH) + 1) == curMonth) {
                            when (TransactionType.fromName(tx.type)) {
                                TransactionType.INCOME -> monthIncome += tx.amount
                                TransactionType.EXPENSE -> monthExpense += tx.amount
                                TransactionType.TRANSFER -> Unit
                            }
                        }
                    }
                }

                val subtitle = "${CurrencyFormatter.formatShortMonth(curYear, curMonth)} • ${visibleCards.size} aset"
                val views = buildRemoteViews(
                    context = context,
                    balanceText = CurrencyFormatter.format(totalBalance, defaultCurrency),
                    incomeText = "↓ Masuk: ${CurrencyFormatter.formatCompact(monthIncome, defaultCurrency)}",
                    expenseText = "↑ Keluar: ${CurrencyFormatter.formatCompact(monthExpense, defaultCurrency)}",
                    subtitleText = subtitle
                )
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, views)
                }
            } catch (_: Throwable) {
                val fallback = buildRemoteViews(
                    context = context,
                    balanceText = CurrencyFormatter.format(0.0, CurrencyCode.IDR),
                    incomeText = "↓ Masuk: Rp0",
                    expenseText = "↑ Keluar: Rp0",
                    subtitleText = "Ketuk untuk membuka"
                )
                appWidgetIds.forEach { id ->
                    runCatching { appWidgetManager.updateAppWidget(id, fallback) }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(
        context: Context,
        balanceText: String,
        incomeText: String,
        expenseText: String,
        subtitleText: String
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_sakuku)
        views.setTextViewText(R.id.widget_balance_text, balanceText)
        views.setTextViewText(R.id.widget_income_text, incomeText)
        views.setTextViewText(R.id.widget_expense_text, expenseText)
        views.setTextViewText(R.id.widget_subtitle_text, subtitleText)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.ACTION_OPEN_HOME"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

        val quickExpenseIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.ACTION_QUICK_EXPENSE"
            putExtra(EXTRA_QUICK_ACTION, TransactionType.EXPENSE.name)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val quickExpensePending = PendingIntent.getActivity(
            context,
            101,
            quickExpenseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_expense, quickExpensePending)

        val quickIncomeIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.ACTION_QUICK_INCOME"
            putExtra(EXTRA_QUICK_ACTION, TransactionType.INCOME.name)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val quickIncomePending = PendingIntent.getActivity(
            context,
            102,
            quickIncomeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_income, quickIncomePending)

        val refreshIntent = Intent(context, SakuKuWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGET
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            103,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)

        return views
    }

    companion object {
        const val EXTRA_QUICK_ACTION = "com.example.EXTRA_QUICK_ACTION"
        const val ACTION_REFRESH_WIDGET = "com.example.ACTION_REFRESH_WIDGET"

        fun refreshAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, SakuKuWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, SakuKuWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, SakuKuWidgetProvider::class.java)
            return runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }
    }
}
