package com.yugentech.quill.ui.access.onboarding.parent

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yugentech.quill.R
import com.yugentech.quill.ui.access.onboarding.components.OnboardingContent
import com.yugentech.quill.ui.common.glow.GlowTheme

/**
 * Quill's first run, laid out as Hajime's: four short, interactive scenes rather than a feature list,
 * joined by one line of ink that Quill's feather writes from each into the next. It writes out a famous
 * first line, becomes a shelf of classics, goes round Aira as she answers a question, then climbs
 * through a week of reading.
 *
 * It sits on the glow the nav host draws behind it, which stays still as it opens and closes.
 * Story-style bars at the top fill as the reader swipes; Skip leaves at any point, and the main button
 * moves on, then finishes on the last scene with [finishLabel]. Settings opens it again later, with
 * "Done" in place of the first run's label.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    finishLabel: String = stringResource(R.string.onboarding_start_reading)
) {
    GlowTheme { OnboardingContent(onFinish, finishLabel) }
}
