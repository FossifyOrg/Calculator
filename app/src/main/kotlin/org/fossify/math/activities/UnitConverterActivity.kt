package org.fossify.math.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.math.di.appContainer
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.ui.converter.UnitConverterScreen
import org.fossify.math.ui.theme.CalculatorAppThemeSurface
import org.fossify.math.viewmodels.UnitConverterViewModel

class UnitConverterActivity : SimpleActivity() {
    private val preferences by lazy { appContainer.config }
    private val viewModel by viewModels<UnitConverterViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()
        setContent {
            CalculatorAppThemeSurface {
                KeepScreenOnIfEnabled()
                val state by viewModel.state.collectAsStateWithLifecycle()
                val vibrateOnButtonPress by preferences.vibrateOnButtonPressFlow
                    .collectAsStateWithLifecycle(preferences.vibrateOnButtonPress)
                val configuration = LocalConfiguration.current
                val formatter = remember(configuration.locales[0]) {
                    CalculatorNumberFormatter.forLocale(configuration.locales[0])
                }
                UnitConverterScreen(
                    state = state,
                    formatter = formatter,
                    vibrateOnButtonPress = vibrateOnButtonPress,
                    onBack = ::finish,
                    onSelectSource = viewModel::selectSource,
                    onEditTop = viewModel::editTop,
                    onEditBottom = viewModel::editBottom,
                    onSelectTopUnit = viewModel::selectTopUnit,
                    onSelectBottomUnit = viewModel::selectBottomUnit,
                    onSwap = viewModel::swap,
                    onKey = viewModel::key,
                )
            }
        }
    }
}
