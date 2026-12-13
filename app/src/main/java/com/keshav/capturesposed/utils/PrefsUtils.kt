package com.keshav.capturesposed.utils

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.core.content.edit
import androidx.lifecycle.MutableLiveData
import com.keshav.capturesposed.BuildConfig
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

object PrefsUtils {
    private const val BIND_TIMEOUT_MS = 1500L

    private var prefs: SharedPreferences? = null
    private var screenshotHookActive: MutableLiveData<Boolean> = MutableLiveData<Boolean>(null)
    private var screenRecordHookActive: MutableLiveData<Boolean> = MutableLiveData<Boolean>(null)
    private var serviceListenerRegistered = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var bindTimeoutRunnable: Runnable? = null

    fun loadPrefs() {
        if (!serviceListenerRegistered) {
            serviceListenerRegistered = true
            scheduleBindTimeout()
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(service: XposedService) {
                    prefs = service.getRemotePreferences(BuildConfig.APPLICATION_ID)

                    val screenshotActive: Boolean
                    val screenRecordActive: Boolean
                    if (!SuUtils.isRootAvailable()) {
                        screenshotActive = false
                        screenRecordActive = false
                    } else {
                        screenshotActive = prefs!!.getBoolean("screenshotHookActive", true)
                        screenRecordActive = prefs!!.getBoolean("screenRecordHookActive", true)
                    }

                    mainHandler.post {
                        cancelBindTimeout()
                        screenshotHookActive.value = screenshotActive
                        screenRecordHookActive.value = screenRecordActive
                        XposedChecker.markReady()
                        if (!SuUtils.isRootAvailable()) {
                            setHookState(screenshotHookActive, "screenshotHookActive", false)
                            setHookState(screenRecordHookActive, "screenRecordHookActive", false)
                        }
                    }
                }

                override fun onServiceDied(service: XposedService) {}
            })
        }
    }

    private fun scheduleBindTimeout() {
        cancelBindTimeout()
        val runnable = Runnable {
            bindTimeoutRunnable = null
            XposedChecker.markNotActiveIfUnknown()
        }
        bindTimeoutRunnable = runnable
        mainHandler.postDelayed(runnable, BIND_TIMEOUT_MS)
    }

    private fun cancelBindTimeout() {
        bindTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        bindTimeoutRunnable = null
    }

    fun isScreenshotHookOn(): Boolean {
        return isHookOn(screenshotHookActive, "screenshotHookActive")
    }

    fun isScreenRecordHookOn(): Boolean {
        return isHookOn(screenRecordHookActive, "screenRecordHookActive")
    }

    private fun isHookOn(liveData: MutableLiveData<Boolean>, prefKey: String): Boolean {
        if (!XposedChecker.isEnabled()) {
            return false
        }

        if (liveData.value == null) {
            liveData.value = prefs!!.getBoolean(prefKey, true)
        }
        return liveData.value as Boolean
    }

    fun toggleScreenshotHookState() {
        setHookState(screenshotHookActive, "screenshotHookActive", !isScreenshotHookOn())
    }

    fun toggleScreenRecordHookState() {
        setHookState(screenRecordHookActive, "screenRecordHookActive", !isScreenRecordHookOn())
        SuUtils.refreshRecordingCallbacks()
    }

    @SuppressLint("ApplySharedPref")
    private fun setHookState(liveData: MutableLiveData<Boolean>, prefKey: String, prefVal: Boolean) {
        if (XposedChecker.isEnabled()) {
            liveData.value = prefVal
            prefs!!.edit(commit = true) { // commit is used instead of apply to prevent a race condition.
                putBoolean(prefKey, prefVal)
            }
        }
    }

    fun getScreenshotHookActiveAsLiveData(): MutableLiveData<Boolean> {
        return screenshotHookActive
    }

    fun getScreenRecordHookActiveAsLiveData(): MutableLiveData<Boolean> {
        return screenRecordHookActive
    }
}