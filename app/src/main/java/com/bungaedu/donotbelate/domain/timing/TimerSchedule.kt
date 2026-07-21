package com.bungaedu.donotbelate.domain.timing

/**
 * Describe un tipo de temporizador (Durante / Hasta): cómo calcular su [TimerPlan]
 * y qué textos mostrar/decir en cada momento.
 *
 * A propósito NO depende de Android, Context, ni corrutinas: es lógica pura,
 * así que se puede testear con JUnit normal sin emulador ni Robolectric. Esto es
 * justo lo que faltaba en el proyecto original, donde este cálculo vivía mezclado
 * dentro del Service junto con notificaciones, DataStore y TTS.
 */
interface TimerSchedule {
    fun buildPlan(nowElapsedRealtime: Long): TimerPlan

    fun initialSpeech(plan: TimerPlan): String
    fun intermediateSpeech(plan: TimerPlan, minutosRestantes: Int): String
    fun finalSpeech(plan: TimerPlan): String

    fun notificationTitle(plan: TimerPlan): String
    fun notificationContent(plan: TimerPlan, minutosRestantes: Int): String

    fun finalNotificationTitle(plan: TimerPlan): String
    fun finalNotificationContent(plan: TimerPlan): String
}
