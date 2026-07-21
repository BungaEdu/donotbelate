package com.bungaedu.donotbelate.utils

import android.app.ActivityManager
import android.content.Context
import android.content.Context.ACTIVITY_SERVICE
import android.os.Build
import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Comprueba si un Service concreto de la app está corriendo.
 *
 * ANTES: la función no tenía parámetro y comprobaba siempre `DuranteService::class.java`
 * hardcodeado. Como resultado, en MainActivity la reconciliación de estado "fantasma"
 * nunca funcionaba para HastaService: si moría, el DataStore podía seguir diciendo
 * que estaba corriendo indefinidamente.
 */
@Suppress("DEPRECATION")
fun isServiceRunning(context: Context, serviceClass: Class<*>): Boolean {
    val manager = context.getSystemService(ACTIVITY_SERVICE) as ActivityManager
    return manager.getRunningServices(Int.MAX_VALUE).any {
        it.service.className == serviceClass.name
    }
}

// Función para obtener el versionName desde el contexto
fun getVersionName(context: Context): String {
    return try {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        packageInfo.versionName ?: "N/A"
    } catch (e: Exception) {
        "N/A"
    }
}

/**
 * Obtiene el versionCode de la aplicación.
 *
 * @param context Contexto de la aplicación.
 * @return El versionCode como un número entero o -1 si hay un error.
 */
fun getVersionCode(context: Context): Int {
    return try {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode
        }
    } catch (e: Exception) {
        -1
    }
}

/**
 * Registra un error en Logcat y lo reporta a Firebase Crashlytics.
 *
 * IMPORTANTE: esta es la ÚNICA función `reportCrash` del proyecto ahora. Antes,
 * TtsManager tenía su propia versión privada con el mismo nombre que solo hacía
 * Log.e y nunca llegaba a Crashlytics — todos los errores de TTS (que son
 * justamente los que más interesa monitorizar) se perdían en producción.
 *
 * @param className Nombre de la clase donde ocurre el error.
 * @param errorMessage Mensaje de error o descripción de la excepción.
 */
fun reportCrash(className: String, errorMessage: String) {
    try {
        Log.e(className, errorMessage)

        val exception = Exception("Clase: $className - Error: $errorMessage")

        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.setCustomKey("Clase", className)
        crashlytics.setCustomKey("Mensaje de error", errorMessage)
        crashlytics.recordException(exception)
    } catch (e: Exception) {
        Log.e("reportCrash", "Error al reportar la excepción: ${e.message}")
    }
}
