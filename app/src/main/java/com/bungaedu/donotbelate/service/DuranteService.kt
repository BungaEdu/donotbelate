package com.bungaedu.donotbelate.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.bungaedu.donotbelate.domain.timing.DuranteSchedule
import com.bungaedu.donotbelate.domain.timing.TimerSchedule

class DuranteService : BaseTimerService() {

    override val tag = TAG
    override val notificationId = 100

    companion object {
        private const val TAG = "*DuranteService"

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, DuranteService::class.java)
            )
        }

        fun stop(context: Context) {
            Log.d(TAG, "Envío señal de stop")
            context.stopService(Intent(context, DuranteService::class.java))
        }
    }

    override suspend fun buildSchedule(): TimerSchedule {
        val avisar = repo.getAvisarDurante() ?: 1
        val durante = repo.getDurante() ?: 1
        Log.d(tag, "Config desde DataStore → avisar=$avisar, durante=$durante")
        return DuranteSchedule(avisarCadaMin = avisar, duranteMin = durante)
    }

    override suspend fun setRunning(isRunning: Boolean) {
        repo.setIsRunningServiceDurante(isRunning)
    }
}
