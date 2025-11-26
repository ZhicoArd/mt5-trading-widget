package com.mt5widget.trading

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL
import java.text.NumberFormat
import java.util.*

class TradingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Update each widget
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        // First widget added
    }

    override fun onDisabled(context: Context) {
        // Last widget removed
    }
}

fun updateAppWidget(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int
) {
    // Fetch data from Firebase
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val data = fetchTradingData()
            
            withContext(Dispatchers.Main) {
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                
                // Update widget views with data
                views.setTextViewText(R.id.balance_text, formatCurrency(data.balance))
                views.setTextViewText(R.id.equity_text, formatCurrency(data.equity))
                views.setTextViewText(R.id.profit_text, formatProfit(data.profit))
                views.setTextViewText(R.id.positions_text, "${data.openPositions} Posisi")
                views.setTextViewText(R.id.timestamp_text, data.timestamp)
                
                // Set profit color
                val profitColor = if (data.profit >= 0) {
                    android.graphics.Color.parseColor("#4CAF50") // Green
                } else {
                    android.graphics.Color.parseColor("#F44336") // Red
                }
                views.setTextColor(R.id.profit_text, profitColor)
                
                // Tell the AppWidgetManager to perform an update
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Show error state
            withContext(Dispatchers.Main) {
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                views.setTextViewText(R.id.balance_text, "Error")
                views.setTextViewText(R.id.equity_text, "Refresh...")
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

suspend fun fetchTradingData(): TradingData {
    return withContext(Dispatchers.IO) {
        val firebaseUrl = "https://mt5-widget-89af9-default-rtdb.asia-southeast1.firebasedatabase.app/trading_data.json"
        val jsonString = URL(firebaseUrl).readText()
        val json = JSONObject(jsonString)
        
        TradingData(
            accountNumber = json.optLong("account_number", 0),
            accountName = json.optString("account_name", ""),
            balance = json.optDouble("balance", 0.0),
            equity = json.optDouble("equity", 0.0),
            profit = json.optDouble("profit", 0.0),
            margin = json.optDouble("margin", 0.0),
            freeMargin = json.optDouble("free_margin", 0.0),
            openPositions = json.optInt("open_positions", 0),
            totalBuyLots = json.optDouble("total_buy_lots", 0.0),
            totalSellLots = json.optDouble("total_sell_lots", 0.0),
            timestamp = json.optString("timestamp", ""),
            leverage = json.optLong("leverage", 0)
        )
    }
}

data class TradingData(
    val accountNumber: Long,
    val accountName: String,
    val balance: Double,
    val equity: Double,
    val profit: Double,
    val margin: Double,
    val freeMargin: Double,
    val openPositions: Int,
    val totalBuyLots: Double,
    val totalSellLots: Double,
    val timestamp: String,
    val leverage: Long
)

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    return format.format(amount)
}

fun formatProfit(profit: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    val sign = if (profit >= 0) "+" else ""
    return "$sign${format.format(profit)}"
}
