package com.XiaoBaiAccount.mobile.ui.app

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.XiaoBaiAccount.mobile.AppViewModel
import com.XiaoBaiAccount.mobile.BuildConfig
import com.XiaoBaiAccount.mobile.GuestLocaleStore
import com.XiaoBaiAccount.mobile.MySSOTheme
import com.XiaoBaiAccount.mobile.QrCaptureActivity
import com.XiaoBaiAccount.mobile.UiPreferences
import com.XiaoBaiAccount.mobile.ui.account.AccountShell
import com.XiaoBaiAccount.mobile.ui.i18n.AppI18nProvider
import com.XiaoBaiAccount.mobile.ui.qr.QRConfirmDialog
import com.XiaoBaiAccount.mobile.ui.security.CaptchaDialog
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import top.yukonga.miuix.kmp.basic.Scaffold

@Composable
fun MySSOApp(vm: AppViewModel = viewModel()) {
    val context = LocalContext.current
    val activity = context as? Activity
    val state by vm.state.collectAsState()
    var uiSettings by remember { mutableStateOf(UiPreferences(context).read()) }
    val uiPrefs = remember(context) { UiPreferences(context) }
    val guestLocaleStore = remember(context) { GuestLocaleStore(context) }
    var guestLocale by remember { mutableStateOf(guestLocaleStore.read()) }
    var versionExpiredDismissed by remember(state.settings.appCurrentVersionCode) { mutableStateOf(false) }
    var handledUpdatePromptAt by remember { mutableStateOf(0L) }
    val updatePromptRequested = state.updatePromptRequestedAt > handledUpdatePromptAt
    val scanOptions = remember {
        ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setCaptureActivity(QrCaptureActivity::class.java)
            .setOrientationLocked(true)
            .setBeepEnabled(false)
            .setPrompt("")
    }
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let(vm::onQrScanned)
    }
    val permissionLauncher = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        if (granted) scanLauncher.launch(scanOptions)
    }

    val navigationEventDispatcherOwner = rememberNavigationEventDispatcherOwner(parent = null)
    CompositionLocalProvider(
        LocalNavigationEventDispatcherOwner provides navigationEventDispatcherOwner,
    ) {
        AppI18nProvider(state.user?.preferredLocale ?: guestLocale.takeIf { it.isNotBlank() }) {
            MySSOTheme(uiSettings) {
                Scaffold {
                    AccountShell(
                        state = state,
                        vm = vm,
                        uiSettings = uiSettings,
                        onUpdateSettings = { transform ->
                            uiSettings = uiPrefs.save(transform(uiSettings))
                        },
                        onGuestLocaleChange = { locale ->
                            guestLocale = guestLocaleStore.save(locale)
                        },
                        onScan = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    )
                    QRConfirmDialog(state = state, onConfirm = vm::confirmQr)
                    if (state.settings.appCurrentVersionCode > BuildConfig.VERSION_CODE && (!versionExpiredDismissed || updatePromptRequested)) {
                        AppVersionExpiredDialog(
                            state = state,
                            onDownload = vm::downloadLatestApp,
                            onDismiss = {
                                handledUpdatePromptAt = state.updatePromptRequestedAt
                                if (state.settings.appForceUpdate) {
                                    activity?.finishAndRemoveTask()
                                } else {
                                    versionExpiredDismissed = true
                                }
                            },
                        )
                    }
                    CaptchaDialog(
                        challenge = state.captchaChallenge,
                        onConfirm = vm::submitCaptcha,
                        onCancel = vm::clearCaptcha,
                    )
                }
            }
        }
    }
}
