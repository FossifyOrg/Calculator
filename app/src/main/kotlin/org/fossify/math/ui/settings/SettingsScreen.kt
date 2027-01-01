package org.fossify.math.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import org.fossify.commons.compose.extensions.BooleanPreviewParameterProvider
import org.fossify.commons.compose.extensions.MyDevices
import org.fossify.commons.compose.lists.SimpleColumnScaffold
import org.fossify.commons.compose.settings.PurchaseThankYouPreference
import org.fossify.commons.compose.settings.SettingsGroup
import org.fossify.commons.compose.settings.SettingsHorizontalDivider
import org.fossify.commons.compose.settings.SettingsPreferenceComponent
import org.fossify.commons.compose.settings.SettingsSwitchComponent
import org.fossify.commons.compose.settings.SettingsTitleTextComponent
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.math.R

@Composable
internal fun SettingsScreen(
    goBack: () -> Unit,
    customizeColors: () -> Unit,
    customizeWidgetColors: () -> Unit,
    preventPhoneFromSleeping: Boolean,
    onPreventPhoneFromSleeping: (Boolean) -> Unit,
    vibrateOnButtonPress: Boolean,
    onVibrateOnButtonPress: (Boolean) -> Unit,
    showLiveResult: Boolean,
    onShowLiveResult: (Boolean) -> Unit,
    isUseEnglishEnabled: Boolean,
    isUseEnglishChecked: Boolean,
    onUseEnglishPress: (Boolean) -> Unit,
    onSetupLanguagePress: () -> Unit,
    showCheckmarksOnSwitches: Boolean,
    displayLanguage: String
) {
    SimpleColumnScaffold(
        title = stringResource(id = org.fossify.commons.R.string.settings),
        goBack = goBack
    ) {
        SettingsGroup(title = {
            SettingsTitleTextComponent(text = stringResource(id = org.fossify.commons.R.string.color_customization))
        }) {
            SettingsPreferenceComponent(
                label = stringResource(id = org.fossify.commons.R.string.customize_colors),
                doOnPreferenceClick = customizeColors
            )
            SettingsPreferenceComponent(
                label = stringResource(id = org.fossify.commons.R.string.customize_widget_colors),
                doOnPreferenceClick = customizeWidgetColors
            )
        }
        SettingsHorizontalDivider()
        SettingsGroup(title = {
            SettingsTitleTextComponent(text = stringResource(id = org.fossify.commons.R.string.general_settings))
        }) {
            PurchaseThankYouPreference()
            if (isUseEnglishEnabled) {
                SettingsSwitchComponent(
                    label = stringResource(id = org.fossify.commons.R.string.use_english_language),
                    initialValue = isUseEnglishChecked,
                    onChange = onUseEnglishPress,
                    showCheckmark = showCheckmarksOnSwitches
                )
            }
            if (isTiramisuPlus()) {
                SettingsPreferenceComponent(
                    label = stringResource(id = org.fossify.commons.R.string.language),
                    value = displayLanguage,
                    doOnPreferenceClick = onSetupLanguagePress,
                )
            }
            SettingsSwitchComponent(
                label = stringResource(id = R.string.show_live_result),
                initialValue = showLiveResult,
                onChange = onShowLiveResult,
                showCheckmark = showCheckmarksOnSwitches
            )
            SettingsSwitchComponent(
                label = stringResource(id = R.string.vibrate_on_button_press),
                initialValue = vibrateOnButtonPress,
                onChange = onVibrateOnButtonPress,
                showCheckmark = showCheckmarksOnSwitches
            )
            SettingsSwitchComponent(
                label = stringResource(id = org.fossify.commons.R.string.prevent_phone_from_sleeping),
                initialValue = preventPhoneFromSleeping,
                onChange = onPreventPhoneFromSleeping,
                showCheckmark = showCheckmarksOnSwitches
            )
        }
    }
}

@MyDevices
@Composable
@Suppress("UnusedPrivateMember")
private fun SettingsScreenPreview(
    @PreviewParameter(BooleanPreviewParameterProvider::class) showCheckmarksOnSwitches: Boolean
) {
    AppThemeSurface {
        SettingsScreen(
            goBack = {},
            customizeColors = {},
            customizeWidgetColors = {},
            preventPhoneFromSleeping = false,
            onPreventPhoneFromSleeping = {},
            vibrateOnButtonPress = false,
            onVibrateOnButtonPress = {},
            showLiveResult = true,
            onShowLiveResult = {},
            isUseEnglishEnabled = false,
            isUseEnglishChecked = false,
            onUseEnglishPress = {},
            onSetupLanguagePress = {},
            displayLanguage = "English",
            showCheckmarksOnSwitches = showCheckmarksOnSwitches
        )
    }
}
