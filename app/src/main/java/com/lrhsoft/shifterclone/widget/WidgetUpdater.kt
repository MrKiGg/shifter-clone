package com.lrhsoft.shifterclone.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Actualiza todos los widgets de la app tras cambiar turnos/asignaciones.
 *
 * Doble vía, porque en dispositivo real updateAll solo no bastó para que
 * el widget se repintara al pintar:
 * 1. Broadcast explícito APPWIDGET_UPDATE a cada receiver con los ids
 *    que el sistema tiene colocados (AppWidgetManager es la verdad).
 * 2. updateAll de Glance por widget, cada uno aislado: si uno falla,
 *    los demás se actualizan igual (antes un único try/catch los
 *    encadenaba y el primer fallo dejaba al resto sin refrescar).
 *
 * provideGlance lee siempre fresco de DataStore, sin estado cacheado.
 */
object WidgetUpdater {

    private const val TAG = "TxandakaWidgets"

    private val receivers = listOf(
        MonthCalendarWidgetReceiver::class.java,
        TodayWidgetReceiver::class.java,
        WeekWidgetReceiver::class.java
    )

    private fun widgets(): List<GlanceAppWidget> = listOf(
        MonthCalendarWidget(),
        TodayWidget(),
        WeekWidget()
    )

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val manager = AppWidgetManager.getInstance(appContext)
            receivers.forEach { receiver ->
                try {
                    val ids = manager.getAppWidgetIds(ComponentName(appContext, receiver))
                    if (ids.isNotEmpty()) {
                        appContext.sendBroadcast(
                            Intent(appContext, receiver).apply {
                                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                            }
                        )
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Broadcast de actualización falló para ${receiver.simpleName}", e)
                }
            }
            widgets().forEach { widget ->
                try {
                    widget.updateAll(appContext)
                } catch (e: Exception) {
                    // Sin widgets de este tipo colocados puede fallar de
                    // forma benigna; que no arrastre a los demás.
                    Log.w(TAG, "updateAll falló para ${widget.javaClass.simpleName}", e)
                }
            }
        }
    }
}
