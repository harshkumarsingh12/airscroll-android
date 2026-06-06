package com.example.auto_scroll

import android.app.Application
import com.example.auto_scroll.di.ServiceLocator

/**
 * Application entry point. Initialises the manual DI container ([ServiceLocator]) which
 * provides the app-wide singletons (database, repositories, shared detection state).
 */
class AirScrollApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
