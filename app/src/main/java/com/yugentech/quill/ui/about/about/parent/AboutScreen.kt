package com.yugentech.quill.ui.about.about.parent

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.yugentech.quill.R
import com.yugentech.quill.domain.BillingEvent
import com.yugentech.quill.ui.about.about.components.AnimatedQuillIcon
import com.yugentech.quill.ui.about.about.components.SupportSheet
import com.yugentech.quill.ui.about.about.components.ThankYouSheet
import com.yugentech.quill.ui.about.about.viewmodel.AboutViewModel
import com.yugentech.quill.ui.about.moreApps.components.AppTile
import com.yugentech.quill.ui.about.moreApps.components.OtherApps
import com.yugentech.quill.ui.about.moreApps.components.openPlayStore
import com.yugentech.quill.ui.common.components.ToastMessage
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowPage
import com.yugentech.quill.ui.common.glow.GlowPanelInset
import com.yugentech.quill.ui.common.glow.GlowPanelShape
import com.yugentech.quill.ui.common.glow.GlowRow
import com.yugentech.quill.ui.common.glow.GlowRowLine
import com.yugentech.quill.ui.common.glow.GlowSection
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowPanel
import com.yugentech.quill.ui.common.glow.glowStyle
import com.yugentech.theme.tokens.AppConstants
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/** How long avd_quill.xml takes to draw the feather. */
private const val DRAWING_MILLIS = 1900L

/**
 * About Quill, laid out as in Hajime: its feather, large on the sky, and what it's for; ways to
 * rate, share and support it; the other apps; then help and the legal pages.
 */
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    onNavigateToMoreApps: () -> Unit,
    viewModel: AboutViewModel = koinViewModel()
) {
    val context = LocalContext.current

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showSupport by remember { mutableStateOf(false) }
    var showThankYou by remember { mutableStateOf(false) }

    val pendingMessage = stringResource(R.string.billing_payment_pending)
    val linkMessage = stringResource(R.string.could_not_open_link)

    fun start(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure { toastMessage = linkMessage }
    }

    fun open(url: String) = start(Intent(Intent.ACTION_VIEW, url.toUri()))

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is BillingEvent.TipThankYou -> showThankYou = true
                is BillingEvent.PurchasePending -> toastMessage = pendingMessage
                is BillingEvent.Error -> toastMessage = event.message
                else -> Unit
            }
        }
    }

    GlowPage(
        onBack = onNavigateBack,
        over = {
            ToastMessage(
                message = toastMessage,
                onDismiss = { toastMessage = null },
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
            )

            if (showSupport) {
                SupportSheet(
                    onDismiss = { showSupport = false },
                    onCoffeeClick = {
                        showSupport = false
                        viewModel.buyCoffee(context.findActivity())
                    },
                    onLunchClick = {
                        showSupport = false
                        viewModel.buyLunch(context.findActivity())
                    },
                    onWebClick = {
                        showSupport = false
                        open(AppConstants.KOFI_URL)
                    }
                )
            }

            if (showThankYou) {
                ThankYouSheet(onDismiss = { showThankYou = false })
            }
        }
    ) {
        Hero()

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = GlowPanelInset).height(IntrinsicSize.Min)
        ) {
            Tile(
                icon = GlowIcons.Star,
                title = stringResource(R.string.about_rate),
                line = stringResource(R.string.about_rate_subtitle),
                onClick = { openPlayStore(context, context.packageName) },
                modifier = Modifier.weight(1f)
            )
            Tile(
                icon = GlowIcons.Share,
                title = stringResource(R.string.about_share),
                line = stringResource(R.string.about_share_subtitle),
                onClick = {
                    val message = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, AppConstants.SHARE_MESSAGE)
                    start(Intent.createChooser(message, null))
                },
                modifier = Modifier.weight(1f)
            )
        }

        CoffeePanel(onClick = { showSupport = true })
        MoreFromUsPanel(onClick = onNavigateToMoreApps)

        GlowSection(stringResource(R.string.about_section_legal)) {
            GlowRow(
                title = stringResource(R.string.about_contact),
                subtitle = stringResource(R.string.about_contact_subtitle),
                onClick = { start(Intent(Intent.ACTION_SENDTO, AppConstants.SUPPORT_EMAIL.toUri())) }
            )
            GlowRowLine()
            GlowRow(
                title = stringResource(R.string.about_github),
                subtitle = stringResource(R.string.about_github_subtitle),
                onClick = { open(AppConstants.GITHUB_URL) }
            )
            GlowRowLine()
            GlowRow(
                title = stringResource(R.string.about_privacy),
                subtitle = stringResource(R.string.about_privacy_subtitle),
                onClick = { open(AppConstants.PRIVACY_POLICY_URL) }
            )
            GlowRowLine()
            GlowRow(
                title = stringResource(R.string.about_terms),
                subtitle = stringResource(R.string.about_terms_subtitle),
                onClick = { open(AppConstants.TERMS_OF_SERVICE_URL) }
            )
            GlowRowLine()
            GlowRow(
                title = stringResource(R.string.attributions),
                subtitle = stringResource(R.string.about_attributions_subtitle),
                onClick = onNavigateToLicenses
            )
        }
    }
}

