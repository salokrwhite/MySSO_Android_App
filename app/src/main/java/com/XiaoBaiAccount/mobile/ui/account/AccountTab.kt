package com.XiaoBaiAccount.mobile.ui.account

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets

enum class AccountTab(val labelKey: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Profile("nav.profile", Icons.Rounded.Badge),
    Security("nav.security", Icons.Rounded.Security),
    Consents("nav.access", Icons.Rounded.Widgets),
    Settings("nav.settings", Icons.Rounded.Settings),
}
