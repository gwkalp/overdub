package com.overdub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.composed
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.overdub.app.Mode

/**
 * Quiet press feedback: a slight dim and a 3 % scale, no ripple glow.
 * The press state is read in the graphics layer, so only drawing changes.
 */
fun Modifier.pressable(
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val p by animateFloatAsState(if (pressed) 1f else 0f, Motion.quick(), label = "press")
    this
        .graphicsLayer {
            val s = 1f - 0.03f * p
            scaleX = s; scaleY = s
            alpha = 1f - 0.22f * p
        }
        .clickable(source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

/** 48 dp icon action with an optional tinted "on" state. */
@Composable
fun IconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    on: Boolean = false,
    onBar: Boolean = false,
    tint: Color = if (onBar) Pal.barText2 else Pal.text2,
) {
    val bg by animateColorAsState(if (on) Pal.mute else Color.Transparent, Motion.quick(), label = "bg")
    val fg by animateColorAsState(
        when { on -> Color.White; !enabled -> tint.copy(alpha = 0.4f); else -> tint }, Motion.quick(), label = "fg",
    )
    Box(Modifier.size(48.dp).pressable(enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.size(38.dp).clip(Radius.small).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, description, tint = fg, modifier = Modifier.size(22.dp))
        }
    }
}

/** A dot that breathes slowly while something is recording. Alpha lives in the draw layer only. */
@Composable
fun PulseDot(color: Color = Pal.rec, size: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "pulse")
    val a = t.animateFloat(1f, 0.35f, infiniteRepeatable(tween(900, easing = Motion.easing), RepeatMode.Reverse), label = "a")
    Canvas(Modifier.size(size).graphicsLayer { alpha = a.value }) { drawCircle(color) }
}

/** Dropdown with the app's surface and corner treatment. */
@Composable
fun AppMenu(open: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        open, onDismiss,
        containerColor = Pal.raised,
        shape = Radius.group,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        content = content,
    )
}

@Composable
fun AppMenuItem(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    leading: ImageVector? = null,
    trailing: ImageVector? = null,
    destructive: Boolean = false,
) {
    val color = if (destructive) Pal.rec else Pal.text
    DropdownMenuItem(
        text = { Text(label, style = Type.trackName.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, color = color)) },
        onClick = onClick,
        enabled = enabled,
        leadingIcon = leading?.let { { Icon(it, null, Modifier.size(20.dp)) } },
        trailingIcon = trailing?.let { { Icon(it, null, Modifier.size(18.dp)) } },
        colors = MenuDefaults.itemColors(
            textColor = color, leadingIconColor = if (destructive) Pal.rec else Pal.text2,
            trailingIconColor = Pal.accent,
            disabledTextColor = Pal.text3, disabledLeadingIconColor = Pal.text3,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    )
}

@Composable
fun MenuSection(label: String) {
    Text(label.uppercase(), style = Type.label, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))
}

@Composable
fun MenuGap() = Spacer(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(Pal.hairline))

/** Thin progress line used for loading, export and calibration. */
@Composable
fun ProgressLine(mode: Mode, modifier: Modifier = Modifier) {
    when (mode) {
        is Mode.Exporting -> {
            val p by animateFloatAsState(mode.progress, Motion.quick(), label = "export")
            LinearProgressIndicator(
                progress = { p }, modifier = modifier.fillMaxWidth().height(2.dp),
                color = Pal.mute, trackColor = Color.Transparent, gapSize = 0.dp, drawStopIndicator = {},
            )
        }
        Mode.Busy, Mode.Calibrating -> LinearProgressIndicator(
            modifier.fillMaxWidth().height(2.dp), color = Pal.mute, trackColor = Color.Transparent, gapSize = 0.dp,
        )
        else -> Spacer(modifier.fillMaxWidth().height(2.dp))
    }
}

/** Grouped surface used by settings and editor sections. */
@Composable
fun Section(modifier: Modifier = Modifier, shape: Shape = Radius.group, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(shape).background(Pal.surface).padding(16.dp), content = content)
}
