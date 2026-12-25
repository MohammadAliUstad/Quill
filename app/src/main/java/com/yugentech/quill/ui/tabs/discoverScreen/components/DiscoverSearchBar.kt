package com.yugentech.quill.ui.tabs.discoverScreen.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.yugentech.quill.R
import com.yugentech.theme.glass.GlassSource
import com.yugentech.theme.glass.glass
import com.yugentech.theme.glass.glassTint

/** Under the status bar, and how tall the bar is: what the open search's page has to clear. */
internal val SearchBarTopGap = 8.dp
internal val SearchBarHeight = 56.dp

/** The widest the bar gets, on tablets. */
private val SearchBarMaxWidth = 720.dp

/**
 * Discover's search: one capsule of glass, floating over the feed and, once open, over the results,
 * as in Mynt and Hajime. Opening it, the magnifier redraws itself as a back arrow and the bar eases
 * out a little towards the screen's edges.
 *
 * [reveal] is how far open it is, 0 to 1.
 */
@Composable
internal fun DiscoverSearchBar(
    searching: Boolean,
    reveal: () -> Float,
    query: String,
    glass: GlassSource,
    onQueryChange: (String) -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val placeholder = stringResource(R.string.search_titles_authors)

    Box(
        modifier = modifier
            .padding(horizontal = lerp(16.dp, 8.dp, reveal()))
            .widthIn(max = SearchBarMaxWidth)
            .fillMaxWidth()
            .height(SearchBarHeight)
            .glass(
                source = glass,
                shape = CircleShape,
                // Denser than the dock: there's text to read on it
                tint = glassTint().copy(alpha = 0.66f),
                blurRadius = 8.dp,
                castShadow = false
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp)
                // Closed, the whole bar is one button (below)
                .then(if (searching) Modifier else Modifier.clearAndSetSemantics {})
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                val back = stringResource(R.string.back)
                IconButton(
                    onClick = { if (searching) onClose() else onOpen() },
                    modifier = Modifier.semantics { contentDescription = back }
                ) {
                    AnimatedSearchIcon(isSearchActive = searching)
                }
            }
            SearchInput(
                query = query,
                placeholder = placeholder,
                enabled = searching,
                onQueryChange = onQueryChange,
                modifier = Modifier.weight(1f)
            )
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.6f),
                exit = fadeOut() + scaleOut(targetScale = 0.6f)
            ) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear),
                        tint = colors.onSurfaceVariant
                    )
                }
            }
        }

        // Closed, a tap anywhere on the bar opens it
        if (!searching) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onOpen
                    )
                    .semantics { contentDescription = placeholder }
            )
        }
    }
}

@Composable
private fun SearchInput(
    query: String,
    placeholder: String,
    enabled: Boolean,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Its own copy of the query, so one filled in from a suggestion leaves the cursor at its end
    var fieldValue by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    var lastQuery by remember { mutableStateOf(query) }
    if (query != lastQuery) {
        lastQuery = query
        if (fieldValue.text != query) fieldValue = TextFieldValue(query, TextRange(query.length))
    }

    LaunchedEffect(enabled) {
        when {
            !enabled -> focusManager.clearFocus()
            // Only for a new search: coming back from a book, the results stay in view
            query.isEmpty() -> runCatching { focusRequester.requestFocus() }
        }
    }

    BasicTextField(
        value = fieldValue,
        onValueChange = {
            // A keyboard's last word as the search closes mustn't start it again
            if (enabled) {
                fieldValue = it
                if (it.text != query) onQueryChange(it.text)
            }
        },
        enabled = enabled,
        singleLine = true,
        textStyle = style.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier.focusRequester(focusRequester),
        decorationBox = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = style,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                field()
            }
        }
    )
}
