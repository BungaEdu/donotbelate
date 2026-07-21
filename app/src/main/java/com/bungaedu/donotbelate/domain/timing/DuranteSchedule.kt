package com.bungaedu.donotbelate.domain.timing

/**
 * Temporizador "avisar cada X minutos, durante Y minutos".
 * Ya usaba tiempos absolutos en el DuranteService original; aquí se extrae tal cual,
 * solo desacoplada de Android/Service para poder testearla.
 */
class DuranteSchedule(
    private val avisarCadaMin: Int,
    private val duranteMin: Int
) : TimerSchedule {

    override fun buildPlan(nowElapsedRealtime: Long): TimerPlan {
        val total = duranteMin.coerceAtLeast(0)
        return TimerPlan(
            totalMinutes = total,
            endElapsedRealtime = nowElapsedRealtime + total * 60_000L,
            avisarCadaMin = avisarCadaMin.coerceAtLeast(1)
        )
    }

    override fun initialSpeech(plan: TimerPlan) =
        "Te quedan ${plan.totalMinutes} minutos"

    override fun intermediateSpeech(plan: TimerPlan, minutosRestantes: Int) =
        "Te quedan $minutosRestantes minutos"

    override fun finalSpeech(plan: TimerPlan) =
        "Se ha acabado el tiempo, no llegues tarde"

    override fun notificationTitle(plan: TimerPlan) =
        "Avisar cada ${plan.avisarCadaMin} min durante ${plan.totalMinutes} min"

    override fun notificationContent(plan: TimerPlan, minutosRestantes: Int) =
        "Te quedan $minutosRestantes minutos"

    override fun finalNotificationTitle(plan: TimerPlan) = "Temporizador finalizado"

    override fun finalNotificationContent(plan: TimerPlan) =
        "Se ha acabado el tiempo, no llegues tarde"
}
