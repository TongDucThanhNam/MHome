package com.eragear.mhome.data.inputs

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager

/** A physical input (HDMI, AV) the TV can switch to. */
data class TvInput(
    val id: String,
    val label: String,
    /** False when the input reports nothing plugged in. Still listed, just dimmed. */
    val connected: Boolean,
)

/**
 * Pass-through inputs from the public TvInputManager API. Opening one is a standard
 * ACTION_VIEW on its pass-through channel URI, which the system TV app handles.
 */
class TvInputsSource(private val context: Context) {

    fun load(): List<TvInput> {
        val manager = context.getSystemService(TvInputManager::class.java) ?: return emptyList()
        return runCatching {
            manager.tvInputList
                .filter { it.isPassthroughInput && !it.isHidden(context) }
                .map { info ->
                    info.type to TvInput(
                        id = info.id,
                        label = (info.loadCustomLabel(context) ?: info.loadLabel(context)).toString(),
                        connected = manager.getInputState(info.id) != TvInputManager.INPUT_STATE_DISCONNECTED,
                    )
                }
                // HDMI first (HDMI 1, HDMI 2…), then AV and the rest.
                .sortedWith(compareBy({ it.first != TvInputInfo.TYPE_HDMI }, { it.second.label }))
                .map { it.second }
        }.getOrDefault(emptyList())
    }
}