@Composable
private fun Hero() {
    val glow = LocalGlow.current
    val scope = rememberCoroutineScope()
    var isDrawing by remember { mutableStateOf(false) }
    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 26.dp)) {
        // The feather, drawn again with a tap
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .glowClickable(onClickLabel = stringResource(R.string.about_draw_again), pressedScale = 0.97f) {
                    if (!isDrawing) {
                        isDrawing = true
                        scope.launch {
                            delay(DRAWING_MILLIS)
                            isDrawing = false
                        }
                    }
                }
                .semantics { contentDescription = "Quill" }
                .size(width = 228.dp, height = 192.dp)
        ) {
            AnimatedQuillIcon(isAnimating = isDrawing, ink = glow.text, modifier = Modifier.requiredSize(240.dp))
        }
        Text(
            text = stringResource(R.string.about_headline),
            style = glowStyle(36.sp, 40.sp, FontWeight.Light, tracking = (-0.04).em),
            color = glow.text,
            modifier = Modifier.padding(top = 18.dp).semantics { heading() }
        )
        Text(
            text = stringResource(R.string.app_info_body),
            style = glowStyle(17.sp, 25.sp),
            color = glow.muted,
            modifier = Modifier.padding(top = 14.dp)
        )
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxHeight()
            .glowClickable(pressedScale = 0.97f, onClick = onClick)
            .heightIn(min = 148.dp)
            .background(glow.listPanel, GlowPanelShape)
            .padding(20.dp)
    ) {
        Icon(icon, contentDescription = null, tint = glow.text, modifier = Modifier.size(28.dp))
        Column(Modifier.padding(top = 16.dp)) {
            Text(title, style = glowStyle(20.sp, 25.sp, FontWeight.Medium), color = glow.text)
            Text(line, style = glowStyle(15.sp, 20.sp), color = glow.muted)
        }
    }
}

@Composable
private fun CoffeePanel(onClick: () -> Unit) {
    val glow = LocalGlow.current
    Column(
        Modifier
            .glowPanel(glow.listPanel, top = 8.dp)
            .padding(12.dp)
    ) {
        Text(
            text = stringResource(R.string.about_enjoying),
            style = glowStyle(26.sp, 32.sp, tracking = (-0.03).em),
            color = glow.text,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp).semantics { heading() }
        )
        Text(
            text = stringResource(R.string.about_enjoying_subtitle),
            style = glowStyle(16.sp, 23.sp),
            color = glow.muted,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 14.dp)
        )
        GlowStartButton(label = stringResource(R.string.about_donate), icon = GlowIcons.Coffee, onClick = onClick)
    }
}

@Composable
private fun MoreFromUsPanel(onClick: () -> Unit) {
    val glow = LocalGlow.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = GlowPanelInset, end = GlowPanelInset, top = 8.dp)
            .fillMaxWidth()
            .glowClickable(pressedScale = 0.98f, onClick = onClick)
            .background(glow.listPanel, GlowPanelShape)
            .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.more_more_from_us),
                style = glowStyle(18.sp, 24.sp, FontWeight.Medium),
                color = glow.text
            )
            Text(
                text = stringResource(R.string.about_more_apps_subtitle),
                style = glowStyle(15.sp, 20.sp),
                color = glow.muted
            )
        }
        Spacer(Modifier.width(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            OtherApps.forEach { AppTile(it, Modifier.size(42.dp)) }
        }
    }
}

fun Context.findActivity(): Activity {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    error("No Activity found in context chain")
}
