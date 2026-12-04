package com.easyvolume.app.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class Palette(
    val bg: Color,
    val text: Color,
    val sub: Color,
    val op: Color,
    val ac: Color,
    val eqBg: Color,
    val eqText: Color,
    val shadowDark: Color,
    val shadowLight: Color,
    val danger: Color,
    val sun: Color,
    val dark: Boolean,
)

val LightPalette = Palette(
    bg = Color(0xFFE4E8EE),
    text = Color(0xFF2E3440),
    sub = Color(0xFF5A6372),
    op = Color(0xFF3A47C8),
    ac = Color(0xFFB8352A),
    eqBg = Color(0xFF3A47C8),
    eqText = Color.White,
    shadowDark = Color(0xFFC2C7D0),
    shadowLight = Color.White,
    danger = Color(0xFFB8352A),
    sun = Color(0xFF5A6372),
    dark = false,
)

val DarkPalette = Palette(
    bg = Color(0xFF23272F),
    text = Color(0xFFE5E9F0),
    sub = Color(0xFFA3ACBA),
    op = Color(0xFF9AA6FF),
    ac = Color(0xFFFF8A7A),
    eqBg = Color(0xFF4C5BE0),
    eqText = Color.White,
    shadowDark = Color(0xFF181B20),
    shadowLight = Color(0xFF2E333D),
    danger = Color(0xFFFF8A7A),
    sun = Color(0xFFFFC46B),
    dark = true,
)

/** Raised "soft clay" surface: one dark shadow bottom-right, one light shadow top-left. */
fun Modifier.neuRaised(
    p: Palette,
    radius: Dp,
    elevation: Dp = 6.dp,
    fill: Color = p.bg,
): Modifier = this.drawBehind {
    val r = radius.toPx()
    val e = elevation.toPx()
    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = fill.toArgb()
        }
        paint.setShadowLayer(e * 1.6f, e, e, p.shadowDark.toArgb())
        nc.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
        paint.setShadowLayer(e * 1.6f, -e, -e, p.shadowLight.toArgb())
        nc.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
    }
}

/** Pressed-in surface: shadows fall inside the shape. Used for the display and pressed keys. */
fun Modifier.neuInset(
    p: Palette,
    radius: Dp,
    depth: Dp = 6.dp,
    fill: Color = p.bg,
): Modifier = this.drawBehind {
    val r = radius.toPx()
    val e = depth.toPx()
    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        val clip = android.graphics.Path().apply {
            addRoundRect(0f, 0f, size.width, size.height, r, r, android.graphics.Path.Direction.CW)
        }
        nc.save()
        nc.clipPath(clip)
        nc.drawColor(fill.toArgb())
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = e * 2
            color = fill.toArgb()
        }
        paint.setShadowLayer(e * 1.4f, e, e, p.shadowDark.toArgb())
        nc.drawRoundRect(-e, -e, size.width + e, size.height + e, r + e, r + e, paint)
        paint.setShadowLayer(e * 1.4f, -e, -e, p.shadowLight.toArgb())
        nc.drawRoundRect(-e, -e, size.width + e, size.height + e, r + e, r + e, paint)
        nc.restore()
    }
}

/** Plain soft drop shadow (no white highlight) for surfaces floating over a dimmed screen, like dialogs. */
fun Modifier.softDrop(radius: Dp, fill: Color, elevation: Dp = 10.dp): Modifier = this.drawBehind {
    val r = radius.toPx()
    val e = elevation.toPx()
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = fill.toArgb()
        }
        paint.setShadowLayer(e * 1.5f, 0f, e * 0.5f, Color.Black.copy(alpha = 0.22f).toArgb())
        canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
    }
}
