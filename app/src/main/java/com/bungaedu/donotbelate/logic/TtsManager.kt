package com.bungaedu.donotbelate.logic

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.widget.Toast
import com.bungaedu.donotbelate.utils.reportCrash
import java.util.Locale

class TtsManager {
    companion object {
        private const val TAG = "*TtsManager"
        const val PREFS_NAME = "donotbelate_tts_prefs"
        const val KEY_MUTE_DURING_CALL = "config_iniciales_mute_duringcall"
        const val KEY_OUTPUT_ALWAYS_PHONE = "config_iniciales_output_always_phone"
        val params: Bundle = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f)
        }
    }

    fun isReady(): Boolean = textToSpeech != null

    private var textToSpeech: TextToSpeech? = null
    private var prefs: SharedPreferences? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: Int = 0
    private var audioFocusRequest: AudioFocusRequest? = null
    private val utteranceId = "id_activateTTS"

    fun init(context: Context, onReady: (() -> Unit)? = null) {
        // Si ya está inicializado, no volver a instanciar
        if (textToSpeech != null) {
            onReady?.invoke()
            return
        }

        Log.i(TAG, "Inicializando TTS...")

        // ANTES: `prefs` nunca se asignaba en ningún sitio de la clase, así que
        // muteDuringCall / outputAlwaysPhone en speak() siempre valían false,
        // sin importar lo que configurara el usuario. Aquí es donde debía inicializarse.
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureLanguage(context)
                textToSpeech?.setSpeechRate(0.9f)
                textToSpeech?.setPitch(0.9f)

                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String) {}

                    override fun onDone(utteranceId: String) {
                        abandonAudioFocus()
                    }

                    override fun onError(utteranceId: String) {
                        reportCrash(TAG, "Error en TTS")
                    }
                })

                onReady?.invoke()
            } else {
                reportCrash(TAG, "ERROR al inicializar el TTS")
            }
        }

        createFocusRequest()
    }

    private fun configureLanguage(context: Context) {
        try {
            val locale = getLocaleForLanguage(Locale.getDefault().language)
            val result = textToSpeech?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Toast.makeText(context, "Lenguaje no soportado", Toast.LENGTH_LONG).show()
            }
        } catch (e: NullPointerException) {
            reportCrash(TAG, "No se ha podido recoger el idioma correctamente: $e")
        } catch (e: Exception) {
            reportCrash(TAG, "Error inesperado al intentar coger el lenguaje del dispositivo : $e")
        }
    }

    private fun createFocusRequest() {
        audioFocusRequest =
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener {
                    // No hacemos nada cuando perdemos el enfoque
                }
                .build()
    }

    fun speak(textToRead: String) {
        val muteDuringCall = prefs?.getBoolean(KEY_MUTE_DURING_CALL, false) ?: false
        val outputAlwaysPhone = prefs?.getBoolean(KEY_OUTPUT_ALWAYS_PHONE, false) ?: false

        focusRequest = audioManager?.requestAudioFocus(audioFocusRequest ?: return) ?: 0

        val builder = AudioAttributes.Builder()
        if (outputAlwaysPhone) {
            Log.i(TAG, "Estoy en outputAlwaysPhone TRUE")
            builder.setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                .setLegacyStreamType(AudioManager.STREAM_ALARM)
        } else {
            builder.setLegacyStreamType(AudioManager.STREAM_MUSIC)
        }

        textToSpeech?.setAudioAttributes(builder.build())

        if (muteDuringCall) {
            if (focusRequest == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                val result =
                    textToSpeech?.speak(textToRead, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                handleTextToSpeechResult(result ?: TextToSpeech.ERROR, textToRead)
            }
        } else {
            if (focusRequest == AudioManager.AUDIOFOCUS_REQUEST_GRANTED ||
                focusRequest == AudioManager.AUDIOFOCUS_REQUEST_DELAYED ||
                focusRequest == AudioManager.AUDIOFOCUS_REQUEST_FAILED
            ) {
                val result = textToSpeech?.speak(
                    "¡ATENCIÓN! $textToRead",
                    TextToSpeech.QUEUE_FLUSH,
                    params,
                    utteranceId
                )
                handleTextToSpeechResult(result ?: TextToSpeech.ERROR, textToRead)
            }
        }
    }

    private fun handleTextToSpeechResult(result: Int, text: String) {
        if (result == TextToSpeech.ERROR) {
            reportCrash(TAG, "Error al intentar usar TextToSpeech con el texto: $text")
        } else {
            Log.i(TAG, "Reproduzco: $text")
        }
    }

    private fun abandonAudioFocus() {
        if (audioFocusRequest != null) {
            audioManager?.abandonAudioFocusRequest(audioFocusRequest!!)
        } else if (audioManager != null) {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(null)
        }
    }

    fun off() {
        abandonAudioFocus()
        textToSpeech?.let {
            try {
                it.stop()
                it.shutdown()
                Log.i(TAG, "Tts manager off")
            } catch (e: Exception) {
                reportCrash(TAG, "Error occurred while shutting down TextToSpeech: $e")
            }
        }
        textToSpeech = null
    }

    /**
     * ANTES: TODO sin implementar que siempre devolvía Locale.getDefault(). Se mapean
     * los idiomas más probables; si no hay match, cae al idioma del dispositivo.
     */
    private fun getLocaleForLanguage(language: String): Locale {
        return when (language.lowercase()) {
            "es" -> Locale("es", "ES")
            "en" -> Locale.US
            "fr" -> Locale.FRANCE
            "de" -> Locale.GERMANY
            "it" -> Locale.ITALY
            "pt" -> Locale("pt", "PT")
            else -> Locale.getDefault()
        }
    }

    // NOTA: se elimina el reportCrash() privado que existía aquí (mismo nombre que el de
    // utils/Utils.kt, pero solo hacía Log.e y NUNCA reportaba a Firebase Crashlytics).
    // Todos los errores de TTS se estaban perdiendo en producción por ese shadowing.
    // Ahora se usa siempre com.bungaedu.donotbelate.utils.reportCrash (import de arriba).

    // NOTA: se elimina también la interfaz TtsCompletionListener, que no se usaba en
    // ningún sitio del proyecto (dead code).
}
