package com.overdub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val START = 135f
private const val SWEEP = 270f

/**
 * Rotary control. Drag vertically anywhere on the control (label and value
 * included), double-tap to reset. The drawing reads [value] directly, so the
 * arc follows the finger with no animation lag.
 */
@Composable
fun Knob(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    default: Float,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    enabled: Boolean = true,
    accent: Color = Pal.accent,
    showText: Boolean = true,
) {
    val cur by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val span = range.endInclusive - range.start
    val gestures = Modifier
        .pointerInput(enabled, range) {
            if (!enabled) return@pointerInput
            val full = 220.dp.toPx()
            detectVerticalDragGestures { c, dy ->
                c.consume()
                change((cur - dy / full * span).coerceIn(range.start, range.endInclusive))
            }
        }
        .pointerInput(enabled, default) {
            if (!enabled) return@pointerInput
            detectTapGestures(onDoubleTap = { change(default) })
        }
    Column(
        modifier.then(gestures).semantics { contentDescription = "$label ${format(value)}" }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showText) {
            Text(label.uppercase(), style = Type.label, maxLines = 1)
            Spacer(Modifier.height(6.dp))
        }
        Canvas(Modifier.size(size)) {
            val frac = ((value - range.start) / span).coerceIn(0f, 1f)
            val bipolar = range.start < 0f && range.endInclusive > 0f
            val origin = if (bipolar) (0f - range.start) / span else 0f
            val atRest = abs(value - default) < span * 0.004f
            val sw = (this.size.minDimension * 0.075f).coerceAtLeast(2.dp.toPx())
            val r = this.size.minDimension / 2 - sw / 2
            val tl = Offset(center.x - r, center.y - r)
            val arcSize = Size(r * 2, r * 2)
            val stroke = Stroke(sw, cap = StrokeCap.Round)
            // track
            drawArc(Pal.control, START, SWEEP, false, tl, arcSize, style = stroke)
            // value, from the neutral position
            val a0 = START + SWEEP * origin
            val a1 = START + SWEEP * frac
            if (abs(a1 - a0) > 0.5f) {
                drawArc(
                    if (enabled) accent else Pal.text3, minOf(a0, a1), abs(a1 - a0), false, tl, arcSize, style = stroke,
                )
            }
            // neutral tick for bipolar knobs
            if (bipolar) {
                val rad = (a0 * PI / 180).toFloat()
                val o = r + sw * 1.2f
                drawCircle(Pal.text3, sw * 0.32f, Offset(center.x + cos(rad) * o, center.y + sin(rad) * o))
            }
            // body
            val body = r - sw * 1.6f
            drawCircle(Pal.raised, body, center)
            drawCircle(Pal.hairline, body, center, style = Stroke(1.dp.toPx()))
            // indicator
            val rad = (a1 * PI / 180).toFloat()
            val dir = Offset(cos(rad), sin(rad))
            drawLine(
                if (atRest) Pal.text2 else Pal.text,
                center + dir * (body * 0.38f), center + dir * (body * 0.86f),
                strokeWidth = sw * 0.75f, cap = StrokeCap.Round,
            )
            drawCircle(Pal.control, body * 0.16f, center)
        }
        if (showText) {
            Spacer(Modifier.height(6.dp))
            Text(
                format(value), style = Type.value, maxLines = 1, textAlign = TextAlign.Center,
                color = if (abs(value - default) < span * 0.004f) Pal.text2 else Pal.text,
            )
        }
    }
}
