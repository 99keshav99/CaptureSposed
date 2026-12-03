package com.keshav.capturesposed

import android.app.Application
import com.keshav.capturesposed.utils.PrefsUtils

/**
 * Application entry point for early LSPosed service binding.
 *
 * Calls [PrefsUtils.loadPrefs] before [MainActivity] starts so XposedService can bind during
 * the splash screen phase.
 */
class CaptureSposedApp : Application() {

    override fun onCreate() {
        super.onCreate()
        PrefsUtils.loadPrefs()
    }
}