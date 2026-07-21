package com.bungaedu.donotbelate.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import com.bungaedu.donotbelate.data.repository.TimerStateRepository
import com.bungaedu.donotbelate.domain.timing.TimerPlan
import com.bungaedu.donotbelate.domain.timing.TimerSchedule
import com.bungaedu.donotbelate.logic.NotificationHelper
import com.bungaedu.donotbelate.logic.TtsManager
import com.bungaedu.donotbelate.utils.reportCrash
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Lógica común a los dos temporizadores (Durante / Hasta).
 *
 * ANTES: DuranteService y HastaService eran casi el mismo código copiado y pegado
 * (arranque del foreground service, actualización de notificación, cleanup...).
 * Esa duplicación fue la causa directa de dos bugs: el canal de notificación
 * definido dos veces con distinta importancia, y `isServiceRunning()` comprobando
 * solo uno de los dos servicios. Con la lógica en un único sitio, ese tipo de bug
 * ya no puede colarse "porque se me olvidó ponerlo también en el otro servicio".
 *
 * Cada subclase solo aporta:
 *  - [buildSchedule]: cómo leer su configuración del repo y construir su [TimerSchedule].
 *  - [setRunning]: cómo persistir su propio flag "isRunning" (son claves distintas en el repo).
 *  - [notificationId]: su id de notificación "en curso" (debe ser el mismo pasado a startForeground).
 */
abstract class BaseTimerService : Service() {

    protected val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var timerJob: Job? = null

    protected val ttsManager: TtsManager by inject()
    protected val repo: TimerStateRepository by inject()

    protected abstract val tag: String
    protected abstract val notificationId: Int

    /** Id de la notificación final. Por defecto, distinto al de la notificación "en curso". */
    protected open val finalNotificationId: Int get() = notificationId + 1

    /** Lee la configuración necesaria del repo (suspend) y construye el schedule. */
    protected abstract suspend fun buildSchedule(): TimerSchedule

    /** Persiste el flag de "servicio corriendo" propio de cada temporizador. */
    protected abstract suspend fun setRunning(isRunning: Boolean)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(tag, "onStartCommand(flags=$flags, startId=$startId, intent=$intent)")

        // Notificación inicial obligatoria (<5s tras arrancar el foreground service)
        NotificationHelper.ensureChannel(this)
        val initial = NotificationHelper.buildForegroundNotification(
            context = this,
            title = "Iniciando…",
            content = "Preparando temporizador"
        )
        startForeground(notificationId, initial)

        serviceScope.launch {
            val schedule = buildSchedule()
            setRunning(true)
            runCountdown(schedule)
        }

        return START_NOT_STICKY
    }

    private fun runCountdown(schedule: TimerSchedule) {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            val plan = schedule.buildPlan(SystemClock.elapsedRealtime())

            if (plan.totalMinutes <= 0) {
                finish(schedule, plan)
                return@launch
            }

            // Aviso y estado inicial
            repo.setMinutosRestantes(plan.totalMinutes)
            speak(schedule.initialSpeech(plan))
            updateNotification(
                schedule.notificationTitle(plan),
                schedule.notificationContent(plan, plan.totalMinutes)
            )

            for (i in (plan.totalMinutes - 1) downTo 0) {
                // Tiempo absoluto (elapsedRealtime) al que debe llegar este tick, no un
                // delay acumulado: así no hay drift aunque el dispositivo entre en Doze
                // o la corrutina se retrase ligeramente.
                val target = plan.endElapsedRealtime - i * 60_000L
                val delayMs = target - SystemClock.elapsedRealtime()
                if (delayMs > 0) delay(delayMs)

                repo.setMinutosRestantes(i)

                if (i > 0) {
                    updateNotification(
                        schedule.notificationTitle(plan),
                        schedule.notificationContent(plan, i)
                    )

                    val transcurridos = plan.totalMinutes - i
                    if (transcurridos % plan.avisarCadaMin == 0) {
                        speak(schedule.intermediateSpeech(plan, i))
                    }
                } else {
                    finish(schedule, plan)
                }
            }
        }
    }

    private suspend fun finish(schedule: TimerSchedule, plan: TimerPlan) {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)

        NotificationHelper.showFinalNotification(
            context = this,
            notificationId = finalNotificationId,
            title = schedule.finalNotificationTitle(plan),
            content = schedule.finalNotificationContent(plan)
        )

        speak(schedule.finalSpeech(plan))
        setRunning(false)
        stopSelf()
    }

    private fun speak(text: String) {
        if (ttsManager.isReady()) {
            ttsManager.speak(text)
        } else {
            reportCrash(tag, "TTS no inicializado todavía: \"$text\"")
        }
    }

    private fun updateNotification(title: String, content: String) {
        NotificationHelper.updateNotification(
            context = this,
            notificationId = notificationId,
            title = title,
            content = content,
            isOngoing = true
        )
    }

    protected fun cleanup() {
        timerJob?.cancel()
        timerJob = null
        NotificationHelper.cancelOngoing(this, notificationId)
        serviceScope.launch {
            setRunning(false)
            repo.setMinutosRestantes(0)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cleanup()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
