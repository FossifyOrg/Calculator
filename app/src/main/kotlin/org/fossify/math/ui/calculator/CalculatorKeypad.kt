package org.fossify.math.ui.calculator

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossify.math.R
import org.fossify.math.domain.AngleUnit
import org.fossify.math.domain.CalculatorAction
import org.fossify.math.domain.CalculatorFunction
import org.fossify.math.domain.CalculatorState
import org.fossify.math.ui.copyAction

private val KeySpacing = 6.dp

internal fun gridSize(count: Int, keySize: Dp) = keySize * count + KeySpacing * (count - 1)

internal fun basicGridHeight(width: Dp): Dp {
    val diameter = ((width - KeySpacing * 3) / 4f).coerceAtLeast(0.dp)
    val rows = 5
    return gridSize(rows, diameter)
}

@Composable
internal fun CalculatorKeypad(
    state: CalculatorState,
    scientific: Boolean,
    decimalSeparator: Char,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
    onLocalKey: () -> Unit = {},
    horizontalScientificLayout: Boolean = false,
) {
    val copyValue = state.resultText ?: state.expression
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    var inverse by rememberSaveable { mutableStateOf(false) }
    var hyperbolic by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier = modifier) {
        val modeTransition = updateTransition(
            targetState = scientific,
            label = "scientificKeypad",
        )
        val scientificProgress by modeTransition.animateFloat(
            transitionSpec = { tween(durationMillis = 160) },
            label = "scientificScale",
        ) { visible ->
            if (visible) 1f else 0f
        }
        val keepScientificContent = modeTransition.currentState || modeTransition.targetState
        val keySize = if (horizontalScientificLayout) {
            ((maxWidth - KeySpacing * 7) / 8f).coerceAtLeast(0.dp)
        } else {
            (maxHeight - KeySpacing * 7) / 8f
        }
        val expandedSize = gridSize(3, keySize)
        val expansion by modeTransition.animateFloat(
            transitionSpec = { tween(durationMillis = 220, easing = FastOutSlowInEasing) },
            label = "scientificSize",
        ) { if (it) 1f else 0f }
        val scientificSize = expandedSize * expansion
        val scientificGap = KeySpacing * expansion
        val rows = if (horizontalScientificLayout) 4f else 5f + 3f * expansion
        val rowHeight = (maxHeight + KeySpacing) / rows - KeySpacing
        val keyScale = ((rowHeight.value - 36f) / 20f).coerceIn(0f, 1f)

        val scientificRows: @Composable (Modifier) -> Unit = { panel ->
            ScientificRows(
                angleUnit = state.angleUnit,
                page = ScientificPage.entries[pageIndex],
                inverse = inverse,
                hyperbolic = hyperbolic,
                keyScale = keyScale,
                columns = if (horizontalScientificLayout) 3 else 4,
                onNextPage = {
                    onLocalKey()
                    pageIndex = (pageIndex + 1) % ScientificPage.entries.size
                },
                onToggleInverse = {
                    onLocalKey()
                    inverse = !inverse
                },
                onToggleHyperbolic = {
                    onLocalKey()
                    hyperbolic = !hyperbolic
                },
                onAction = onAction,
                modifier = panel.graphicsLayer {
                    alpha = scientificProgress
                    scaleX = 0.92f + 0.08f * scientificProgress
                    scaleY = scaleX
                    transformOrigin = if (horizontalScientificLayout) {
                        TransformOrigin(1f, 0.5f)
                    } else {
                        TransformOrigin(0.5f, 1f)
                    }
                    clip = true
                },
            )
        }
        when {
            horizontalScientificLayout -> Row(Modifier.fillMaxSize()) {
                if (keepScientificContent) {
                    Box(
                        Modifier
                            .width(scientificSize)
                            .fillMaxHeight()
                            .clipToBounds()
                            .wrapContentWidth(Alignment.End, unbounded = true),
                    ) {
                        scientificRows(
                            Modifier
                                .width(expandedSize)
                                .fillMaxHeight()
                        )
                    }
                    Spacer(Modifier.width(scientificGap))
                }
                BasicRows(
                    copyValue, decimalSeparator, onAction, keyScale,
                    Modifier
                        .fillMaxHeight()
                        .weight(1f),
                    wideLayout = true,
                )
            }

            keepScientificContent -> Column(Modifier.fillMaxSize()) {
                scientificRows(
                    Modifier
                        .fillMaxWidth()
                        .height(scientificSize)
                        .clipToBounds()
                        .wrapContentHeight(Alignment.Bottom, unbounded = true)
                        .height(expandedSize),
                )
                Spacer(Modifier.height(scientificGap))
                BasicRows(
                    copyValue, decimalSeparator, onAction, keyScale, Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            else -> {
                val gridHeight = basicGridHeight(maxWidth).coerceAtMost(maxHeight)
                Box(Modifier.fillMaxSize()) {
                    BasicRows(
                        copyValue, decimalSeparator, onAction, keyScale,
                        Modifier
                            .fillMaxWidth()
                            .height(gridHeight)
                            .align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScientificRows(
    angleUnit: AngleUnit,
    page: ScientificPage,
    inverse: Boolean,
    hyperbolic: Boolean,
    keyScale: Float,
    columns: Int,
    onNextPage: () -> Unit,
    onToggleInverse: () -> Unit,
    onToggleHyperbolic: () -> Unit,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageNumber = page.ordinal + 1
    val pageCount = ScientificPage.entries.size
    val pageButton = ScientificButtonModel(
        label = "$pageNumber/$pageCount",
        description = stringResource(R.string.next_scientific_page, pageNumber, pageCount),
        onClick = onNextPage,
    )
    val degrees = angleUnit == AngleUnit.DEGREES
    val angleButton = ScientificButtonModel(
        label = stringResource(if (degrees) R.string.degrees_short else R.string.radians_short),
        description = stringResource(if (degrees) R.string.switch_to_radians else R.string.switch_to_degrees),
    ) {
        onAction(CalculatorAction.SetAngleUnit(if (degrees) AngleUnit.RADIANS else AngleUnit.DEGREES))
    }

    @Composable
    fun key(label: String, description: Int, action: CalculatorAction) =
        ScientificButtonModel(label, stringResource(description)) { onAction(action) }

    @Composable
    fun function(label: String, description: Int, function: CalculatorFunction) =
        key(label, description, CalculatorAction.ApplyFunction(function))

    val pi = key("π", R.string.pi_description, CalculatorAction.Constant("π"))
    val e = key("e", R.string.eulers_number_description, CalculatorAction.Constant("e"))
    val buttons = when (page) {
        ScientificPage.COMMON -> {
            val trigButtons = when {
                hyperbolic && inverse -> listOf(
                    function(
                        "sinh⁻¹", R.string.inverse_hyperbolic_sine_description,
                        CalculatorFunction.ASINH,
                    ),
                    function(
                        "cosh⁻¹", R.string.inverse_hyperbolic_cosine_description,
                        CalculatorFunction.ACOSH,
                    ),
                    function(
                        "tanh⁻¹", R.string.inverse_hyperbolic_tangent_description,
                        CalculatorFunction.ATANH,
                    ),
                )

                hyperbolic -> listOf(
                    function("sinh", R.string.hyperbolic_sine_description, CalculatorFunction.SINH),
                    function("cosh", R.string.hyperbolic_cosine_description, CalculatorFunction.COSH),
                    function("tanh", R.string.hyperbolic_tangent_description, CalculatorFunction.TANH),
                )

                inverse -> listOf(
                    function("sin⁻¹", R.string.arcsine_description, CalculatorFunction.ASIN),
                    function("cos⁻¹", R.string.arccosine_description, CalculatorFunction.ACOS),
                    function("tan⁻¹", R.string.arctangent_description, CalculatorFunction.ATAN),
                )

                else -> listOf(
                    function("sin", R.string.sine_description, CalculatorFunction.SIN),
                    function("cos", R.string.cosine_description, CalculatorFunction.COS),
                    function("tan", R.string.tangent_description, CalculatorFunction.TAN),
                )
            }
            val inverseButton = ScientificButtonModel(
                label = stringResource(R.string.second_functions),
                description = stringResource(R.string.inverse_functions_description),
                selected = inverse,
                onClick = onToggleInverse,
            )
            val hyperbolicButton = ScientificButtonModel(
                label = stringResource(R.string.hyperbolic_functions),
                description = stringResource(R.string.hyperbolic_functions_description),
                selected = hyperbolic,
                onClick = onToggleHyperbolic,
            )
            val constantButton = if (inverse) e else pi
            val naturalLogButton = if (inverse) {
                function("eˣ", R.string.exponential_description, CalculatorFunction.EXP)
            } else {
                function("ln", R.string.natural_logarithm_description, CalculatorFunction.LN)
            }
            val commonLogButton = if (inverse) {
                function("10ˣ", R.string.power_of_ten_description, CalculatorFunction.POW10)
            } else {
                function("log", R.string.common_logarithm_description, CalculatorFunction.LOG)
            }
            val squareRootButton = function("√x", R.string.square_root_description, CalculatorFunction.SQRT)
            val squareButton = key("x²", R.string.square_description, CalculatorAction.Square)
            if (columns == 3) {
                listOf(angleButton, inverseButton, hyperbolicButton) + trigButtons + listOf(
                    naturalLogButton, commonLogButton, constantButton,
                    squareRootButton, squareButton, pageButton,
                )
            } else {
                listOf(angleButton, inverseButton, hyperbolicButton, pageButton) + trigButtons + listOf(
                    constantButton, naturalLogButton, commonLogButton, squareRootButton, squareButton,
                )
            }
        }

        ScientificPage.ADVANCED -> {
            val cubeRoot = function("∛x", R.string.cube_root_description, CalculatorFunction.CBRT)
            val nthRoot = key("ʸ√x", R.string.nth_root_description, CalculatorAction.Root)
            val cube = key("x³", R.string.cube_description, CalculatorAction.Cube)
            val power = key("xʸ", R.string.power_description, CalculatorAction.Operator("^"))
            val reciprocal = key("1/x", R.string.reciprocal_description, CalculatorAction.Reciprocal)
            val absolute = function("|x|", R.string.absolute_value_description, CalculatorFunction.ABS)
            val binaryLog = function("log₂", R.string.binary_logarithm_description, CalculatorFunction.LOG2)
            val factorial = key("x!", R.string.factorial_description, CalculatorAction.Factorial)
            if (columns == 3) {
                listOf(
                    cubeRoot, cube, reciprocal,
                    nthRoot, power, absolute,
                    binaryLog, factorial, pi,
                    e, angleButton, pageButton,
                )
            } else {
                listOf(
                    cubeRoot, cube, reciprocal, pageButton,
                    nthRoot, power, absolute, factorial,
                    binaryLog, pi, e, angleButton,
                )
            }
        }
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KeySpacing),
    ) {
        buttons.chunked(columns).forEach { row ->
            KeyRow {
                row.forEach { button ->
                    ScientificKey(button, keyScale)
                }
            }
        }
    }
}

private data class ScientificButtonModel(
    val label: String,
    val description: String,
    val selected: Boolean? = null,
    val onClick: () -> Unit,
)

@Composable
private fun RowScope.ScientificKey(button: ScientificButtonModel, keyScale: Float) {
    FilledTonalButton(
        onClick = button.onClick,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics {
                contentDescription = button.description
                button.selected?.let { this.selected = it }
            },
        shape = RoundedCornerShape(percent = 50),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
        colors = if (button.selected == true) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
    ) {
        CalculatorKeyLabel(button.label, keyScale, 24.sp, FontWeight.Medium)
    }
}

@Composable
internal fun BasicRows(
    copyValue: String,
    decimalSeparator: Char,
    onAction: (CalculatorAction) -> Unit,
    keyScale: Float,
    modifier: Modifier = Modifier,
    wideLayout: Boolean = false,
) {
    @Composable
    fun RowScope.ClearKey() {
        CalculatorKey("AC", KeyRole.FUNCTION, keyScale, stringResource(R.string.all_clear)) {
            onAction(CalculatorAction.Clear)
        }
    }

    @Composable
    fun RowScope.ParenthesesKey() {
        CalculatorKey("( )", KeyRole.FUNCTION, keyScale, stringResource(R.string.parentheses)) {
            onAction(CalculatorAction.ToggleParentheses)
        }
    }

    @Composable
    fun RowScope.PercentKey() {
        CalculatorKey("%", KeyRole.FUNCTION, keyScale) {
            onAction(CalculatorAction.Percent)
        }
    }

    @Composable
    fun RowScope.DivideKey() {
        CalculatorKey("÷", KeyRole.OPERATOR, keyScale) {
            onAction(CalculatorAction.Operator("÷"))
        }
    }

    @Composable
    fun RowScope.DigitKey(value: Int) {
        CalculatorKey(value.toString(), KeyRole.NUMBER, keyScale) {
            onAction(CalculatorAction.Digit(value))
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KeySpacing),
    ) {
        if (!wideLayout) {
            KeyRow {
                ClearKey()
                ParenthesesKey()
                PercentKey()
                DivideKey()
            }
        }
        KeyRow {
            DigitKey(7)
            DigitKey(8)
            DigitKey(9)
            if (wideLayout) ClearKey()
            CalculatorKey("×", KeyRole.OPERATOR, keyScale) {
                onAction(CalculatorAction.Operator("×"))
            }
        }
        KeyRow {
            DigitKey(4)
            DigitKey(5)
            DigitKey(6)
            if (wideLayout) ParenthesesKey()
            CalculatorKey(
                "−", KeyRole.OPERATOR, keyScale,
                longClickLabel = stringResource(R.string.toggle_sign),
                onLongClick = { onAction(CalculatorAction.ToggleSign) },
            ) { onAction(CalculatorAction.Operator("−")) }
        }
        KeyRow {
            DigitKey(1)
            DigitKey(2)
            DigitKey(3)
            if (wideLayout) PercentKey()
            CalculatorKey("+", KeyRole.OPERATOR, keyScale) {
                onAction(CalculatorAction.Operator("+"))
            }
        }
        KeyRow {
            DigitKey(0)
            CalculatorKey(decimalSeparator.toString(), KeyRole.DECIMAL, keyScale) {
                onAction(CalculatorAction.Decimal)
            }
            CalculatorIconKey(
                description = stringResource(org.fossify.commons.R.string.delete),
                keyScale = keyScale,
                onClick = { onAction(CalculatorAction.Backspace) },
            )
            if (wideLayout) DivideKey()
            CalculatorKey(
                "=", KeyRole.PRIMARY, keyScale,
                longClickLabel = stringResource(android.R.string.copy),
                onLongClick = if (copyValue.isEmpty()) null else copyAction(copyValue.replace('.', decimalSeparator)),
            ) { onAction(CalculatorAction.Equals) }
        }
    }
}

private enum class ScientificPage {
    COMMON,
    ADVANCED,
}

@Composable
private fun ColumnScope.KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(KeySpacing),
        content = content,
    )
}

@Composable
private fun RowScope.CalculatorKey(
    label: String,
    role: KeyRole,
    keyScale: Float,
    description: String = label,
    longClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = when (role) {
        KeyRole.NUMBER -> ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )

        KeyRole.FUNCTION, KeyRole.DECIMAL -> ButtonDefaults.filledTonalButtonColors()
        KeyRole.OPERATOR -> ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        )

        KeyRole.PRIMARY -> ButtonDefaults.buttonColors()
    }
    Surface(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        shape = RoundedCornerShape(percent = 50),
        color = colors.containerColor,
        contentColor = colors.contentColor,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    role = Role.Button,
                    onLongClickLabel = longClickLabel,
                    onLongClick = onLongClick,
                    onClick = onClick,
                )
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            CalculatorKeyLabel(label, keyScale, if (role == KeyRole.FUNCTION) 28.sp else 32.sp)
        }
    }
}

@Composable
private fun CalculatorKeyLabel(
    label: String,
    keyScale: Float,
    maximum: TextUnit,
    weight: FontWeight = FontWeight.SemiBold,
) {
    val autoSize = remember(maximum) {
        TextAutoSize.StepBased(
            minFontSize = 14.sp,
            maxFontSize = maximum,
        )
    }
    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .requiredHeight(40.dp)
            .graphicsLayer {
                scaleX = 1f - 4f * (1f - keyScale) / maximum.value
                scaleY = scaleX
            }
            .wrapContentHeight(),
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = maximum,
            fontWeight = weight,
            lineHeight = TextUnit.Unspecified,
            textAlign = TextAlign.Center,
        ),
        autoSize = autoSize,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun RowScope.CalculatorIconKey(
    description: String,
    keyScale: Float,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(percent = 50),
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = null,
            modifier = Modifier.size((20f + 4f * keyScale).dp),
        )
    }
}

private enum class KeyRole {
    NUMBER,
    DECIMAL,
    FUNCTION,
    OPERATOR,
    PRIMARY,
}
