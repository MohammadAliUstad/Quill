package com.yugentech.quill.reader.ui.components.aira.components

import com.yugentech.quill.reader.ui.common.rememberBookFont
import com.yugentech.quill.reader.ui.common.LITERATA_ASSET
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R
import androidx.compose.ui.res.stringResource

private fun selectionLabel(text: String): Int {
    val wordCount = text.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
    val sentenceCount = text.trim().split(Regex("[.!?]+\\s+")).filter { it.isNotBlank() }.size
    return when {
        wordCount == 1 -> R.string.reader_selected_word
        wordCount <= 5 -> R.string.reader_selected_words
        sentenceCount > 1 -> R.string.reader_selected_passage
        else -> R.string.reader_selected_sentence
    }
}

@Composable
fun SelectionSnippet(
    text: String,
    modifier: Modifier = Modifier
) {
    val displayText = text
        .replace("\\n", " ")
        .replace("\\r", " ")
        .replace("\\t", " ")
        .trim()
        .replace(Regex("\\s+"), " ")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 28.dp, end = 28.dp, top = 8.dp)
    ) {
        Text(
            text = stringResource(selectionLabel(displayText)),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = "\u201C$displayText\u201D",
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = rememberBookFont(LITERATA_ASSET),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}
