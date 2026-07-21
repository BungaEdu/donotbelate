package com.bungaedu.donotbelate.data.repository

import android.content.Context
import androidx.core.content.edit
import com.bungaedu.donotbelate.logic.TtsManager

/**
 * Ajustes de comportamiento del TTS (silenciar durante llamada, salida siempre por
 * altavoz de llamada). Usa el MISMO SharedPreferences que lee TtsManager.speak(),
 * así que lo que se guarda aquí se aplica en el siguiente aviso de voz.
 *
 * ANTES: estas dos claves (KEY_MUTE_DURING_CALL, KEY_OUTPUT_ALWAYS_PHONE) ya existían
 * en TtsManager y se leían en speak(), pero NADA en la app las escribía nunca —
 * SettingsScreen tenía switches con onCheckedChange vacío ("Notificaciones" / "Tema
 * oscuro", sin relación con estas claves). Era una funcionalidad fantasma.
 */
interface TtsSettingsRepository {
    fun isMuteDuringCall(): Boolean
    fun setMuteDuringCall(value: Boolean)
    fun isOutputAlwaysPhone(): Boolean
    fun setOutputAlwaysPhone(value: Boolean)
}

class SharedPrefsTtsSettingsRepository(context: Context) : TtsSettingsRepository {
    private val prefs = context.applicationContext
        .getSharedPreferences(TtsManager.PREFS_NAME, Context.MODE_PRIVATE)

    override fun isMuteDuringCall(): Boolean =
        prefs.getBoolean(TtsManager.KEY_MUTE_DURING_CALL, false)

    override fun setMuteDuringCall(value: Boolean) {
        prefs.edit { putBoolean(TtsManager.KEY_MUTE_DURING_CALL, value) }
    }

    override fun isOutputAlwaysPhone(): Boolean =
        prefs.getBoolean(TtsManager.KEY_OUTPUT_ALWAYS_PHONE, false)

    override fun setOutputAlwaysPhone(value: Boolean) {
        prefs.edit { putBoolean(TtsManager.KEY_OUTPUT_ALWAYS_PHONE, value) }
    }
}
