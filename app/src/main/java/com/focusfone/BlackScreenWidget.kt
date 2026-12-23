package com.focusfone

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast

class BlackScreenWidget : AppWidgetProvider() {
    private val activate = "com.focusfone.BLACK_SCREEN"

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val intent = Intent(context, BlackScreenWidget::class.java).setAction(activate)
        val click = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val views = RemoteViews(context.packageName, R.layout.black_screen_widget)
        views.setOnClickPendingIntent(R.id.start_black_screen, click)
        manager.updateAppWidget(ids, views)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != activate) return super.onReceive(context, intent)
        if (BlockerService.connected?.showBlackScreen() != true) {
            Toast.makeText(context, "Enable Focus Fone and save a volume pattern first.", Toast.LENGTH_SHORT).show()
        }
    }
}
