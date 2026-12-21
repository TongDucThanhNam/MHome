package com.eragear.mhome.data.buttons

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences-backed store for remote button mappings. Keeps an in-memory volatile lookup
 * map so [RemoteButtonService.onKeyEvent] runs in O(1) with zero disk I/O or allocations.
 */
class ButtonRemapStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    init {
        ensureLoaded()
    }

    val mappings: StateFlow<List<ButtonMapping>> get() = state.asStateFlow()

    fun current(): List<ButtonMapping> {
        ensureLoaded()
        return state.value
    }

    fun setMapping(keyCode: Int, label: String, targetPackage: String) {
        update { ButtonRemapRules.upsert(it, keyCode, label, targetPackage) }
    }

    fun removeMapping(keyCode: Int) {
        update { ButtonRemapRules.remove(it, keyCode) }
    }

    private fun update(transform: (List<ButtonMapping>) -> List<ButtonMapping>) {
        synchronized(Lock) {
            ensureLoadedLocked()
            val next = transform(state.value)
            if (next == state.value) return
            prefs.edit().putString(KeyMappings, ButtonRemapRules.encode(next)).apply()
            publishLocked(next)
        }
    }

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(Lock) { ensureLoadedLocked() }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        val decoded = ButtonRemapRules.decode(prefs.getString(KeyMappings, null))
        publishLocked(decoded)
        loaded = true
    }

    private fun publishLocked(list: List<ButtonMapping>) {
        state.value = list
        lookup = list.associate { it.keyCode to it.targetPackage }
    }

    companion object {
        private const val PrefsName = "mhome_buttons"
        private const val KeyMappings = "mappings"
        private val Lock = Any()

        @Volatile
        private var loaded = false

        @Volatile
        private var lookup: Map<Int, String> = emptyMap()

        private val state = MutableStateFlow<List<ButtonMapping>>(emptyList())

        /** O(1) hot-path lookup used directly by [RemoteButtonService.onKeyEvent]. */
        fun targetFor(keyCode: Int): String? = lookup[keyCode]
    }
}