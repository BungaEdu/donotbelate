package com.bungaedu.donotbelate

import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.bungaedu.donotbelate.data.repository.TimerStateRepository
import com.bungaedu.donotbelate.logic.TtsManager
import com.bungaedu.donotbelate.presentation.screens.MainScreen
import com.bungaedu.donotbelate.presentation.theme.MyAppTheme
import com.bungaedu.donotbelate.service.DuranteService
import com.bungaedu.donotbelate.service.HastaService
import com.bungaedu.donotbelate.utils.isServiceRunning
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType.IMMEDIATE
import com.google.android.play.core.install.model.UpdateAvailability
import org.koin.android.ext.android.inject

private const val TAG = "*MainActivity"

class MainActivity : ComponentActivity() {
    private val ttsManager: TtsManager by inject()
    private val updateManager by lazy { AppUpdateManagerFactory.create(this) }
    private val REQUEST_CODE_UPDATE = 1001
    private val repo: TimerStateRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate")

        // El canal de notificaciones ya se crea una única vez en DoNotBeLateApplication.
        ttsManager.init(this)

        // ANTES: había un setContent { setContent { ... } } anidado (copy-paste). Se elimina el duplicado.
        setContent {
            MyAppTheme {
                val isRunningDurante by repo.isRunningServiceDuranteFlow().collectAsState(initial = false)
                val isRunningHasta by repo.isRunningServiceHastaFlow().collectAsState(initial = false)

                // ANTES: solo se reconciliaba isRunningServiceDurante. HastaService nunca
                // se corregía si el DataStore quedaba desincronizado con la realidad.
                LaunchedEffect(isRunningDurante) {
                    reconcile(
                        label = "Durante",
                        dataStoreValue = isRunningDurante,
                        realValue = isServiceRunning(this@MainActivity, DuranteService::class.java),
                        onCorrect = { repo.setIsRunningServiceDurante(it) }
                    )
                }

                LaunchedEffect(isRunningHasta) {
                    reconcile(
                        label = "Hasta",
                        dataStoreValue = isRunningHasta,
                        realValue = isServiceRunning(this@MainActivity, HastaService::class.java),
                        onCorrect = { repo.setIsRunningServiceHasta(it) }
                    )
                }

                MainScreen()
            }
        }

        checkForUpdates()
    }

    private suspend fun reconcile(
        label: String,
        dataStoreValue: Boolean,
        realValue: Boolean,
        onCorrect: suspend (Boolean) -> Unit
    ) {
        Log.d(TAG, "[$label] Servicio corriendo (DataStore): $dataStoreValue, real: $realValue")
        when {
            !realValue && dataStoreValue -> {
                Log.w(TAG, "⚠️ [$label] Corrigiendo isRunning fantasma en DataStore (poner false)")
                onCorrect(false)
            }
            realValue && !dataStoreValue -> {
                Log.w(TAG, "⚠️ [$label] Corrigiendo isRunning faltante en DataStore (poner true)")
                onCorrect(true)
            }
            else -> Log.d(TAG, "✅ [$label] Información consistente: estado servicio e info DataStore igual")
        }
    }

    private fun checkForUpdates() {
        val appUpdateInfoTask: Task<AppUpdateInfo> = updateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(IMMEDIATE)
            ) {
                try {
                    updateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        IMMEDIATE,
                        this,
                        REQUEST_CODE_UPDATE
                    )
                } catch (e: IntentSender.SendIntentException) {
                    e.printStackTrace()
                }
            }
        }
    }

    /**
     * Si rechaza la actualización se cierra la app.
     */
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_UPDATE && resultCode != RESULT_OK) {
            finishAffinity()
        }
    }
}
