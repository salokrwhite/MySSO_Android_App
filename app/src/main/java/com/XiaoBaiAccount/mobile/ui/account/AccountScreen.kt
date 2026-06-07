package com.XiaoBaiAccount.mobile.ui.account

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.AppViewModel
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.consents.ConsentsTab
import com.XiaoBaiAccount.mobile.ui.component.preference.MessageCard
import com.XiaoBaiAccount.mobile.ui.profile.ProfileTab
import com.XiaoBaiAccount.mobile.ui.security.SecurityTab
import com.XiaoBaiAccount.mobile.ui.settings.SettingsTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AccountScreen(
    state: AppState,
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    settings: UiSettings,
    onUpdateSettings: ((UiSettings) -> UiSettings) -> Unit,
) {
    val tabs = AccountTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(pagerState.currentPage) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.targetPage }
            .distinctUntilChanged()
            .collectLatest { page -> selectedTab = page }
    }
    val useLiquidGlass = settings.floatingBottomBar && settings.liquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2

    Box(modifier.fillMaxSize()) {
        if (useLiquidGlass) {
            val surfaceColor = MiuixTheme.colorScheme.surface
            val backdrop = rememberLayerBackdrop {
                drawRect(surfaceColor)
                drawContent()
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            ) { page ->
                AccountPage(tabs[page], state, vm, settings, onUpdateSettings)
            }

            AccountBottomBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                settings = settings,
                backdrop = backdrop,
                onSelected = { index ->
                    selectedTab = index
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                AccountPage(tabs[page], state, vm, settings, onUpdateSettings)
            }

            AccountBottomBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                settings = settings.copy(floatingBottomBar = false, liquidGlass = false),
                backdrop = null,
                onSelected = { index ->
                    selectedTab = index
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (state.error.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                MessageCard(state.error, settings)
            }
        }
    }
}

@Composable
private fun AccountPage(
    tab: AccountTab,
    state: AppState,
    vm: AppViewModel,
    settings: UiSettings,
    onUpdateSettings: ((UiSettings) -> UiSettings) -> Unit,
) {
    when (tab) {
        AccountTab.Profile -> ProfileTab(state, vm, settings)
        AccountTab.Security -> SecurityTab(state, vm, settings)
        AccountTab.Consents -> ConsentsTab(state, vm, settings)
        AccountTab.Settings -> SettingsTab(settings, onUpdateSettings, vm::checkForUpdate)
    }
}
