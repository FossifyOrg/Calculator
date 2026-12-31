package org.fossify.math.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.helpers.isTiramisuPlus

@Composable
internal fun copyAction(value: String): () -> Unit {
    val context = LocalContext.current
    return {
        if (isTiramisuPlus()) {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(null, value))
        } else {
            context.copyToClipboard(value)
        }
    }
}

@Composable
internal fun Modifier.quickCopy(value: String): Modifier {
    if (value.isEmpty()) return this
    val copy = copyAction(value)
    return combinedClickable(onClickLabel = stringResource(android.R.string.copy), onClick = copy, onLongClick = copy)
}

internal fun TextFieldValue.canonicalized(canonical: String, decimalSeparator: Char): TextFieldValue {
    if (canonical == text) return this
    val localized = canonical.replace('.', decimalSeparator)
    val mapped = if (localized == text) selection else selection.map(replacementRegion(text, localized))
    return TextFieldValue(canonical, mapped)
}

private fun replacementRegion(before: String, after: String): ReplacementRegion {
    val sharedLength = minOf(before.length, after.length)
    var prefix = 0
    while (prefix < sharedLength && before[prefix] == after[prefix]) prefix++

    var suffix = 0
    while (
        suffix < before.length - prefix &&
        suffix < after.length - prefix &&
        before[before.lastIndex - suffix] == after[after.lastIndex - suffix]
    ) {
        suffix++
    }
    return ReplacementRegion(
        prefix = prefix,
        changedEnd = before.length - suffix,
        replacementEnd = after.length - suffix,
    )
}

private data class ReplacementRegion(
    val prefix: Int,
    val changedEnd: Int,
    val replacementEnd: Int,
) {
    fun map(offset: Int): Int = when {
        offset <= prefix -> offset
        offset >= changedEnd -> replacementEnd + offset - changedEnd
        else -> replacementEnd
    }
}

private fun TextRange.map(replacement: ReplacementRegion): TextRange = TextRange(
    replacement.map(start),
    replacement.map(end),
)
