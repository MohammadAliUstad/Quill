package com.yugentech.quill.ui.about.moreApps.components

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.core.net.toUri
import com.yugentech.quill.R
import kotlinx.coroutines.delay

/** One of YugenTech's other apps, described with the same words as in every app of the family. */
internal class OtherApp(
    val name: String,
    @param:StringRes val tagline: Int,
    val packageName: String,
    @param:DrawableRes val icon: Int,
    /** How long the icon's animation runs. */
    val animationMillis: Long,
    /** The app's launcher background, so its icon sits on the same tile as on the home screen. */
    val tile: Color,
    /** How large the icon is drawn for its tile; over 1, the tile clips its margin. */
    val iconScale: Float,
    /** Its Play Store numbers, for the apps that show them. */
    val stats: StoreStats?,
    val features: List<AppFeature>
)

internal class StoreStats(val rating: String, val reviews: String, val downloads: String)

internal class AppFeature(@param:StringRes val title: Int, @param:StringRes val description: Int)

/** Plays an icon's animation; a [play] while it's still running is ignored. */
@Stable
internal class IconPlayer {
    var playing by mutableStateOf(false)
        private set

    fun play() {
        playing = true
    }

    fun finished() {
        playing = false
    }
}

@Composable
internal fun rememberIconPlayer(): IconPlayer = remember { IconPlayer() }

/** An app's animated icon on its tile, as large as [modifier] makes it. Without a [player] it rests. */
@Composable
internal fun AppTile(app: OtherApp, modifier: Modifier = Modifier, player: IconPlayer? = null) {
    val playing = player?.playing == true
    LaunchedEffect(playing) {
        if (playing) {
            delay(app.animationMillis)
            player?.finished()
        }
    }
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.clip(RoundedCornerShape(percent = 30)).background(app.tile)
    ) {
        AnimatedAppIcon(
            icon = app.icon,
            isAnimating = playing,
            modifier = Modifier.requiredSize(maxWidth * app.iconScale)
        )
    }
}

/** Opens the Play Store app if installed, otherwise the store's web page. */
fun openPlayStore(context: Context, packageName: String) {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
    val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$packageName".toUri())
    runCatching { context.startActivity(market) }
        .onFailure { runCatching { context.startActivity(web) } }
}

internal val OtherApps: List<OtherApp> = listOf(
    OtherApp(
        name = "Mynt",
        tagline = R.string.mynt_tagline,
        packageName = "com.yugentech.mynt",
        icon = R.drawable.avd_mynt,
        animationMillis = 1300,
        tile = Color(0xFFFFF2C4),
        iconScale = 1.5f,
        stats = null,
        features = listOf(
            AppFeature(R.string.mynt_f1_title, R.string.mynt_f1_body),
            AppFeature(R.string.mynt_f2_title, R.string.mynt_f2_body),
            AppFeature(R.string.mynt_f3_title, R.string.mynt_f3_body),
            AppFeature(R.string.mynt_f4_title, R.string.mynt_f4_body),
            AppFeature(R.string.mynt_f5_title, R.string.mynt_f5_body),
            AppFeature(R.string.mynt_f6_title, R.string.mynt_f6_body)
        )
    ),
    OtherApp(
        name = "Hajime",
        tagline = R.string.hajime_tagline,
        packageName = "com.yugentech.hajime",
        icon = R.drawable.avd_hajime,
        animationMillis = 1660,
        tile = Color(0xFFF5F0E8),
        iconScale = 156f / 88f,
        stats = null,
        features = listOf(
            AppFeature(R.string.hajime_tagline, R.string.hajime_f1_body),
            AppFeature(R.string.hajime_f2_title, R.string.hajime_f2_body),
            AppFeature(R.string.hajime_f3_title, R.string.hajime_f3_body),
            AppFeature(R.string.hajime_f4_title, R.string.hajime_f4_body),
            AppFeature(R.string.hajime_f5_title, R.string.hajime_f5_body),
            AppFeature(R.string.hajime_f6_title, R.string.hajime_f6_body)
        )
    ),
    OtherApp(
        name = "Sessions",
        tagline = R.string.sessions_tagline,
        packageName = "com.yugentech.sessions",
        icon = R.drawable.ic_sessions_animated,
        animationMillis = 900,
        tile = Color(0xFFFFE6C7),
        iconScale = 156f / 88f,
        stats = StoreStats(rating = "4.9", reviews = "100+", downloads = "5K+"),
        features = listOf(
            AppFeature(R.string.sessions_f1_title, R.string.sessions_f1_body),
            AppFeature(R.string.sessions_f2_title, R.string.sessions_f2_body),
            AppFeature(R.string.sessions_f3_title, R.string.sessions_f3_body),
            AppFeature(R.string.sessions_f4_title, R.string.sessions_f4_body),
            AppFeature(R.string.sessions_f5_title, R.string.sessions_f5_body),
            AppFeature(R.string.sessions_f6_title, R.string.sessions_f6_body)
        )
    ),
    OtherApp(
        name = "Ryori",
        tagline = R.string.ryori_tagline,
        packageName = "com.yugentech.ryori",
        icon = R.drawable.avd_ryori_burger,
        animationMillis = 1200,
        tile = Color(0xFFFDDCB5),
        iconScale = 1f,
        stats = null,
        features = listOf(
            AppFeature(R.string.ryori_f1_title, R.string.ryori_f1_body),
            AppFeature(R.string.ryori_f2_title, R.string.ryori_f2_body),
            AppFeature(R.string.ryori_f3_title, R.string.ryori_f3_body),
            AppFeature(R.string.ryori_f4_title, R.string.ryori_f4_body),
            AppFeature(R.string.ryori_f5_title, R.string.ryori_f5_body),
            AppFeature(R.string.ryori_f6_title, R.string.ryori_f6_body)
        )
    )
)
