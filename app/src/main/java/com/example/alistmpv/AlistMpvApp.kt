package com.example.alistmpv

import android.app.Application
import com.example.alistmpv.di.appModule
import com.example.alistmpv.util.AppLog
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class AlistMpvApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        startKoin {
            androidContext(this@AlistMpvApp)
            modules(appModule)
        }
    }
}
