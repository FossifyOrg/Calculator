package org.fossify.math.ui.calculator

import android.content.ClipData
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.fossify.math.R
import org.fossify.math.domain.AngleUnit
import org.fossify.math.domain.CalculatorNumberFormatter
import org.fossify.math.models.History
import org.fossify.math.models.trigAngleUnit
import org.fossify.math.ui.theme.resultColor
import java.time.Instant
import java.time.ZoneId

@Composable
internal fun CalculatorHistory(
    history: List<History>,
    formatter: CalculatorNumberFormatter,
    onUseExpression: (History) -> Unit,
    onInsertResult: (History) -> Unit,
    modifier: Modifier = Modifier,
) {
    val panel = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surfaceContainer)
    if (history.isEmpty()) {
        Box(
            modifier = panel,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.history_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyColumn(
        reverseLayout = true,
        modifier = panel.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            }
        },
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        itemsIndexed(history) { index, item ->
            HistoryEntry(
                item = item,
                showDate = index == history.lastIndex || !sameDay(history[index + 1].timestamp, item.timestamp),
                formatter = formatter,
                onUseExpression = { onUseExpression(item) },
                onInsertResult = { onInsertResult(item) },
            )
        }
    }
}

@Composable
private fun HistoryEntry(
    item: History,
    showDate: Boolean,
    formatter: CalculatorNumberFormatter,
    onUseExpression: () -> Unit,
    onInsertResult: () -> Unit,
) {
    val formula = if (item.angleUnit == null) item.formula else formatter.displayExpression(item.formula)
    val result = if (item.angleUnit == null) item.result else formatter.displayExpression(item.result)
    Column {
        if (showDate) {
            Text(
                text = DateUtils.getRelativeTimeSpanString(
                    item.timestamp,
                    System.currentTimeMillis(),
                    DateUtils.DAY_IN_MILLIS,
                    DateUtils.FORMAT_SHOW_DATE,
                ).toString(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Start,
            )
        }
        val clipboard = LocalClipboard.current
        val selectionClipboard = remember(clipboard, formatter, item.angleUnit) {
            if (item.angleUnit == null) clipboard else HistoryClipboard(clipboard, formatter.groupingSeparator)
        }
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Ltr,
            LocalClipboard provides selectionClipboard,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onUseExpression)
                    .padding(start = 18.dp, top = 10.dp, end = 18.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item.trigAngleUnit?.let { unit ->
                    val label = if (unit == AngleUnit.DEGREES) R.string.degrees_short else R.string.radians_short
                    Text(
                        stringResource(label),
                        modifier = Modifier.padding(end = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SelectionContainer {
                    Text(
                        text = formula,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SelectionContainer {
                Text(
                    text = result,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onInsertResult)
                        .padding(start = 18.dp, top = 2.dp, end = 18.dp, bottom = 10.dp),
                    color = MaterialTheme.colorScheme.resultColor,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private class HistoryClipboard(private val clipboard: Clipboard, private val separator: Char) : Clipboard by clipboard {
    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val text = clipEntry?.clipData?.getItemAt(0)?.text ?: return clipboard.setClipEntry(clipEntry)
        val value = text.toString().replace(separator.toString(), "")
        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, value)))
    }
}

@Composable
internal fun HistoryHandle(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        if (expanded) R.string.show_less_history else R.string.show_more_history
    )
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp),
            shape = RoundedCornerShape(percent = 50),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {}
    }
}

private fun sameDay(first: Long, second: Long): Boolean {
    val zone = ZoneId.systemDefault()
    return Instant.ofEpochMilli(first).atZone(zone).toLocalDate() ==
            Instant.ofEpochMilli(second).atZone(zone).toLocalDate()
}
