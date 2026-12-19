package com.smartplay.pronext.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.smartplay.pronext.MainActivity
import com.smartplay.pronext.R
import com.smartplay.pronext.SmartPlayApp
import com.smartplay.pronext.bluetooth.ConnectionState
import com.smartplay.pronext.data.MarutiCatalog
import com.smartplay.pronext.data.TelemetryJsonParser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmartPlayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildRemoteViews(context))
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, SmartPlayWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    val views = buildRemoteViews(context)
                    for (id in ids) {
                        manager.updateAppWidget(id, views)
                    }
                }
            }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_smartplay)
            val app = context.applicationContext as? SmartPlayApp
            val snap = app?.repository?.snapshot?.value
            val profile = app?.repository?.profile?.value
            val conn = app?.smartPlayManager?.connectionStatus?.value

            val title = if (snap != null && profile != null) {
                val selection = MarutiCatalog.resolve(snap, profile)
                profile.carDisplayName.ifBlank { selection.displayTitle }
            } else {
                "SmartPlay Pro Next"
            }

            val connText = when (conn?.state) {
                ConnectionState.CONNECTED -> "Connected"
                ConnectionState.LISTENING -> "Listening"
                ConnectionState.ERROR -> "BT Off"
                else -> "Parked"
            }

            val t = snap?.telemetry
            views.setTextViewText(R.id.widget_car_title, title)
            views.setTextViewText(R.id.widget_conn_status, connText)
            views.setTextViewText(R.id.widget_range, "${t?.drivingRange ?: "--"} ${t?.drivingRangeUnit ?: "km"}")
            views.setTextViewText(R.id.widget_avg_eff, "${t?.avgEfficiency ?: "--"} ${t?.efficiencyUnit ?: "km/L"}")
            views.setTextViewText(R.id.widget_eco, "${t?.ecoScore ?: "--"}")

            val tpmsText = if (snap != null && profile != null) {
                val hasTpms = profile.tpmsDisplayMode != "hide" && (
                    profile.tpmsDisplayMode == "show" ||
                        listOf(
                            snap.telemetry.tpms.frontLeft,
                            snap.telemetry.tpms.frontRight,
                            snap.telemetry.tpms.rearLeft,
                            snap.telemetry.tpms.rearRight
                        ).any { TelemetryJsonParser.hasValidTpmsPressure(it) }
                    )
                if (hasTpms) "TPMS FL ${snap.telemetry.tpms.frontLeft} • FR ${snap.telemetry.tpms.frontRight}"
                else "No TPMS"
            } else {
                ""
            }

            val syncText = if (snap != null && snap.lastSyncedAtMs > 0L) {
                "Sync " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snap.lastSyncedAtMs))
            } else {
                "Not synced yet"
            }

            views.setTextViewText(
                R.id.widget_footer,
                listOf(syncText, tpmsText).filter { it.isNotBlank() }.joinToString(" • ")
            )

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            return views
        }
    }
}
