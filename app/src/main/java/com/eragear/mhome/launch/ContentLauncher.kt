package com.eragear.mhome.launch

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.net.Uri
import android.provider.Settings
import android.util.Log
import com.eragear.mhome.data.apps.LaunchableApp

/**
 * Opens what a card points to. The fallback order (intent_uri → channel app link → the app itself)
 * is from docs/platform/tvprovider.md, "Opening content". Every method returns false instead of
 * throwing, because rows from uninstalled or broken apps must never crash the home screen.
 */
class ContentLauncher(private val context: Context) {

    fun openProgram(packageName: String, intentUri: String?, appLinkUri: String?, app: LaunchableApp?): Boolean =
        listOfNotNull(intentUri, appLinkUri).any { uri -> parse(uri, packageName)?.let(::start) == true } ||
            (app != null && openApp(app))

    fun openApp(app: LaunchableApp): Boolean = start(
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
    )

    /** Any installed app store (CATEGORY_APP_MARKET), not a specific one. */
    fun openStore(): Boolean = start(
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MARKET)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    /** The app's page in whichever store handles `market://` links. */
    fun openStorePage(packageName: String): Boolean = start(
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    /** System "App info", where the user can force-stop, clear data or uninstall. */
    fun openAppInfo(packageName: String): Boolean = start(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    /** The device's own search (voice and text), then the assistant as a fallback. Unverified on Google TV. */
    fun openSearch(): Boolean =
        start(Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) ||
            start(Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    fun openSettings(): Boolean = start(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    fun openAccessibilitySettings(): Boolean =
        start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) || openSettings()

    /** The system TV app tunes pass-through channel URIs (HDMI, AV). */
    fun openInput(inputId: String): Boolean = start(
        Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(inputId))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    /**
     * Apps write either `intent:` URIs or plain deep links. A deep link without a target is pinned to
     * the app that published it, so a YouTube card opens YouTube rather than a browser chooser.
     */
    private fun parse(uri: String, ownerPackage: String): Intent? = runCatching {
        Intent.parseUri(uri, Intent.URI_INTENT_SCHEME).apply {
            // The URI comes from another app: it must not borrow our URI grants or smuggle a selector.
            flags = flags and GrantFlags.inv()
            selector = null
            if (component == null && `package` == null) `package` = ownerPackage
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }.onFailure { Log.w(Tag, "Bad intent URI from $ownerPackage: $uri", it) }.getOrNull()

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        Log.w(Tag, "Nothing handles $intent", e)
        false
    } catch (e: SecurityException) {
        Log.w(Tag, "Not allowed to start $intent", e)
        false
    }

    private companion object {
        const val Tag = "MHome"
        const val GrantFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
    }
}
