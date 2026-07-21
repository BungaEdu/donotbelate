package com.bungaedu.donotbelate.app

import android.app.Application
import com.bungaedu.donotbelate.di.appModule
import com.bungaedu.donotbelate.logic.NotificationHelper
import com.google.firebase.FirebaseApp
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class DoNotBeLateApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidContext(this@DoNotBeLateApplication)
            modules(appModule)
        }

        FirebaseApp.initializeApp(this)

        // Único punto donde se crea el canal "timer_channel" (ver NotificationHelper.ensureChannel).
        // Antes se creaba también en MainActivity con una configuración distinta (IMPORTANCE_HIGH
        // vs IMPORTANCE_LOW en los servicios), y Android solo respeta la primera definición que ve.
        NotificationHelper.ensureChannel(this)
    }
}
