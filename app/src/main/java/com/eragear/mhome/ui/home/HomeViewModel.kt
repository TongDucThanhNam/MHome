package com.eragear.mhome.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eragear.mhome.data.apps.LaunchableAppsSource
import com.eragear.mhome.data.buttons.ButtonRemapStore
import com.eragear.mhome.data.inputs.TvInputsSource
import com.eragear.mhome.data.prefs.HomePrefs
import com.eragear.mhome.data.prefs.SavedOrder
import com.eragear.mhome.data.tv.Artwork
import com.eragear.mhome.data.tv.TvProviderSource
import com.eragear.mhome.data.tv.TvRows
import com.eragear.mhome.data.tv.TvSnapshot
import com.eragear.mhome.data.youtube.YouTubeWatchNextSource
import com.eragear.mhome.data.youtube.YouTubeWatchRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val apps: LaunchableAppsSource,
    private val tvProvider: TvProviderSource,
    private val youtubeWatchNext: YouTubeWatchNextSource,
    private val inputs: TvInputsSource,
    private val prefs: HomePrefs,
    private val buttons: ButtonRemapStore,
    private val hasListingsPermission: () -> Boolean,
    private val isButtonServiceEnabled: () -> Boolean,
) : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _jumpToStart = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the screen should return to the first card (Home pressed while already home). */
    val jumpToStart: SharedFlow<Unit> = _jumpToStart.asSharedFlow()

    private var loadJob: Job? = null
    private var cachedInputs: List<com.eragear.mhome.data.inputs.TvInput>? = null

    init {
        refresh()
        viewModelScope.launch {
            youtubeWatchNext.changes.collect { refresh() }
        }
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val next = loadParallel()
            val prev = (_state.value as? HomeUiState.Ready)?.content
            if (next != prev) _state.value = HomeUiState.Ready(next)
        }
    }

    fun requestJumpToStart() {
        _jumpToStart.tryEmit(Unit)
    }

    /**
     * Moves an app one place left or right in "Ứng dụng của bạn" and saves the order at once.
     * Only the apps row changes; channel rows follow the new app order on the next load, so rows
     * do not jump around while the user is still moving apps.
     */
    fun moveApp(packageName: String, delta: Int) {
        val ready = _state.value as? HomeUiState.Ready ?: return
        val apps = ready.content.apps
        val visible = apps.map { it.packageName }
        val moved = SavedOrder.move(visible, packageName, delta)
        if (moved === visible) return
        prefs.saveAppOrder(SavedOrder.merge(prefs.appOrder(), moved))
        val byPackage = apps.associateBy { it.packageName }
        _state.value = HomeUiState.Ready(ready.content.copy(apps = moved.map(byPackage::getValue)))
    }

    /**
     * Moves a content row one place up or down among the visible ones and saves the order at
     * once. The apps row stays second, so moving past it swaps with the row on its other side.
     */
    fun moveRow(key: String, delta: Int) {
        val ready = _state.value as? HomeUiState.Ready ?: return
        val content = ready.content
        val all = content.contentRows.map { it.key }
        val visible = all.filter { it !in content.hiddenRows }
        val moved = SavedOrder.move(visible, key, delta)
        if (moved === visible) return
        // Merge twice: hidden rows keep their slots among all rows, and rows that are missing
        // right now keep theirs in the saved order.
        val order = SavedOrder.merge(prefs.rowOrder(), SavedOrder.merge(all, moved))
        prefs.saveRowOrder(order)
        _state.value = HomeUiState.Ready(content.copy(rowOrder = order))
    }

    fun setButtonMapping(keyCode: Int, label: String, targetPackage: String) {
        buttons.setMapping(keyCode, label, targetPackage)
        val ready = _state.value as? HomeUiState.Ready ?: return
        _state.value = HomeUiState.Ready(ready.content.copy(buttonMappings = buttons.current()))
    }

    fun removeButtonMapping(keyCode: Int) {
        buttons.removeMapping(keyCode)
        val ready = _state.value as? HomeUiState.Ready ?: return
        _state.value = HomeUiState.Ready(ready.content.copy(buttonMappings = buttons.current()))
    }

    fun setRowHidden(key: String, hidden: Boolean) {
        val ready = _state.value as? HomeUiState.Ready ?: return
        val content = ready.content
        val keys = if (hidden) content.hiddenRows + key else content.hiddenRows - key
        if (keys == content.hiddenRows) return
        prefs.saveHiddenRows(keys)
        _state.value = HomeUiState.Ready(content.copy(hiddenRows = keys))
    }

    private suspend fun loadParallel(): HomeContent = coroutineScope {
        val appsDeferred = async(Dispatchers.IO) { SavedOrder.arrange(apps.load(), prefs.appOrder()) { it.packageName } }
        val tvDeferred = async(Dispatchers.IO) { runCatching { tvProvider.snapshot() } }
        val ytDeferred = async(Dispatchers.IO) { runCatching { youtubeWatchNext.load() }.getOrDefault(emptyList()) }
        val inputsDeferred = async(Dispatchers.IO) { cachedInputs ?: inputs.load().also { cachedInputs = it } }

        val granted = hasListingsPermission()
        val launchable = appsDeferred.await()
        val rank = launchable.withIndex().associate { (i, app) -> app.packageName to i }
        val snapshot = tvDeferred.await()
        val nativeWatchNext = snapshot.getOrNull()?.let { TvRows.continueWatching(it, rank.keys) }.orEmpty()
        val ytWatchNext = if (YouTubeWatchRules.PackageName in rank) ytDeferred.await() else emptyList()

        val content = HomeContent(
            listingsGranted = granted,
            apps = launchable,
            continueWatching = YouTubeWatchRules.mergeWatchNext(nativeWatchNext, ytWatchNext),
            // Stable sort: channels of one app keep TvRows' order; apps follow the user's order.
            channelRows = snapshot.getOrNull()?.let { TvRows.channelRows(it, rank.keys) }.orEmpty()
                .sortedBy { rank[it.channel.packageName] ?: Int.MAX_VALUE },
            inputs = inputsDeferred.await(),
            tvProviderError = snapshot.exceptionOrNull()?.let { "${it::class.simpleName}: ${it.message}" },
            rowOrder = prefs.rowOrder(),
            hiddenRows = prefs.hiddenRows(),
            buttonMappings = buttons.current(),
            buttonServiceEnabled = isButtonServiceEnabled(),
        )
        logSummary(content, snapshot.getOrNull())
        content
    }

    private fun logSummary(content: HomeContent, snapshot: TvSnapshot?) {
        Log.i(Tag, "READ_TV_LISTINGS granted=${content.listingsGranted}, apps=${content.apps.size}, inputs=${content.inputs.size}, ${youtubeWatchNext.statusSummary()}, error=${content.tvProviderError}")
        snapshot ?: return
        Log.i(Tag, "raw: channels=${snapshot.channels.size}, programs=${snapshot.programs.size}, watchNext=${snapshot.watchNext.size}")
        snapshot.channels.groupBy { it.packageName }.forEach { (pkg, channels) ->
            Log.i(Tag, "channels[$pkg]: ${channels.joinToString { "${it.displayName}#${it.id}(browsable=${it.browsable}, internalId=${it.internalProviderId})" }}")
        }
        snapshot.programs.groupBy { it.packageName }.forEach { (pkg, programs) ->
            Log.i(Tag, "programs[$pkg]: ${programs.size}, e.g. ${programs.take(3).joinToString { it.title }}")
            Log.i(Tag, "programs[$pkg] shape: types=${programs.map { it.type }.distinct()}, ${artSummary(programs.map { it.art })}, " +
                "withDuration=${programs.count { it.durationMs > 0 }}, withLongDescription=${programs.count { !it.longDescription.isNullOrBlank() }}, " +
                "intentSchemes=${programs.map { it.intentUri?.substringBefore(':') }.distinct()}")
        }
        snapshot.watchNext.groupBy { it.packageName }.forEach { (pkg, items) ->
            Log.i(Tag, "watchNext[$pkg]: ${items.joinToString { "${it.title} ${it.positionMs / 1000}s/${it.durationMs / 1000}s" }}; ${artSummary(items.map { it.art })}")
        }
    }

    private fun artSummary(art: List<Artwork>): String =
        "poster=${art.count { it.posterUri != null }} ratios=${art.map { it.posterAspectRatio }.distinct()}, " +
            "thumb=${art.count { it.thumbnailUri != null }} ratios=${art.map { it.thumbnailAspectRatio }.distinct()}, " +
            "schemes=${art.mapNotNull { (it.posterUri ?: it.thumbnailUri)?.substringBefore(':') }.distinct()}"

    class Factory(
        private val apps: LaunchableAppsSource,
        private val tvProvider: TvProviderSource,
        private val youtubeWatchNext: YouTubeWatchNextSource,
        private val inputs: TvInputsSource,
        private val prefs: HomePrefs,
        private val buttons: ButtonRemapStore,
        private val hasListingsPermission: () -> Boolean,
        private val isButtonServiceEnabled: () -> Boolean,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(apps, tvProvider, youtubeWatchNext, inputs, prefs, buttons, hasListingsPermission, isButtonServiceEnabled) as T
    }

    private companion object {
        const val Tag = "MHome"
    }
}
