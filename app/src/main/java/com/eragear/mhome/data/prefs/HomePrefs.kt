package com.eragear.mhome.data.prefs

import android.content.SharedPreferences

/**
 * The user's home layout: app order, row order and hidden rows, as lists of keys (package names,
 * HomeRow keys). Small, so SharedPreferences is enough; apply() updates the in-memory copy at
 * once, so a load that starts right after a save already sees it.
 */
class HomePrefs(private val prefs: SharedPreferences) {

    fun appOrder(): List<String> = list(AppOrderKey)

    fun saveAppOrder(order: List<String>) = save(AppOrderKey, order)

    fun rowOrder(): List<String> = list(RowOrderKey)

    fun saveRowOrder(order: List<String>) = save(RowOrderKey, order)

    fun hiddenRows(): Set<String> = list(HiddenRowsKey).toSet()

    fun saveHiddenRows(keys: Set<String>) = save(HiddenRowsKey, keys.sorted())

    private fun list(key: String): List<String> =
        prefs.getString(key, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    private fun save(key: String, values: List<String>) {
        prefs.edit().putString(key, values.joinToString("\n")).apply()
    }

    private companion object {
        /** Name kept from the first release so the order users already saved survives. */
        const val AppOrderKey = "app_order"
        const val RowOrderKey = "row_order"
        const val HiddenRowsKey = "hidden_rows"
    }
}
