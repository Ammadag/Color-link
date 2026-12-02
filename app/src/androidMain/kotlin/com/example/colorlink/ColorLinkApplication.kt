package com.example.colorlink

import android.app.Application
import com.example.colorlink.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class ColorLinkApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@ColorLinkApplication)
        }
    }
}
