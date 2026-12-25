package com.yugentech.quill.ui.tabs.discoverScreen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.components.pressScale
import com.yugentech.quill.ui.common.util.getTitleForCategory

private class CategorySuggestion(val name: String, val icon: ImageVector)

private val Suggestions = listOf(
    CategorySuggestion("Science Fiction", Icons.Default.RocketLaunch),
    CategorySuggestion("Mystery", Icons.Default.Search),
    CategorySuggestion("Philosophy", Icons.Default.Lightbulb),
    CategorySuggestion("Fantasy", Icons.Default.AutoAwesome),
    CategorySuggestion("Romance", Icons.Default.Favorite),
    CategorySuggestion("Horror", Icons.Default.Nightlight),
    CategorySuggestion("Adventure", Icons.Default.Explore),
    CategorySuggestion("Poetry", Icons.Default.HistoryEdu)
)

/** The search before anything's typed, as in Hajime: a large line of text, and places to start. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchSuggestions(
    contentPadding: PaddingValues,
    onSuggestionClick: (String) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 480.dp)
                // For a phone on its side with the keyboard open
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.search_prompt),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Suggestions.forEach { suggestion ->
                    SuggestionPill(suggestion) { onSuggestionClick(suggestion.name) }
                }
            }
        }
    }
}

@Composable
private fun SuggestionPill(suggestion: CategorySuggestion, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .pressScale(source, 0.95f)
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick()
            }
            .heightIn(min = 48.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
            .padding(start = 14.dp, end = 18.dp)
    ) {
        Icon(
            imageVector = suggestion.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = getTitleForCategory(suggestion.name),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
