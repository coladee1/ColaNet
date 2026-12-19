package fr.coladee1.colanet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.widget.RemoteViews

class ColaWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        val totalMo = (TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()) / 1048576
        val connus = ctx.getSharedPreferences("colanet", Context.MODE_PRIVATE)
            .getStringSet("connus", emptySet())?.size ?: 0
        ids.forEach { id ->
            val vues = RemoteViews(ctx.packageName, R.layout.widget_colanet)
            vues.setTextViewText(R.id.widget_debit, "🥤 ColaNet\n⬇⬆ $totalMo Mo depuis le démarrage")
            vues.setTextViewText(R.id.widget_appareils, "$connus appareil(s) connus · touche pour ouvrir")
            val intent = PendingIntent.getActivity(ctx, 0,
                Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            vues.setOnClickPendingIntent(R.id.widget_racine, intent)
            manager.updateAppWidget(id, vues)
        }
    }
}
