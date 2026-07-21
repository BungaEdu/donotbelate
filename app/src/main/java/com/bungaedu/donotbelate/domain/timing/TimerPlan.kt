package com.bungaedu.donotbelate.domain.timing

/**
 * Plan de ejecución de un temporizador, ya resuelto a tiempos absolutos.
 *
 * Se calcula una sola vez al arrancar el servicio, usando
 * [android.os.SystemClock.elapsedRealtime] (tiempo desde el boot, monótono) en vez de
 * la hora de pared (LocalTime / System.currentTimeMillis). Esto es importante porque
 * el HastaService original usaba LocalTime.now() para decidir cuándo avisar: si el
 * usuario cambiaba la hora del dispositivo, la zona horaria, o el reloj se ajustaba
 * por NTP mientras el timer corría, el aviso podía saltarse o dispararse en el
 * momento equivocado. Con elapsedRealtime esto no puede pasar.
 */
data class TimerPlan(
    val totalMinutes: Int,
    val endElapsedRealtime: Long,
    val avisarCadaMin: Int
)
