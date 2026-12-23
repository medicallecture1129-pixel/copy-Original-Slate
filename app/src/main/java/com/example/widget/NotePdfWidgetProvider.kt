package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.NotePdfApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotePdfWidgetProvider : AppWidgetProvider() {

    companion object {
        /**
         * Ask the launcher to redraw all Slate widgets now. Without this the
         * widget only refreshed on the 30-minute updatePeriodMillis, so it
         * showed deleted/renamed documents long after they changed.
         */
        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    android.content.ComponentName(context, NotePdfWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                val intent = Intent(context, NotePdfWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NotePdfApp
                val recents = app.repository.recentDocuments.first().take(2)

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_notepdf)

                    val openHomeIntent = Intent(context, MainActivity::class.java)
                    val homePi = PendingIntent.getActivity(
                        context, 10, openHomeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_title, homePi)

                    val newNoteIntent = Intent(context, MainActivity::class.java).apply {
                        action = "com.slate.notepdf.ACTION_NEW_PDF"
                    }
                    val newPi = PendingIntent.getActivity(
                        context, 11, newNoteIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_btn_new, newPi)

                    if (recents.isNotEmpty()) {
                        val d1 = recents[0]
                        views.setTextViewText(R.id.widget_recent_1, d1.name)
                        val i1 = Intent(context, MainActivity::class.java).apply {
                            action = "com.slate.notepdf.ACTION_OPEN_DOC"
                            putExtra("doc_id", d1.id)
                        }
                        views.setOnClickPendingIntent(
                            R.id.widget_recent_1,
                            PendingIntent.getActivity(context, 12, i1, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        )
                    } else {
                        views.setTextViewText(R.id.widget_recent_1, "No recent PDFs yet")
                        views.setOnClickPendingIntent(R.id.widget_recent_1, homePi)
                    }

                    if (recents.size > 1) {
                        val d2 = recents[1]
                        views.setTextViewText(R.id.widget_recent_2, d2.name)
                        val i2 = Intent(context, MainActivity::class.java).apply {
                            action = "com.slate.notepdf.ACTION_OPEN_DOC"
                            putExtra("doc_id", d2.id)
                        }
                        views.setOnClickPendingIntent(
                            R.id.widget_recent_2,
                            PendingIntent.getActivity(context, 13, i2, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        )
                    } else {
                        views.setTextViewText(R.id.widget_recent_2, "")
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
