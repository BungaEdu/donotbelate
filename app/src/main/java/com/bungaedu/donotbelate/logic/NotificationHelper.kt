package com.bungaedu.donotbelate.logic

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bungaedu.donotbelate.R

/**
 * Único punto donde se define el canal de notificaciones "timer_channel".
 *
 * ANTES: existían dos funciones que creaban el MISMO canal con configuración distinta
 * (`createNotificationChannel`, llamada desde MainActivity.onCreate, con IMPORTANCE_HIGH;
 * y `ensureChannel`, llamada desde los servicios, con IMPORTANCE_LOW y sonido desactivado).
 * Android solo aplica la configuración de un canal la primera vez que se crea, así que el
 * comportamiento real (si suena, si es heads-up) dependía de cuál se ejecutara antes.
 * Ahora solo hay una función, `ensureChannel`, e `channelCreated` evita crearlo dos veces.
 */
@SuppressLint("MissingPermission") // Recuerda pedir el permiso de notificaciones en Android 13+
object NotificationHelper {
    private const val TAG = "*NotificationHelper"
    private const val CHANNEL_ID = "timer_channel"
    private const val CHANNEL_NAME = "Temporizador"
    private const val CHANNEL_DESCRIPTION = "Avisos periódicos del temporizador de DoNotBeLate"

    @Volatile
    private var channelCreated = false

    /**
     * Crea el canal de notificaciones si hace falta (Android 8+). Idempotente:
     * se llama una vez desde DoNotBeLateApplication, y también (defensivamente,
     * por si algún día un Service arranca sin pasar por Application) desde BaseTimerService.
     */
    @Synchronized
    fun ensureChannel(context: Context) {
        if (channelCreated) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableLights(true)
            lightColor = Color.BLUE
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
        channelCreated = true
        Log.d(TAG, "Canal de notificaciones creado")
    }

    /**
     * Construye una notificación completa (título, contenido, tap para abrir la app).
     */
    private fun buildNotification(
        context: Context,
        title: String,
        content: String,
        isOngoing: Boolean
    ): Notification {
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setOngoing(isOngoing)
            .setAutoCancel(!isOngoing)
            .setContentIntent(contentPendingIntent)
            .build()
    }

    /**
     * Notificación inicial obligatoria para `startForeground()` (debe postearse en <5s).
     */
    fun buildForegroundNotification(context: Context, title: String, content: String): Notification =
        buildNotification(context, title, content, isOngoing = true)

    /**
     * Actualiza la notificación "en curso" de UN temporizador concreto.
     *
     * IMPORTANTE: [notificationId] debe ser el MISMO id usado en `startForeground()` de ese
     * servicio. Antes HastaService arrancaba `startForeground(200, ...)` pero luego actualizaba
     * siempre con un id fijo interno (100, el de Durante) — resultado: la notificación "Iniciando…"
     * con id 200 se quedaba huérfana para siempre, y el usuario veía dos notificaciones a la vez.
     */
    fun updateNotification(
        context: Context,
        notificationId: Int,
        title: String,
        content: String,
        isOngoing: Boolean
    ) {
        val n = buildNotification(context, title, content, isOngoing)
        NotificationManagerCompat.from(context).notify(notificationId, n)
    }

    /**
     * Notificación final (temporizador terminado). Cada servicio debe usar un
     * [notificationId] distinto al de su notificación "en curso" para no pisarla.
     */
    fun showFinalNotification(context: Context, notificationId: Int, title: String, content: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    /**
     * Cancela solo la notificación "en curso" de un temporizador concreto.
     */
    fun cancelOngoing(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    /**
     * Cancela todas las notificaciones activas de la app.
     */
    fun cancelAll(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
