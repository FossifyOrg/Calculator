package org.fossify.math.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.fossify.commons.extensions.getContrastColor
import org.fossify.math.R
import org.fossify.math.domain.CalculatorState
import org.fossify.math.domain.EvaluationResult
import org.fossify.math.helpers.CalculatorWidget
import java.math.BigDecimal

@Composable
fun WidgetConfigureScreen(
    state: WidgetAppearanceState,
    onBackgroundColor: () -> Unit,
    onTextColor: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorPickerSize = dimensionResource(org.fossify.commons.R.dimen.widget_colorpicker_size)
    val controlRowHeight = colorPickerSize + 4.dp
    val minimumPreviewHeight = 384.dp * LocalDensity.current.fontScale
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        val previewHeight = (maxHeight - controlRowHeight * 2 - 16.dp).coerceAtLeast(minimumPreviewHeight)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            WidgetPreview(
                state, Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(controlRowHeight),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorSwatch(
                    label = stringResource(org.fossify.commons.R.string.background_color),
                    color = state.backgroundColor,
                    onClick = onBackgroundColor,
                )
                OpacitySlider(state.opacity, onOpacityChange, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(controlRowHeight),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorSwatch(
                    label = stringResource(org.fossify.commons.R.string.text_color),
                    color = state.textColor,
                    onClick = onTextColor,
                )
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .height(colorPickerSize)
                        .widthIn(min = 64.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Text(stringResource(org.fossify.commons.R.string.ok), fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun WidgetPreview(state: WidgetAppearanceState, modifier: Modifier = Modifier) {
    val calculation = remember {
        CalculatorState(
            expression = "15×5",
            preview = EvaluationResult.Success(BigDecimal("75"), "75", null),
        )
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            CalculatorWidget.create(context, calculation, state).apply(context, null)
        },
        update = { view ->
            CalculatorWidget.create(view.context, calculation, state).reapply(view.context, view)
        },
    )
}

@Composable
private fun OpacitySlider(opacity: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.widget_opacity)
    val primary = MaterialTheme.colorScheme.primary
    val colors = SliderDefaults.colors(
        thumbColor = primary,
        activeTrackColor = primary,
        inactiveTrackColor = primary.copy(alpha = 0.3f),
    )
    Slider(
        value = opacity,
        onValueChange = onChange,
        modifier = modifier
            .height(dimensionResource(org.fossify.commons.R.dimen.widget_colorpicker_size))
            .background(Color.White, RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp)
            .semantics { contentDescription = description },
        colors = colors,
        thumb = {
            Box(
                Modifier
                    .size(20.dp)
                    .background(primary, CircleShape)
            )
        },
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                modifier = Modifier.height(4.dp),
                colors = colors,
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp,
            )
        },
    )
}

@Composable
private fun ColorSwatch(label: String, color: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(2.dp)
            .size(dimensionResource(org.fossify.commons.R.dimen.widget_colorpicker_size))
            .clip(CircleShape)
            .background(Color(color))
            .border(1.dp, Color(color.getContrastColor()).copy(alpha = 0.5f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    )
}
