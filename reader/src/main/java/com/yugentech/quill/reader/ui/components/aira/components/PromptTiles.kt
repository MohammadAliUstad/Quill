package com.yugentech.quill.reader.ui.components.aira.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R
import com.yugentech.theme.layout.isCompactHeight

private val PROMPT_ICONS: Map<Int, ImageVector> = mapOf(
    R.string.reader_chip_summarize to Icons.AutoMirrored.Rounded.Notes,
    R.string.reader_chip_characters to Icons.Rounded.Groups,
    R.string.reader_chip_themes to Icons.Rounded.Lightbulb,
    R.string.reader_chip_define to Icons.AutoMirrored.Rounded.MenuBook,
    R.string.reader_chip_what_is_this to Icons.Rounded.Search,
    R.string.reader_chip_who_is_this to Icons.Rounded.Person,
    R.string.reader_chip_recent_role to Icons.Rounded.History,
    R.string.reader_chip_explain to Icons.Rounded.AutoAwesome,
    R.string.reader_chip_significance to Icons.Rounded.Lightbulb,
    R.string.reader_chip_visualize to Icons.Rounded.Palette
)

/** The questions Aira suggests, as tiles: up to three in a row, four as two rows of two. */
@Composable
internal fun <T> PromptTiles(
    prompts: List<Pair<Int, T>>,
    onClick: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val fills = listOf(
        colors.primaryContainer to colors.onPrimaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer,
        colors.secondaryContainer to colors.onSecondaryContainer,
        colors.surfaceContainerHighest to colors.onSurface
    )
    val isCompact = isCompactHeight()
    val perRow = if (prompts.size == 4 && !isCompact) 2 else prompts.size.coerceAtLeast(1)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        prompts.withIndex().chunked(perRow).forEach { row ->
            // As tall as the longest label needs, all of them alike
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (index, prompt) ->
                    val (fill, ink) = fills[index % fills.size]
                    Surface(
                        onClick = { onClick(prompt.second) },
                        shape = RoundedCornerShape(26.dp),
                        color = fill,
                        contentColor = ink,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .heightIn(min = if (isCompact) 72.dp else 100.dp)
                                .padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = PROMPT_ICONS[prompt.first] ?: Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(prompt.first),
                                style = MaterialTheme.typography.labelLarge.copy(hyphens = Hyphens.Auto),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
