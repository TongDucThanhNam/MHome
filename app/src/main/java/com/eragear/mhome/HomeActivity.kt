package com.eragear.mhome

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.data.apps.LaunchableAppsSource
import com.eragear.mhome.data.buttons.ButtonRemapStore
import com.eragear.mhome.data.buttons.RemoteButtonService
import com.eragear.mhome.data.inputs.TvInput
import com.eragear.mhome.data.inputs.TvInputsSource
import com.eragear.mhome.data.prefs.HomePrefs
import com.eragear.mhome.data.tv.TvProviderSource
import com.eragear.mhome.data.youtube.YouTubeWatchNextSource
import com.eragear.mhome.launch.ContentLauncher
import com.eragear.mhome.ui.home.HomeActions
import com.eragear.mhome.ui.home.HomeContent
import com.eragear.mhome.ui.home.HomeItem
import com.eragear.mhome.ui.home.HomeScreen
import com.eragear.mhome.ui.home.HomeViewModel
import com.eragear.mhome.ui.theme.HomeTheme

class HomeActivity : ComponentActivity(), HomeActions {

    private val viewModel: HomeViewModel by viewModels {
        val density = resources.displayMetrics.density
        HomeViewModel.Factory(
            // Banners show at 196 × 110 dp (app menu, Apps tab); round icons at 76 dp, 1.1× when focused.
            apps = LaunchableAppsSource(
                packageManager = packageManager,
                selfPackage = packageName,
                bannerSizePx = (196 * density).toInt() to (110 * density).toInt(),
                iconSizePx = (84 * density).toInt(),
            ),
            tvProvider = TvProviderSource(contentResolver),
            youtubeWatchNext = YouTubeWatchNextSource(applicationContext),
            inputs = TvInputsSource(applicationContext),
            prefs = HomePrefs(getSharedPreferences(Prefs, MODE_PRIVATE)),
            buttons = ButtonRemapStore(applicationContext),
            hasListingsPermission = ::hasListingsPermission,
            isButtonServiceEnabled = { RemoteButtonService.isEnabled(applicationContext) },
        )
    }

    private val launcher by lazy { ContentLauncher(this) }

    private val requestListings = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // As the default home there is nothing behind us; opened from the app row, Back exits as usual.
        if (intent?.hasCategory(Intent.CATEGORY_HOME) == true) {
            onBackPressedDispatcher.addCallback(this) { }
        }
        setContent { HomeTheme { HomeScreen(viewModel, this) } }
        if (!hasListingsPermission()) askForListings(userAction = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed while already home: go back to the first card, like any launcher.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.requestJumpToStart()
    }

    override fun onResume() {
        super.onResume()
        // Other apps update their rows while we are in the background.
        viewModel.refresh()
    }

    override fun open(item: HomeItem, content: HomeContent) {
        val opened = when (item) {
            is HomeItem.App -> launcher.openApp(item.app)
            // Handled by the screen (it starts "pick an app to move", or opens the rows panel).
            HomeItem.Reorder, HomeItem.CustomizeRows, HomeItem.ButtonRemap -> true
            HomeItem.AddApp -> launcher.openStore()
            is HomeItem.Shortcut -> launcher.openProgram(item.packageName, item.uri, appLinkUri = null, app = content.app(item.packageName))
            is HomeItem.Continue -> item.program.let {
                launcher.openProgram(it.packageName, it.intentUri, appLinkUri = null, app = content.app(it.packageName))
            }
            is HomeItem.Program -> item.program.let {
                launcher.openProgram(it.packageName, it.intentUri, item.channel.appLinkUri, content.app(it.packageName))
            }
            HomeItem.GrantPermission -> askForListings(userAction = true).let { true }
            is HomeItem.ProviderError -> viewModel.refresh().let { true }
        }
        if (!opened) toast("Không mở được nội dung này")
    }

    override fun openSettings() {
        if (!launcher.openSettings()) toast("Không mở được Cài đặt")
    }

    override fun openSearch() {
        if (!launcher.openSearch()) toast("Không mở được Tìm kiếm")
    }

    override fun openStorePage(app: LaunchableApp) {
        if (!launcher.openStorePage(app.packageName)) toast("Không có cửa hàng ứng dụng nào mở được trang này")
    }

    override fun openAppInfo(app: LaunchableApp) {
        if (!launcher.openAppInfo(app.packageName)) toast("Không mở được thông tin ứng dụng")
    }

    override fun moveApp(app: LaunchableApp, delta: Int) = viewModel.moveApp(app.packageName, delta)

    override fun moveRow(key: String, delta: Int) = viewModel.moveRow(key, delta)

    override fun setRowHidden(key: String, hidden: Boolean) = viewModel.setRowHidden(key, hidden)

    override fun setButtonMapping(keyCode: Int, label: String, targetPackage: String) =
        viewModel.setButtonMapping(keyCode, label, targetPackage)

    override fun removeButtonMapping(keyCode: Int) = viewModel.removeButtonMapping(keyCode)

    override fun openAccessibilitySettings() {
        if (!launcher.openAccessibilitySettings()) toast("Không mở được Cài đặt Trợ năng")
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    override fun openInput(input: TvInput) {
        if (!launcher.openInput(input.id)) toast("Không chuyển được sang ${input.label}")
    }

    /**
     * After a second "Deny" Android stops showing the dialog and answers "denied" at once, so the
     * only way left is the app's settings page. That page only opens when the user asked for it.
     */
    private fun askForListings(userAction: Boolean) {
        val prefs = getSharedPreferences(Prefs, MODE_PRIVATE)
        val askedBefore = prefs.getBoolean(AskedListings, false)
        if (askedBefore && !shouldShowRequestPermissionRationale(ReadTvListings)) {
            if (userAction) {
                val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                runCatching { startActivity(details.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            return
        }
        prefs.edit { putBoolean(AskedListings, true) }
        requestListings.launch(ReadTvListings)
    }

    private fun hasListingsPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, ReadTvListings) == PackageManager.PERMISSION_GRANTED

    private companion object {
        // String literal: Manifest.permission.READ_TV_LISTINGS is only exposed in newer SDK stubs.
        const val ReadTvListings = "android.permission.READ_TV_LISTINGS"
        const val Prefs = "mhome"
        const val AskedListings = "asked_read_tv_listings"
    }
}
