package com.bungaedu.donotbelate.domain.timing

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val HORA_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Temporizador "avisar cada X minutos hasta las HH:mm".
 *
 * ANTES: HastaService recalculaba `LocalTime.now()` en cada vuelta de un bucle
 * `while` con `delay(60_000)` fijo, lo que acumulaba drift (los avisos se iban
 * desincronizando con el paso del tiempo) y era vulnerable a cambios de hora del
 * sistema. Aquí se resuelve una única vez, al arrancar, cuántos minutos totales
 * faltan hasta el objetivo, y a partir de ahí se convierte en un plan de tiempos
 * absolutos (elapsedRealtime) idéntico en forma al de DuranteSchedule — mismo bucle,
 * mismo cálculo exacto de delay, sin drift.
 *
 * Mejora añadida: si la hora objetivo ya pasó hoy, se asume que es "mañana" en vez
 * de terminar el temporizador instantáneamente (que es lo que hacía el código original).
 */
class HastaSchedule(
    private val avisarCadaMin: Int,
    private val horaObjetivo: LocalTime
) : TimerSchedule {

    private val horaStr = horaObjetivo.format(HORA_FORMATTER)

    override fun buildPlan(nowElapsedRealtime: Long): TimerPlan {
        val ahora = LocalTime.now()
        var minutos = ChronoUnit.MINUTES.between(ahora, horaObjetivo)
        if (minutos <= 0) minutos += 24 * 60 // la hora objetivo ya pasó hoy -> es mañana
        val total = minutos.toInt()

        return TimerPlan(
            totalMinutes = total,
            endElapsedRealtime = nowElapsedRealtime + total * 60_000L,
            avisarCadaMin = avisarCadaMin.coerceAtLeast(1)
        )
    }

    override fun initialSpeech(plan: TimerPlan) =
        "Te avisaré cada ${plan.avisarCadaMin} minutos hasta las $horaStr"

    override fun intermediateSpeech(plan: TimerPlan, minutosRestantes: Int): String {
        val ahora = LocalTime.now()
        val hh = ahora.hour.toString().padStart(2, '0')
        val mm = ahora.minute.toString().padStart(2, '0')
        return "Son las $hh:$mm"
    }

    override fun finalSpeech(plan: TimerPlan) =
        "Ya son las $horaStr, no llegues tarde"

    override fun notificationTitle(plan: TimerPlan) =
        "Avisar cada ${plan.avisarCadaMin} min hasta las $horaStr"

    override fun notificationContent(plan: TimerPlan, minutosRestantes: Int) =
        "Te quedan $minutosRestantes minutos"

    override fun finalNotificationTitle(plan: TimerPlan) = "Hora alcanzada"

    override fun finalNotificationContent(plan: TimerPlan) =
        "Ya son las $horaStr, no llegues tarde"
}
