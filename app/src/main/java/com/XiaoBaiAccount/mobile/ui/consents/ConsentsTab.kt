package com.XiaoBaiAccount.mobile.ui.consents

import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import com.XiaoBaiAccount.mobile.AppState
import com.XiaoBaiAccount.mobile.AppViewModel
import com.XiaoBaiAccount.mobile.UiSettings
import com.XiaoBaiAccount.mobile.ui.component.preference.HeroCard
import com.XiaoBaiAccount.mobile.ui.component.preference.PreferenceList
import com.XiaoBaiAccount.mobile.ui.i18n.t

@Composable
fun ConsentsTab(state: AppState, vm: AppViewModel, settings: UiSettings) {
    PreferenceList(settings = settings, isRefreshing = state.loading, onRefresh = vm::refresh) {
        if (state.consents.isEmpty()) {
            item {
                HeroCard(
                    title = t("consents.emptyTitle"),
                    summary = t("consents.emptySummary"),
                    icon = Icons.Rounded.Widgets,
                )
            }
        }
        items(state.consents) { consent ->
            ConsentCard(consent, onRevoke = { vm.revokeConsent(consent.id) }, settings = settings)
        }
    }
}
