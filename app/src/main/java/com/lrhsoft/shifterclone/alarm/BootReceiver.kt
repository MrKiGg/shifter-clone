package com.lrhsoft.shifterclone.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lrhsoft.shifterclone.data.ShiftRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ShiftRepository(context)
                val scheduler = AlarmScheduler(context)
                scheduler.rescheduleAll(repo.notesFlow.first().values)
                // Las alarmas de turno también se pierden al reiniciar.
                val center = repo.selectedCenterFlow.first()
                scheduler.resyncShiftAlarms(
                    center = center,
                    assignments = repo.assignmentsByCenterFlow.first()[center] ?: emptyMap(),
                    shifts = repo.shiftsFlow.first()
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
