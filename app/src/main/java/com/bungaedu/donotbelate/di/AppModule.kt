package com.bungaedu.donotbelate.di

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.bungaedu.donotbelate.data.repository.SharedPrefsTtsSettingsRepository
import com.bungaedu.donotbelate.data.repository.TimerStateDataStoreRepository
import com.bungaedu.donotbelate.data.repository.TimerStateRepository
import com.bungaedu.donotbelate.data.repository.TtsSettingsRepository
import com.bungaedu.donotbelate.logic.TtsManager
import com.bungaedu.donotbelate.presentation.viewmodel.DeviceSettingsViewModel
import com.bungaedu.donotbelate.presentation.viewmodel.DuranteViewModel
import com.bungaedu.donotbelate.presentation.viewmodel.HastaViewModel
import com.bungaedu.donotbelate.presentation.viewmodel.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    // ✅ DataStore global única (sin registrar Context como bean)
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { androidContext().preferencesDataStoreFile("timer_prefs.preferences_pb") }
        )
    }

    // ✅ Repo → implementación con la DataStore inyectada
    single<TimerStateRepository> { TimerStateDataStoreRepository(get()) }

    // ✅ NUEVO: repo para los ajustes de TTS (antes no existía, los switches de Settings no hacían nada)
    single<TtsSettingsRepository> { SharedPrefsTtsSettingsRepository(androidContext()) }

    // ✅ TTS singleton (se inicializa en MainActivity)
    single { TtsManager() }

    // ✅ ViewModels
    viewModel { DuranteViewModel(get()) }
    viewModel { HastaViewModel(get()) }
    viewModel { DeviceSettingsViewModel(get()) }
    viewModel { SettingsViewModel(get()) } // NUEVO
}
