package com.ultracode.app

import android.app.Application
import com.ultracode.app.data.ErrorLogStore

class UltraCodeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            ErrorLogStore(this).record(
                source = "CRASH/${thread.name}",
                message = throwable.stackTraceToString()
            )
            previous?.uncaughtException(thread, throwable)
        }
    }
}
