package com.XiaoBaiAccount.mobile.ui.component.preference

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.XiaoBaiAccount.mobile.UiSettings
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun PreferenceList(
    modifier: Modifier = Modifier,
    settings: UiSettings,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val spacing = if (settings.compactMode) 8.dp else 12.dp
    val listContent: @Composable () -> Unit = {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(
                top = spacing,
                bottom = if (settings.floatingBottomBar) 104.dp else 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
    if (onRefresh == null) {
        Box(modifier = modifier.fillMaxSize()) {
            listContent()
        }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize(),
        ) {
            listContent()
        }
    }
}

@Composable
fun MiuixCard(settings: UiSettings, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (settings.listAnimation) Modifier.animateContentSize() else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
            content = content,
        )
    }
}

@Composable
fun HeroCard(title: String, summary: String, icon: ImageVector) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MiuixTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = MiuixTheme.colorScheme.onBackground)
                Text(summary, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        }
    }
}

@Composable
fun PreferenceRow(
    icon: ImageVector,
    title: String,
    summary: String = "",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MiuixTheme.colorScheme.onBackground)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = MiuixTheme.colorScheme.onBackground)
            if (summary.isNotBlank()) {
                Text(summary, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun MiuixArrowPreference(
    icon: ImageVector,
    title: String,
    summary: String = "",
    onClick: () -> Unit,
) {
    if (summary.isBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = title, tint = MiuixTheme.colorScheme.onBackground)
            Spacer(Modifier.width(14.dp))
            Text(title, color = MiuixTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        return
    }
    ArrowPreference(
        title = title,
        summary = summary,
        startAction = {
            Icon(
                icon,
                modifier = Modifier.padding(end = 6.dp),
                contentDescription = title,
                tint = MiuixTheme.colorScheme.onBackground,
            )
        },
        onClick = onClick,
    )
}

@Composable
fun MiuixSwitchPreference(
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SwitchPreference(
        title = title,
        summary = summary,
        startAction = {
            Icon(
                icon,
                modifier = Modifier.padding(end = 6.dp),
                contentDescription = title,
                tint = MiuixTheme.colorScheme.onBackground,
            )
        },
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
fun MiuixDropdownPreference(
    icon: ImageVector,
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    OverlayDropdownPreference(
        title = title,
        items = options,
        selectedIndex = selectedIndex,
        startAction = {
            Icon(
                icon,
                modifier = Modifier.padding(end = 6.dp),
                contentDescription = title,
                tint = MiuixTheme.colorScheme.onBackground,
            )
        },
        onSelectedIndexChange = onSelected,
    )
}

@Composable
fun FieldRow(icon: ImageVector, label: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MiuixTheme.colorScheme.onBackground)
            Spacer(Modifier.width(12.dp))
            Text(label, color = MiuixTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
fun PrimaryActionButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val contentColor = if (enabled) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            color = MiuixTheme.colorScheme.primary,
            contentColor = MiuixTheme.colorScheme.onPrimary,
            disabledColor = MiuixTheme.colorScheme.surfaceVariant,
            disabledContentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = contentColor)
    }
}
