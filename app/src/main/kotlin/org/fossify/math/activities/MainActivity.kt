package org.fossify.math.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.emptyFlow
import org.fossify.commons.compose.extensions.appLaunchedCompose
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.commons.extensions.checkAppIconColor
import org.fossify.commons.extensions.launchMoreAppsFromUsIntent
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.LICENSE_EXACT_MATH
import org.fossify.commons.models.FAQItem
import org.fossify.math.BuildConfig
import org.fossify.math.R
import org.fossify.math.di.appContainer
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.models.expressionForReuse
import org.fossify.math.models.resultForReuse
import org.fossify.math.models.trigAngleUnit
import org.fossify.math.ui.calculator.CalculatorScreen
import org.fossify.math.ui.theme.CalculatorAppThemeSurface

class MainActivity : SimpleActivity() {
    private val preferences by lazy { appContainer.config }

    private val calculator get() = appContainer.calculator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appLaunchedCompose(BuildConfig.APPLICATION_ID)
        checkAppIconColor()
        enableEdgeToEdgeSimple()
        setContent {
            CalculatorAppThemeSurface {
                KeepScreenOnIfEnabled()
                val calculatorState by calculator.state.collectAsStateWithLifecycle()
                val showLiveResult by preferences.showLiveResultFlow.collectAsStateWithLifecycle(
                    initialValue = preferences.showLiveResult,
                )
                val vibrateOnButtonPress by preferences.vibrateOnButtonPressFlow.collectAsStateWithLifecycle(
                    initialValue = preferences.vibrateOnButtonPress,
                )
                val configuration = LocalConfiguration.current
                val formatter = remember(configuration.locales[0]) {
                    CalculatorNumberFormatter.forLocale(configuration.locales[0])
                }
                var showHistory by rememberSaveable { mutableStateOf(false) }
                val history by (if (showHistory) calculator.history else emptyFlow())
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                CalculatorScreen(
                    calculatorState = calculatorState,
                    history = history,
                    showLiveResult = showLiveResult,
                    vibrateOnButtonPress = vibrateOnButtonPress,
                    showHistory = showHistory,
                    showMoreApps = resources.getBoolean(
                        org.fossify.commons.R.bool.is_google_play_build
                    ),
                    formatter = formatter,
                    onCalculatorAction = calculator::dispatch,
                    onShowHistory = { showHistory = true },
                    onDismissHistory = { showHistory = false },
                    onClearHistory = calculator::clearHistory,
                    onUseHistoryExpression = { item ->
                        val expression = item.expressionForReuse()
                        if (expression == null) {
                            toast(R.string.legacy_history_number_format)
                        } else {
                            calculator.dispatch(
                                CalculatorAction.UseHistoryExpression(
                                    expression,
                                    item.trigAngleUnit,
                                ),
                            )
                            showHistory = false
                        }
                    },
                    onInsertHistoryResult = { item ->
                        val result = item.resultForReuse()
                        if (result == null) {
                            toast(R.string.legacy_history_number_format)
                        } else {
                            calculator.dispatch(
                                CalculatorAction.InsertHistoryResult(
                                    result,
                                    if (item.angleUnit == null) result else item.formula,
                                    item.angleUnit,
                                ),
                            )
                            showHistory = false
                        }
                    },
                    onOpenConverter = ::launchUnitConverter,
                    onSettings = ::launchSettings,
                    onAbout = ::launchAbout,
                    onMoreApps = ::launchMoreAppsFromUsIntent,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        calculator.save()
    }

    private fun launchUnitConverter() {
        startActivity(Intent(this, UnitConverterPickerActivity::class.java))
    }

    private fun launchSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    private fun launchAbout() {
        val faqItems = arrayListOf(
            FAQItem(
                title = org.fossify.commons.R.string.faq_1_title_commons,
                text = org.fossify.commons.R.string.faq_1_text_commons,
            ),
            FAQItem(
                title = org.fossify.commons.R.string.faq_4_title_commons,
                text = org.fossify.commons.R.string.faq_4_text_commons,
            ),
        )
        if (resources.getBoolean(org.fossify.commons.R.bool.is_google_play_build)) {
            faqItems += FAQItem(
                title = org.fossify.commons.R.string.faq_2_title_commons,
                text = org.fossify.commons.R.string.faq_2_text_commons,
            )
            faqItems += FAQItem(
                title = org.fossify.commons.R.string.faq_6_title_commons,
                text = org.fossify.commons.R.string.faq_6_text_commons,
            )
        }
        startAboutActivity(
            appNameId = R.string.app_name,
            licenseMask = LICENSE_EXACT_MATH,
            versionName = BuildConfig.VERSION_NAME,
            faqItems = faqItems,
            showFAQBeforeMail = true,
        )
    }
}
