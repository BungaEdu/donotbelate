package com.bungaedu.donotbelate.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.bungaedu.donotbelate.domain.timing.HastaSchedule
import com.bungaedu.donotbelate.domain.timing.TimerSchedule
import java.time.LocalTime

class HastaService : BaseTimerService() {

    override val tag = TAG
    override val notificationId = 200

    companion object {
        private const val TAG = "*HastaService"

        fun start(context: Context) {
            Log.d(TAG, "Start recibido")
            ContextCompat.startForegroundService(
                context,
                Intent(context, HastaService::class.java)
            )
        }

        fun stop(context: Context) {
            Log.d(TAG, "Stop recibido")
            context.stopService(Intent(context, HastaService::class.java))
        }
    }

    override suspend fun buildSchedule(): TimerSchedule {
        val avisar = repo.getAvisarHasta() ?: 1
        val horaObjetivo = repo.getHoraObjetivo() ?: LocalTime.now().plusMinutes(1)
        Log.d(tag, "Config desde DataStore → avisar=$avisar, horaObjetivo=$horaObjetivo")
        return HastaSchedule(avisarCadaMin = avisar, horaObjetivo = horaObjetivo)
    }

    override suspend fun setRunning(isRunning: Boolean) {
        repo.setIsRunningServiceHasta(isRunning)
    }
}
