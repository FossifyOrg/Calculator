package org.fossify.math.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.helpers.IS_CUSTOMIZING_COLORS
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.math.di.appContainer
import org.fossify.math.extensions.updateWidgets
import org.fossify.math.ui.settings.SettingsScreen
import org.fossify.math.ui.theme.CalculatorAppThemeSurface
import java.util.Locale

class SettingsActivity : SimpleActivity() {

    private val preferences by lazy { appContainer.config }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()
        setContent {
            CalculatorAppThemeSurface {
                val preventPhoneFromSleeping by preferences.preventPhoneFromSleepingFlow
                    .collectAsStateWithLifecycle(preferences.preventPhoneFromSleeping)
                val vibrateOnButtonPress by preferences.vibrateOnButtonPressFlow
                    .collectAsStateWithLifecycle(preferences.vibrateOnButtonPress)
                val showLiveResult by preferences.showLiveResultFlow
                    .collectAsStateWithLifecycle(preferences.showLiveResult)
                val wasUseEnglishToggled by preferences.wasUseEnglishToggledFlow
                    .collectAsStateWithLifecycle(preferences.wasUseEnglishToggled)
                val useEnglish by preferences.useEnglishFlow
                    .collectAsStateWithLifecycle(preferences.useEnglish)
                val showCheckmarksOnSwitches by preferences.showCheckmarksOnSwitchesFlow
                    .collectAsStateWithLifecycle(initialValue = preferences.showCheckmarksOnSwitches)
                val locale = LocalConfiguration.current.locales[0]
                val isUseEnglishEnabled = !isTiramisuPlus() &&
                        (wasUseEnglishToggled || locale.language != Locale.ENGLISH.language)
                SettingsScreen(
                    displayLanguage = locale.getDisplayLanguage(locale),
                    goBack = ::finish,
                    customizeColors = ::startCustomizationActivity,
                    customizeWidgetColors = ::setupCustomizeWidgetColors,
                    preventPhoneFromSleeping = preventPhoneFromSleeping,
                    onPreventPhoneFromSleeping = preferences::preventPhoneFromSleeping::set,
                    vibrateOnButtonPress = vibrateOnButtonPress,
                    onVibrateOnButtonPress = preferences::vibrateOnButtonPress::set,
                    showLiveResult = showLiveResult,
                    onShowLiveResult = {
                        preferences.showLiveResult = it
                        updateWidgets()
                    },
                    isUseEnglishEnabled = isUseEnglishEnabled,
                    isUseEnglishChecked = useEnglish,
                    onUseEnglishPress = { isChecked ->
                        preferences.useEnglish = isChecked
                        updateWidgets()
                        AppCompatDelegate.setApplicationLocales(
                            if (isChecked) {
                                LocaleListCompat.forLanguageTags(Locale.ENGLISH.toLanguageTag())
                            } else {
                                LocaleListCompat.getEmptyLocaleList()
                            }
                        )
                    },
                    onSetupLanguagePress = ::setupLanguage,
                    showCheckmarksOnSwitches = showCheckmarksOnSwitches,
                )
            }
        }
    }

    private fun setupCustomizeWidgetColors() {
        Intent(this, WidgetConfigureActivity::class.java).apply {
            putExtra(IS_CUSTOMIZING_COLORS, true)
            startActivity(this)
        }
    }

    private fun setupLanguage() {
        if (isTiramisuPlus()) {
            launchChangeAppLanguageIntent()
        }
    }
}
