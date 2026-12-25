package com.yugentech.quill.ui.about.moreApps.components

import android.graphics.drawable.Animatable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * An app's own animated launcher icon, played in an ImageView: it rests on the finished drawing and
 * plays its animation once each time [isAnimating] turns true.
 */
@Composable
internal fun AnimatedAppIcon(@DrawableRes icon: Int, isAnimating: Boolean, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(icon)
            }
        },
        update = { imageView ->
            if (isAnimating) {
                (imageView.drawable as? Animatable)?.let {
                    it.stop()
                    it.start()
                }
            }
        }
    )
}
