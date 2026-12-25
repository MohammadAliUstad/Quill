package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowSheet
import com.yugentech.quill.ui.common.glow.GlowSheetField
import com.yugentech.quill.ui.common.glow.GlowSheetWords
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.SwapText
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle

private const val MAX_NAME_LENGTH = 20
private val NAME_ALLOWED = Regex("^[a-zA-Z0-9\\s._-]+$")

/**
 * The name and the avatar in one sheet, laid out as in Mynt: how they'll look at the top, changing as
 * they're chosen, then the name, the pictures, and one Save for both. [onSave] gets a null name when
 * it wasn't changed.
 */
@Composable
internal fun ProfileSheet(
    name: String,
    avatarId: Int?,
    onSave: (name: String?, avatarId: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val current = remember { AvatarRepository.getAvatarById(avatarId) ?: AvatarRepository.getDefaultAvatar() }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text = name, selection = TextRange(name.length)))
    }
    var chosenId by rememberSaveable { mutableIntStateOf(current.id) }
    var category by rememberSaveable { mutableStateOf(current.category) }

    val typed = field.text.trim()
    // The name they came with always passes: it may be older than these rules, or a guest's empty one
    val renamed = typed != name.trim()
    val error = when {
        !renamed -> null
        typed.isEmpty() -> stringResource(R.string.name_error_required)
        typed.length < 2 -> stringResource(R.string.name_error_short)
        !typed.matches(NAME_ALLOWED) -> stringResource(R.string.name_error_symbols)
        else -> null
    }
    val focusManager = LocalFocusManager.current

    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(stringResource(R.string.profile_edit))
        ProfileHero(name = typed.ifEmpty { name }, avatarId = chosenId)

        FormLabel(stringResource(R.string.name_label))
        GlowSheetField(
            value = field,
            // Longer names than the limit can still be shortened
            onValueChange = { if (it.text.length <= maxOf(MAX_NAME_LENGTH, field.text.length)) field = it },
            placeholder = stringResource(R.string.profile_default_name),
            onDone = { focusManager.clearFocus() },
            note = error,
            noteIsError = error != null,
            count = "${field.text.length} / $MAX_NAME_LENGTH",
            capitalization = KeyboardCapitalization.Words
        )

        FormLabel(stringResource(R.string.profile_avatar))
        CategoryPills(chosen = category, onChoose = { category = it })
        AvatarTiles(category = category, chosenId = chosenId, onChoose = { chosenId = it })

        Spacer(Modifier.height(20.dp))
        GlowStartButton(
            label = stringResource(R.string.save),
            icon = GlowIcons.Check,
            enabled = error == null,
            onClick = { close { onSave(typed.takeIf { renamed }, chosenId) } }
        )
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        style = glowStyle(20.sp, 26.sp, FontWeight.Medium),
        color = LocalGlow.current.text,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 12.dp)
    )
}

/** The profile as it will be: the picture fades to the one chosen below, and its title rolls over. */
@Composable
private fun ProfileHero(name: String, avatarId: Int) {
    val glow = LocalGlow.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().background(glow.accent, RoundedCornerShape(28.dp)).padding(18.dp)
    ) {
        Crossfade(avatarId, animationSpec = tween(280), label = "heroPicture") { shown ->
            AvatarCircle(avatarId = shown, size = 96.dp)
        }
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(
                text = name.ifBlank { stringResource(R.string.profile_default_name) },
                style = glowStyle(28.sp, 34.sp, tracking = (-0.02).em),
                color = glow.onAccent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            SwapText(
                text = stringResource(AvatarRepository.getAvatarName(avatarId) ?: R.string.profile_avatar),
                style = glowStyle(15.sp, 21.sp),
                color = glow.onAccent.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun CategoryPills(chosen: AvatarCategory, onChoose: (AvatarCategory) -> Unit) {
    val glow = LocalGlow.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()
    ) {
        AvatarCategory.entries.forEach { category ->
            val isChosen = category == chosen
            val fill by animateColorAsState(if (isChosen) glow.selected else glow.tile, tween(240), label = "pillFill")
            val ink by animateColorAsState(if (isChosen) glow.onSelected else glow.text, tween(240), label = "pillInk")
            Text(
                text = stringResource(category.displayName),
                style = glowStyle(15.sp, 20.sp, FontWeight.Medium),
                color = ink,
                maxLines = 1,
                modifier = Modifier
                    .semantics { selected = isChosen }
                    .glowClickable(role = Role.Tab, onClick = { onChoose(category) })
                    .background(fill, CircleShape)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            )
        }
    }
}

/** Three to a row. Every category has nine, so the sheet keeps its height as they change. */
@Composable
private fun AvatarTiles(category: AvatarCategory, chosenId: Int, onChoose: (Int) -> Unit) {
    Crossfade(category, animationSpec = tween(220), label = "avatarTiles") { shown ->
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp).selectableGroup()
        ) {
            AvatarRepository.getAvatarsByCategory(shown).chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { avatar ->
                        AvatarTile(
                            avatar = avatar,
                            isChosen = avatar.id == chosenId,
                            onClick = { onChoose(avatar.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The chosen one's tile turns solid, and its picture grows a little and gets a tick. */
@Composable
private fun AvatarTile(avatar: Avatar, isChosen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    val fill by animateColorAsState(if (isChosen) glow.selected else glow.tile, tween(240), label = "tileFill")
    val ink by animateColorAsState(if (isChosen) glow.onSelected else glow.text, tween(240), label = "tileInk")
    val chosen by animateFloatAsState(
        targetValue = if (isChosen) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tileChosen"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .semantics { selected = isChosen }
            .glowClickable(role = Role.RadioButton, pressedScale = 0.97f, onClick = onClick)
            .background(fill, RoundedCornerShape(24.dp))
            .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 12.dp)
    ) {
        Box {
            AvatarCircle(
                avatarId = avatar.id,
                size = 64.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = 1f + 0.08f * chosen
                    scaleY = 1f + 0.08f * chosen
                }
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 4.dp)
                    .graphicsLayer {
                        alpha = chosen
                        scaleX = 0.4f + 0.6f * chosen
                        scaleY = 0.4f + 0.6f * chosen
                    }
                    .size(24.dp)
                    .background(fill, CircleShape)
                    .padding(2.dp)
                    .background(glow.accent, CircleShape)
            ) {
                Icon(GlowIcons.Check, contentDescription = null, tint = glow.onAccent, modifier = Modifier.size(14.dp))
            }
        }
        Text(
            text = stringResource(avatar.name),
            style = glowStyle(14.sp, 20.sp, FontWeight.Medium),
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth()
        )
    }
}
