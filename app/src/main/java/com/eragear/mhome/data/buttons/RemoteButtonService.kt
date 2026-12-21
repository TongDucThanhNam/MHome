package com.eragear.mhome.data.buttons

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Minimal AccessibilityService that ONLY filters hardware key events (`canRetrieveWindowContent=false`,
 * no window hierarchy traversal) so mapped remote buttons (Netflix, Prime Video, etc.) launch the
 * user's chosen app from anywhere on the TV before Android's GlobalKeyManager handles them.
 */
class RemoteButtonService : AccessibilityService() {

    private var consumedKeyCode: Int = -1

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Warm the in-memory lookup map so the very first key press works without disk I/O.
        ButtonRemapStore(this)
        Log.i(Tag, "RemoteButtonService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val action = event.action

        if (action == KeyEvent.ACTION_DOWN && (code in 188..203 || code in 247..268)) {
            Log.i(Tag, "RemoteButtonService saw hotkey keyCode=$code (${KeyEvent.keyCodeToString(code)})")
        }

        // Swallow the matching ACTION_UP for a key we already consumed on ACTION_DOWN.
        if (action == KeyEvent.ACTION_UP && code == consumedKeyCode) {
            consumedKeyCode = -1
            return true
        }

        // Capture mode: learn any remappable button pressed by the user without launching its default app.
        val capture = captureCallback
        if (capture != null) {
            if (code == KeyEvent.KEYCODE_BACK) {
                if (action == KeyEvent.ACTION_DOWN) cancelCapture()
                return false
            }
            if (!ButtonRemapRules.isRemappable(code)) return false
            if (action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                consumedKeyCode = code
                captureCallback = null
                mainHandler.removeCallbacks(captureTimeout)
                Log.i(Tag, "RemoteButtonService captured keyCode=$code (${KeyEvent.keyCodeToString(code)})")
                mainHandler.post { capture(code) }
            }
            return true
        }

        // Normal fast path: check O(1) volatile map.
        val targetPackage = ButtonRemapStore.targetFor(code) ?: return false
        if (action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            consumedKeyCode = code
            Log.i(Tag, "RemoteButtonService remapped keyCode=$code -> $targetPackage")
            launchApp(targetPackage)
        }
        return true
    }

    private fun launchApp(packageName: String) {
        val pm = packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Log.w(Tag, "RemoteButtonService: no launch intent for $packageName")
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { startActivity(intent) }
            .onFailure { Log.w(Tag, "RemoteButtonService: could not launch $packageName", it) }
    }

    companion object {
        private const val Tag = "MHome"
        private const val CaptureTimeoutMs = 15_000L
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        private var captureCallback: ((Int) -> Unit)? = null

        private val captureTimeout = Runnable { captureCallback = null }

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, RemoteButtonService::class.java)

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
            if (enabled != 1) return false
            val services = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
            val flat = componentName(context).flattenToString()
            val shortFlat = componentName(context).flattenToShortString()
            return services.split(':').any { it.equals(flat, ignoreCase = true) || it.equals(shortFlat, ignoreCase = true) }
        }

        fun startCapture(onCaptured: (Int) -> Unit) {
            mainHandler.removeCallbacks(captureTimeout)
            captureCallback = onCaptured
            mainHandler.postDelayed(captureTimeout, CaptureTimeoutMs)
        }

        fun cancelCapture() {
            mainHandler.removeCallbacks(captureTimeout)
            captureCallback = null
        }

        fun keyDisplayName(keyCode: Int): String {
            val raw = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
            val friendly = ButtonRemapRules.defaultLabel(keyCode)
            return "$friendly ($raw #$keyCode)"
        }
    }
}