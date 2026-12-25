package com.yugentech.quill.ui.common.glow

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Hajime's line icons: one thin round stroke on a 20-unit square. */
object GlowIcons {
    val Forward by lazy { line("Forward", "M3.5 10h13M11 4.5l5.5 5.5-5.5 5.5") }
    val Back by lazy { line("Back", "M16.5 10h-13M9 4.5l-5.5 5.5 5.5 5.5") }
    val Next by lazy { line("Next", "M8 4l6 6-6 6") }
    val Write by lazy { line("Write", "M13.2 3.8l3 3L7 16l-3.7 0.7L4 13z") }
    val Leave by lazy { line("Leave", "M8.5 4h-4v12h4M8 10h8.5M13 6.5l3.5 3.5-3.5 3.5") }
    val Delete by lazy { line("Delete", "M4 6h12M8 6V3.8h4V6M5.5 6l0.8 10.5h7.4L14.5 6") }
    val Check by lazy { line("Check", "M4 10.5l4 4 8-9") }
    val Lock by lazy { line("Lock", "M5 9.5h10v7H5zM7 9.5V7a3 3 0 0 1 6 0v2.5") }
    val Chart by lazy { line("Chart", "M4.5 16v-5M10 16V4M15.5 16V8.5") }

    /** Out of the app, to a store or a website. */
    val Out by lazy { line("Out", "M7 5h8v8M15 5L5 15") }
    val Star by lazy {
        line("Star", "M10 3l2.1 4.5 4.9 0.6-3.6 3.4 0.9 4.9L10 14l-4.3 2.4 0.9-4.9L3 8.1l4.9-0.6z")
    }
    val Share by lazy { line("Share", "M10 12.5v-9M6.5 6.5L10 3l3.5 3.5M4 11v5h12v-5") }
    val Coffee by lazy {
        line("Coffee", "M4 7h10v5a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4zM14 8.5h1a2 2 0 0 1 0 4h-1M7 2.5v2M11 2.5v2")
    }

    val Lunch by lazy {
        line("Lunch", "M3 10h14a7 7 0 0 1-14 0zM8 7.5c-1-1.5 1-2.5 0-4.5M12 7.5c-1-1.5 1-2.5 0-4.5")
    }
    val Web by lazy {
        line(
            "Web",
            "M10 16.5a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13zM3.5 10h13M10 3.5c2.4 2 2.4 11 0 13M10 3.5c-2.4 2-2.4 11 0 13"
        )
    }

    /** How the app looks: with the system, light, dark, and AMOLED black. */
    val System by lazy { line("System", "M10 16.5a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13zM10 3.5v13M13.2 5v10") }
    val Light by lazy {
        line(
            "Light",
            "M10 13.3a3.3 3.3 0 1 0 0-6.6 3.3 3.3 0 0 0 0 6.6zM10 2.5v1.4M10 16.1v1.4M2.5 10h1.4M16.1 10h1.4" +
                "M4.7 4.7l1 1M14.3 14.3l1 1M4.7 15.3l1-1M14.3 5.7l1-1"
        )
    }
    val Dark by lazy { line("Dark", "M16.5 11.6A6.8 6.8 0 1 1 8.4 3.5a5.8 5.8 0 0 0 8.1 8.1z") }
    val Black by lazy { line("Black", "M14.8 13A6 6 0 1 1 7.6 5.8a5.1 5.1 0 0 0 7.2 7.2zM14.6 3v3.6M12.8 4.8h3.6") }

    private fun line(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = "Glow.$name",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 20f,
            viewportHeight = 20f
        ).addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()
}
