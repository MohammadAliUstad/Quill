package com.yugentech.quill.ui.tabs.settingsScreen.components

import android.text.format.DateFormat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowSheet
import com.yugentech.quill.ui.common.glow.GlowSheetWords
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle
import com.yugentech.theme.layout.isCompactHeight
import com.yugentech.theme.layout.isLandscape
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private val WheelRow: Dp
    @Composable get() = if (isCompactHeight()) 42.dp else 50.dp

private val QuickTimes = listOf(
    R.string.insights_part_morning to 8,
    R.string.time_midday to 12,
    R.string.insights_part_evening to 20,
    R.string.insights_part_night to 22
)

/** When the daily reading reminder comes: a few usual times, or any minute on the wheels. */
@Composable
internal fun ReminderTimeSheet(
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    // Hours read 12, 1, 2 … 11, so a wheel's place is the hour of the day past noon or midnight.
    val hours = rememberWheel(count = 12, initial = initialHour % 12)
    val minutes = rememberWheel(count = 60, initial = initialMinute)
    var afternoon by rememberSaveable { mutableStateOf(initialHour >= 12) }
    val hour = hours.value + if (afternoon) 12 else 0
    val scope = rememberCoroutineScope()
    val locale = LocalConfiguration.current.locales[0]

    GlowSheet(onDismiss = onDismiss) { close ->
        val quickTimes: @Composable (List<Pair<Int, Int>>) -> Unit = { times ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                times.forEach { (label, at) ->
                    QuickTime(
                        label = stringResource(label),
                        selected = hour == at && minutes.value == 0,
                        onClick = {
                            afternoon = at >= 12
                            scope.launch { hours.turnTo(at % 12) }
                            scope.launch { minutes.turnTo(0) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        val wheels: @Composable (Modifier) -> Unit = { modifier ->
            Box(contentAlignment = Alignment.Center, modifier = modifier.height(WheelRow * 5)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(WheelRow)
                        .background(LocalGlow.current.tile, RoundedCornerShape(22.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeWheel(hours, name = stringResource(R.string.time_hour)) { if (it == 0) "12" else it.toString() }
                    TimeWheel(minutes, name = stringResource(R.string.time_minute)) { it.toString().padStart(2, '0') }
                    HalfOfDay(afternoon = afternoon, onChange = { afternoon = it })
                }
            }
        }
        val done: @Composable () -> Unit = {
            GlowStartButton(
                label = stringResource(R.string.reminder_at, clockTime(hour, minutes.value, locale)),
                icon = GlowIcons.Check,
                onClick = { close { onTimeSelected(hour, minutes.value) } }
            )
        }

        if (isLandscape()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    GlowSheetWords(stringResource(R.string.reminder_when))
                    QuickTimes.chunked(2).forEach { quickTimes(it) }
                    Spacer(Modifier.height(2.dp))
                    done()
                }
                wheels(Modifier.weight(1f))
            }
        } else {
            GlowSheetWords(stringResource(R.string.reminder_when))
            quickTimes(QuickTimes)
            Spacer(Modifier.height(12.dp))
            wheels(Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            done()
        }
    }
}

/** Out of twelve, like the wheels, in the order [locale] writes it. */
private fun clockTime(hour: Int, minute: Int, locale: Locale): String {
    val time = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    return SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "hma"), locale).format(time.time)
}

@Composable
private fun QuickTime(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .glowClickable(onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 52.dp)
            .background(if (selected) glow.selected else glow.tile, CircleShape)
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = glowStyle(15.sp, 20.sp, FontWeight.Medium),
            color = if (selected) glow.onSelected else glow.text,
            maxLines = 1
        )
    }
}

/** A wheel of [count] values that goes round without an end: a very long list, begun half way down it. */
@Stable
private class WheelState(val count: Int, val list: LazyListState) {
    private val place: Int by derivedStateOf {
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
        val pastHalf = item > 0 && list.firstVisibleItemScrollOffset > item / 2
        list.firstVisibleItemIndex + if (pastHalf) 1 else 0
    }

    val value: Int get() = place % count

    /** Turns to [target] whichever way is shorter. */
    suspend fun turnTo(target: Int) {
        val ahead = (target - value + count) % count
        list.animateScrollToItem(place + if (ahead > count / 2) ahead - count else ahead)
    }
}

@Composable
private fun rememberWheel(count: Int, initial: Int): WheelState {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = count * (WheelTurns / 2) + initial)
    return remember(count, list) { WheelState(count, list) }
}

private const val WheelTurns = 1000

@Composable
private fun TimeWheel(wheel: WheelState, name: String, label: (Int) -> String) {
    val glow = LocalGlow.current
    val scope = rememberCoroutineScope()
    val list = wheel.list
    LazyColumn(
        state = list,
        flingBehavior = rememberSnapFlingBehavior(list),
        contentPadding = PaddingValues(vertical = WheelRow * 2),
        modifier = Modifier
            .width(72.dp)
            .height(WheelRow * 5)
            .semantics {
                contentDescription = name
                stateDescription = label(wheel.value)
            }
    ) {
        items(count = wheel.count * WheelTurns) { index ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelRow)
                    .graphicsLayer {
                        val middle = list.firstVisibleItemIndex + list.firstVisibleItemScrollOffset / size.height
                        val away = abs(index - middle).coerceAtMost(2f)
                        alpha = 1f - away * 0.28f
                        scaleX = 1f - away * 0.14f
                        scaleY = scaleX
                    }
                    .glowClickable(onClick = { scope.launch { list.animateScrollToItem(index) } })
            ) {
                Text(text = label(index % wheel.count), style = glowStyle(34.sp, 40.sp), color = glow.text, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HalfOfDay(afternoon: Boolean, onChange: (Boolean) -> Unit) {
    val glow = LocalGlow.current
    val top by animateDpAsState(if (afternoon) WheelRow else WheelRow * 2, label = "halfOfDay")
    val (morningName, afternoonName) = DateFormatSymbols.getInstance(LocalConfiguration.current.locales[0]).amPmStrings
    Column(Modifier.width(64.dp).height(WheelRow * 5).offset(y = top)) {
        listOf(morningName to false, afternoonName to true).forEach { (label, isAfternoon) ->
            val chosen = afternoon == isAfternoon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .glowClickable(role = Role.RadioButton, onClick = { onChange(isAfternoon) })
                    .semantics { selected = chosen }
                    .height(WheelRow)
                    .alpha(if (chosen) 1f else 0.6f)
            ) {
                Text(label, style = glowStyle(22.sp, 28.sp, FontWeight.Medium), color = glow.text, maxLines = 1)
            }
        }
    }
}
