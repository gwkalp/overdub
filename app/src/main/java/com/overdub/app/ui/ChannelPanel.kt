package com.overdub.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.overdub.app.data.Track
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class Page(val title: String) { Mix("Mix"), Eq("EQ") }

/**
 * Channel editor sheet for the selected track. Wide screens show every group
 * in one row; phones switch between Mix (volume, pan, reverb send) and EQ.
 */
@Composable
fun ChannelPanel(
    track: Track,
    index: Int,
    editable: Boolean,
    onVolume: (Float) -> Unit,
    onPan: (Float) -> Unit,
    onEq: (Int, Float) -> Unit,
    onReverb: (Float) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(Page.Mix) }
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(Radius.sheet).background(Pal.raised).navigationBarsPadding()
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
    ) {
        // Header: identity on the left, actions on the right
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(start = 4.dp).size(8.dp).clip(CircleShape).background(Pal.track(index)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(track.name, style = Type.trackName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Track ${index + 1} · Audio", style = Type.caption, color = Pal.accent)
            }
            Box {
                IconAction(Icons.Rounded.MoreHoriz, "Track options", { menu = true }, enabled = editable)
                AppMenu(menu, { menu = false }) {
                    AppMenuItem("Rename…", { menu = false; onRename() }, leading = Icons.Rounded.Edit)
                    AppMenuItem("Delete…", { menu = false; onDelete() }, leading = Icons.Rounded.Delete, destructive = true)
                }
            }
            IconAction(Icons.Rounded.Close, "Close editor", onClose)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(end = 8.dp)) {
            if (maxWidth >= 520.dp) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    MixGroups(track, onVolume, onPan, onReverb, Modifier.weight(3f))
                    Group("EQ", Modifier.weight(3f)) { EqKnobs(track, onEq) }
                }
            } else {
                Column {
                    Segmented(page, eqActive = !flat(track), onPage = { page = it })
                    AnimatedContent(
                        page, label = "page",
                        transitionSpec = { fadeIn(Motion.quick()) togetherWith fadeOut(Motion.quick()) },
                    ) { p ->
                        when (p) {
                            Page.Mix -> MixGroups(track, onVolume, onPan, onReverb, Modifier.fillMaxWidth())
                            Page.Eq -> Group("Equalizer", Modifier.fillMaxWidth()) { EqKnobs(track, onEq) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MixGroups(
    track: Track, onVolume: (Float) -> Unit, onPan: (Float) -> Unit, onReverb: (Float) -> Unit, modifier: Modifier,
) {
    Row(modifier) {
        Group("Channel", Modifier.weight(2f)) {
            Knob("Volume", track.volume, 0f..1.5f, 1f, ::fmtPct, onVolume, Modifier.weight(1f))
            Knob("Pan", track.pan, -1f..1f, 0f, ::fmtPan, onPan, Modifier.weight(1f))
        }
        Group("Send", Modifier.weight(1f)) {
            Knob("Reverb", track.reverb, 0f..1f, 0f, ::fmtPct, onReverb, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RowScope.EqKnobs(track: Track, onEq: (Int, Float) -> Unit) {
    Knob("Low", track.eqLow, -12f..12f, 0f, ::fmtDb, { onEq(0, it) }, Modifier.weight(1f))
    Knob("Mid", track.eqMid, -12f..12f, 0f, ::fmtDb, { onEq(1, it) }, Modifier.weight(1f))
    Knob("High", track.eqHigh, -12f..12f, 0f, ::fmtDb, { onEq(2, it) }, Modifier.weight(1f))
}

/** A titled group of knobs; spacing, not boxes, separates groups. */
@Composable
private fun Group(title: String, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
        Text(title, style = Type.caption, color = Pal.text2, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
        Row(Modifier.fillMaxWidth().clip(Radius.group).background(Pal.editorBox).padding(vertical = 8.dp), content = content)
    }
}

@Composable
private fun Segmented(page: Page, eqActive: Boolean, onPage: (Page) -> Unit) {
    Row(
        Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp).clip(Radius.small).background(Pal.editorBox).padding(3.dp),
    ) {
        for (p in Page.entries) {
            val on = p == page
            val bg by animateColorAsState(if (on) Pal.control else Color.Transparent, Motion.quick(), label = "seg")
            val fg by animateColorAsState(if (on) Pal.text else Pal.text2, Motion.quick(), label = "segfg")
            Row(
                Modifier.heightIn(min = 40.dp).clip(Radius.small).background(bg)
                    .pressable(role = Role.Tab) { onPage(p) }.semantics { selected = on }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(p.title, style = Type.caption, color = fg)
                if (p == Page.Eq && eqActive) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Pal.accent))
                }
            }
        }
    }
}

private fun flat(t: Track) = abs(t.eqLow) < 0.05f && abs(t.eqMid) < 0.05f && abs(t.eqHigh) < 0.05f

private fun fmtPct(v: Float) = "${(v * 100).roundToInt()}%"

private fun fmtDb(d: Float): String =
    if (abs(d) < 0.05f) "0 dB" else "%+.1f dB".format(d)
