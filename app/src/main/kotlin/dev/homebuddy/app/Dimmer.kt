package dev.homebuddy.app

import android.app.Activity
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager

/**
 * A charging board never turns its screen off, so it darkens it once it has been left alone for as
 * long as Android would have waited. The first touch only brings the light back.
 */
class Dimmer(private val activity: Activity, private val shade: View) {
    private val handler = Handler(Looper.getMainLooper())
    private val audio = activity.getSystemService(AudioManager::class.java)
    private val darken = Runnable { show(true) }
    private var resumed = false
    private var recording = false
    private var swallowing = false

    var powered = false
        set(value) {
            // The battery reports often; only a change of the power source counts.
            if (field == value) return
            field = value
            wake()
        }

    /** A conversation goes on without a touch, so the screen stays lit while the microphone is in use. */
    private val microphone = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) {
            recording = configs.isNotEmpty()
            wake()
        }
    }

    fun resume() {
        resumed = true
        recording = audio.activeRecordingConfigurations.isNotEmpty()
        audio.registerAudioRecordingCallback(microphone, handler)
        wake()
    }

    fun pause() {
        resumed = false
        audio.unregisterAudioRecordingCallback(microphone)
        wake()
    }

    /** True for every event of a gesture that began on the dark screen: the page must not get it. */
    fun takes(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) swallowing = shade.visibility == View.VISIBLE
        wake()
        return swallowing
    }

    /** Lights the screen and starts to wait again. */
    fun wake() {
        show(false)
        handler.removeCallbacks(darken)
        if (powered && resumed && !recording) handler.postDelayed(darken, wait())
    }

    private fun wait() = Settings.System
        .getInt(activity.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, DEFAULT_WAIT)
        .coerceAtLeast(SHORTEST_WAIT)
        .toLong()

    private fun show(dark: Boolean) {
        if ((shade.visibility == View.VISIBLE) == dark) return
        shade.visibility = if (dark) View.VISIBLE else View.GONE
        val window = activity.window
        window.attributes = window.attributes.apply {
            screenBrightness = if (dark) LOWEST else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        if (dark) {
            activity.getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(window.decorView.windowToken, 0)
        }
    }

    private companion object {
        const val DEFAULT_WAIT = 600_000
        const val SHORTEST_WAIT = 60_000
        const val LOWEST = 0.01f
    }
}
