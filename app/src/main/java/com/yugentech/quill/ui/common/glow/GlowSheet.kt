package com.yugentech.quill.ui.common.glow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.theme.layout.isLandscape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What every question, notice and form opens in: a round panel that rises from below and floats just off
 * the bottom edge, or over the keyboard. A swipe down, Back or a tap outside calls [onDismiss].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlowSheet(
    onDismiss: () -> Unit,
    onOpened: (() -> Unit)? = null,
    content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit
) {
    GlowPopupTheme {
        val glow = LocalGlow.current
        val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        var closing by remember { mutableStateOf(false) }
        val close: (() -> Unit) -> Unit = { then ->
            if (!closing) {
                closing = true
                scope.launch {
                    try {
                        state.hide()
                    } finally {
                        // Caught and pulled back up: the buttons work again.
                        closing = false
                    }
                    then()
                }
            }
        }

        if (onOpened != null) {
            val opened: () -> Unit by rememberUpdatedState(onOpened)
            LaunchedEffect(state) {
                snapshotFlow { state.currentValue }.first { it == SheetValue.Expanded }
                opened()
            }
        }

        val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val tallest = (windowHeight - statusBar).coerceAtLeast(200.dp)

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = state,
            sheetMaxWidth = if (isLandscape()) LandscapeSheetWidth else GlowMaxWidth,
            shape = GlowPanelShape,
            containerColor = Color.Transparent,
            contentColor = glow.text,
            tonalElevation = 0.dp,
            scrimColor = Color.Black.copy(alpha = if (glow.page.luminance() < 0.5f) 0.6f else 0.45f),
            dragHandle = null,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = tallest)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(GlowPanelInset)
                    .clip(GlowPanelShape)
                    .background(glow.listPanel)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                content(close)
            }
        }
    }
}

private val LandscapeSheetWidth = 680.dp

/** A sheet's headline, and what there is to say under it. */
@Composable
fun GlowSheetWords(title: String, text: String? = null, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    Column(modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 22.dp)) {
        Text(
            text = title,
            style = glowStyle(32.sp, 37.sp, FontWeight.Light, (-0.035f).em),
            color = glow.text,
            modifier = Modifier.semantics { heading() }
        )
        if (text != null) {
            Text(
                text = text,
                style = glowStyle(17.sp, 24.sp),
                color = glow.muted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/**
 * A question with two answers. [confirm] is the one it suggests, or does what was asked for; [dismiss],
 * a swipe, Back and a tap outside all do [onDismiss].
 */
@Composable
fun GlowConfirmSheet(
    title: String,
    text: String,
    confirm: String,
    icon: ImageVector,
    onConfirm: () -> Unit,
    dismiss: String,
    onDismiss: () -> Unit,
    destructive: Boolean = false
) {
    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(title, text)
        val confirmButton: @Composable (Modifier) -> Unit = { modifier ->
            if (destructive) {
                GlowStartButton(
                    label = confirm,
                    icon = icon,
                    onClick = { close(onConfirm) },
                    modifier = modifier,
                    container = MaterialTheme.colorScheme.error,
                    content = MaterialTheme.colorScheme.onError
                )
            } else {
                GlowStartButton(label = confirm, icon = icon, onClick = { close(onConfirm) }, modifier = modifier)
            }
        }
        if (isLandscape()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlowSecondButton(label = dismiss, onClick = { close(onDismiss) }, modifier = Modifier.weight(1f))
                confirmButton(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                confirmButton(Modifier)
                GlowSecondButton(label = dismiss, onClick = { close(onDismiss) })
            }
        }
    }
}

/**
 * A sheet's one-line field, with a [note] under it (red when it [noteIsError]) and a [count] of
 * what's typed at the end of that line.
 */
@Composable
fun GlowSheetField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    note: String? = null,
    noteIsError: Boolean = false,
    count: String? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    /** Room kept for the note, in lines, so the sheet doesn't change height as the note does. */
    noteLines: Int = 1
) {
    val glow = LocalGlow.current
    Column(modifier.fillMaxWidth()) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let { { Text(it) } },
            singleLine = true,
            textStyle = glowStyle(20.sp, 28.sp),
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = glow.tile,
                unfocusedContainerColor = glow.tile,
                focusedTextColor = glow.text,
                unfocusedTextColor = glow.text,
                focusedPlaceholderColor = glow.muted.copy(alpha = 0.7f),
                unfocusedPlaceholderColor = glow.muted.copy(alpha = 0.7f),
                cursorColor = glow.accent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth()
        )
        if (note != null || count != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Text(
                    text = note.orEmpty(),
                    style = glowStyle(14.sp, 20.sp),
                    color = if (noteIsError) MaterialTheme.colorScheme.error else glow.muted,
                    minLines = noteLines.coerceAtMost(2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (count != null) Text(count, style = glowStyle(14.sp, 20.sp), color = glow.muted)
            }
        }
    }
}
