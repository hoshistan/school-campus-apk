package com.schoolcampus.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.schoolcampus.app.ACTION_REFRESH") {
            updateAllWidgets(context)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        private fun updateSingleWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_campus)
            val prefs = context.getSharedPreferences("campus_widget_prefs", Context.MODE_PRIVATE)
            val rawJson = prefs.getString("widget_json", null)

            // Открытие приложения по нажатию на виджет
            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            // Кнопка обновления на виджете
            val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = "com.schoolcampus.app.ACTION_REFRESH"
            }
            val refreshPending = PendingIntent.getBroadcast(
                context, 1, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPending)

            val rowIds = intArrayOf(R.id.row_1, R.id.row_2, R.id.row_3, R.id.row_4, R.id.row_5)
            val barIds = intArrayOf(R.id.bar_1, R.id.bar_2, R.id.bar_3, R.id.bar_4, R.id.bar_5)
            val metaIds = intArrayOf(R.id.meta_1, R.id.meta_2, R.id.meta_3, R.id.meta_4, R.id.meta_5)
            val subjIds = intArrayOf(R.id.subj_1, R.id.subj_2, R.id.subj_3, R.id.subj_4, R.id.subj_5)

            if (rawJson.isNullOrEmpty()) {
                views.setTextViewText(R.id.tv_header_date, "Школьный Кампус")
                views.setTextViewText(R.id.tv_section, "Сегодня")
                views.setTextViewText(R.id.tv_ddmm, "")
                views.setViewVisibility(R.id.tv_empty, View.VISIBLE)
                views.setTextViewText(R.id.tv_empty, "Открой приложение, чтобы загрузить уроки ✨")
                for (r in rowIds) views.setViewVisibility(r, View.GONE)
                manager.updateAppWidget(widgetId, views)
                return
            }

            try {
                val obj = JSONObject(rawJson)
                val isDark = obj.optBoolean("isDark", false)
                val barHex = obj.optString("barColor", "#4A5CE8")
                val barColor = try { Color.parseColor(barHex) } catch (e: Exception) { Color.parseColor("#4A5CE8") }

                val primaryText = if (isDark) Color.WHITE else Color.parseColor("#1A1C24")
                val mutedText = if (isDark) Color.parseColor("#9CA3AF") else Color.parseColor("#8E93A2")

                views.setInt(
                    R.id.widget_root,
                    "setBackgroundResource",
                    if (isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
                )

                views.setTextViewText(R.id.tv_header_date, obj.optString("headerDate", ""))
                views.setTextColor(R.id.tv_header_date, primaryText)
                views.setTextColor(R.id.tv_subtitle, mutedText)

                views.setTextViewText(R.id.tv_section, obj.optString("sectionLabel", "Сегодня"))
                views.setTextColor(R.id.tv_section, primaryText)

                views.setTextViewText(R.id.tv_ddmm, obj.optString("ddmm", ""))
                views.setTextColor(R.id.tv_ddmm, mutedText)

                val lessons = obj.optJSONArray("lessons")
                val count = minOf(lessons?.length() ?: 0, 5)

                if (count == 0) {
                    views.setViewVisibility(R.id.tv_empty, View.VISIBLE)
                    views.setTextViewText(R.id.tv_empty, "Уроков нет — можно отдыхать ✨")
                    views.setTextColor(R.id.tv_empty, mutedText)
                    for (r in rowIds) views.setViewVisibility(r, View.GONE)
                } else {
                    views.setViewVisibility(R.id.tv_empty, View.GONE)
                    for (i in 0 until 5) {
                        if (i < count) {
                            val item = lessons!!.getJSONObject(i)
                            val num = item.optInt("number", i + 1)
                            val time = item.optString("time", "")
                            val room = item.optString("room", "")
                            val subj = item.optString("subject", "")

                            val metaLine = if (room.isNotEmpty()) "$num. $time / $room" else "$num. $time"
                            views.setViewVisibility(rowIds[i], View.VISIBLE)
                            views.setInt(barIds[i], "setBackgroundColor", barColor)
                            views.setTextViewText(metaIds[i], metaLine)
                            views.setTextColor(metaIds[i], mutedText)
                            views.setTextViewText(subjIds[i], subj)
                            views.setTextColor(subjIds[i], primaryText)
                        } else {
                            views.setViewVisibility(rowIds[i], View.GONE)
                        }
                    }
                }
            } catch (e: Exception) {
                views.setTextViewText(R.id.tv_empty, "Нажмите, чтобы обновить")
            }

            manager.updateAppWidget(widgetId, views)
        }
    }
}
