package com.XiaoBaiAccount.mobile.ui.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.component.FloatingBottomBar
import com.XiaoBaiAccount.mobile.ui.component.FloatingBottomBarItem
import com.XiaoBaiAccount.mobile.ui.i18n.t
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AccountBottomBar(
    tabs: List<AccountTab>,
    selectedIndex: Int,
    settings: UiSettings,
    backdrop: Backdrop?,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (settings.floatingBottomBar && backdrop != null) {
        FloatingAccountBottomBar(
            tabs = tabs,
            selectedIndex = selectedIndex,
            settings = settings,
            backdrop = backdrop,
            onSelected = onSelected,
            modifier = modifier,
        )
    } else {
        NavigationBar(
            modifier = modifier.fillMaxWidth(),
            color = if (settings.blur) MiuixTheme.colorScheme.surface.copy(alpha = 0.88f) else MiuixTheme.colorScheme.surface,
        ) {
            tabs.forEachIndexed { index, tab ->
                NavigationBarItem(
                    modifier = Modifier.weight(1f),
                    icon = tab.icon,
                    label = t(tab.labelKey),
                    selected = selectedIndex == index,
                    onClick = { onSelected(index) },
                )
            }
        }
    }
}

@Composable
private fun FloatingAccountBottomBar(
    tabs: List<AccountTab>,
    selectedIndex: Int,
    settings: UiSettings,
    backdrop: Backdrop,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    FloatingBottomBar(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 20.dp)
            .padding(bottom = bottomPadding + 12.dp),
        selectedIndex = { selectedIndex },
        onSelected = onSelected,
        backdrop = backdrop,
        tabsCount = tabs.size,
        isBlurEnabled = settings.liquidGlass,
    ) {
        FloatingAccountBottomBarItems(tabs, onSelected)
    }
}

@Composable
private fun RowScope.FloatingAccountBottomBarItems(
    tabs: List<AccountTab>,
    onSelected: (Int) -> Unit,
) {
    tabs.forEachIndexed { index, tab ->
        FloatingBottomBarItem(
            onClick = { onSelected(index) },
            modifier = Modifier.defaultMinSize(minWidth = 76.dp),
        ) {
            Icon(
                tab.icon,
                contentDescription = t(tab.labelKey),
                tint = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                t(tab.labelKey),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
        }
    }
}
