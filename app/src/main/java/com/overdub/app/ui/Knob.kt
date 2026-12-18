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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Logic-style rotary knob: drag up/down to turn, double-tap to reset. */
@Composable
fun Knob(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    default: Float,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    accent: Color = Pal.accent,
    showText: Boolean = true,
) {
    val cur by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val fullTurnPx = with(LocalDensity.current) { 200.dp.toPx() }
    val span = range.endInclusive - range.start
    val bipolar = range.start < 0f && range.endInclusive > 0f
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (showText) {
            Text(label, color = Pal.text2, fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
        }
        Canvas(
            Modifier.size(size)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { _, dy ->
                        change((cur - dy / fullTurnPx * span).coerceIn(range.start, range.endInclusive))
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(onDoubleTap = { change(default) })
                },
        ) {
            val stroke = 3.dp.toPx()
            val r = this.size.minDimension / 2
            val arcInset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val frac = ((value - range.start) / span).coerceIn(0f, 1f)
            drawArc(Color(0xFF151517), 135f, 270f, false, Offset(arcInset, arcInset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round))
            val startAngle = if (bipolar) 270f else 135f
            val sweep = if (bipolar) (frac - 0.5f) * 270f else frac * 270f
            drawArc(accent, startAngle, sweep, false, Offset(arcInset, arcInset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round))
            val bodyR = r - stroke * 2.2f
            drawCircle(Pal.knobBody, bodyR)
            drawCircle(Color(0x55000000), bodyR, style = Stroke(1.dp.toPx()))
            val ang = Math.toRadians((135f + frac * 270f).toDouble())
            val c = center
            drawLine(
                Pal.text,
                Offset(c.x + (bodyR * 0.35f * cos(ang)).toFloat(), c.y + (bodyR * 0.35f * sin(ang)).toFloat()),
                Offset(c.x + (bodyR * 0.9f * cos(ang)).toFloat(), c.y + (bodyR * 0.9f * sin(ang)).toFloat()),
                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
            )
        }
        if (showText) {
            Spacer(Modifier.height(2.dp))
            Text(format(value), color = accent, fontSize = 11.sp)
        }
    }
}
