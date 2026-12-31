package org.fossify.math.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import org.fossify.commons.compose.extensions.enableEdgeToEdgeSimple
import org.fossify.math.helpers.EXTRA_CONVERTER_KEY
import org.fossify.math.helpers.converters.Converter
import org.fossify.math.ui.converter.UnitConverterPickerScreen
import org.fossify.math.ui.theme.CalculatorAppThemeSurface

class UnitConverterPickerActivity : SimpleActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdgeSimple()
        setContent {
            CalculatorAppThemeSurface {
                KeepScreenOnIfEnabled()
                UnitConverterPickerScreen(
                    onBack = ::finish,
                    onSelectConverter = ::openConverter,
                )
            }
        }
    }

    private fun openConverter(converter: Converter) {
        startActivity(
            Intent(this, UnitConverterActivity::class.java).putExtra(
                EXTRA_CONVERTER_KEY,
                converter.key,
            )
        )
    }
}
