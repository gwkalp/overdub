package com.overdub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.data.Track
import kotlin.math.abs
import kotlin.math.roundToInt

/** Bottom editor, styled after Logic's dark editor area with yellow values. */
@Composable
fun ChannelPanel(
    track: Track?,
    index: Int,
    onVolume: (Float) -> Unit,
    onPan: (Float) -> Unit,
    onEq: (Int, Float) -> Unit,
    onReverb: (Float) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(Pal.editor).navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF3A3A3E)))
        Spacer(Modifier.height(8.dp))
        if (track == null) {
            Text("Select a track", color = Pal.text2, modifier = Modifier.padding(16.dp).align(Alignment.CenterHorizontally))
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Pal.region(index)))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(track.name, color = Pal.text, fontWeight = FontWeight.Medium, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Track ${index + 1} · Audio", color = Pal.accent, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Pal.editorBox)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Group("Channel", Modifier.weight(2f)) {
                Knob("Volume", track.volume, 0f..1.5f, 1f, { "${(it * 100).roundToInt()}%" }, onVolume, Modifier.weight(1f))
                Knob("Pan", track.pan, -1f..1f, 0f, ::fmtPan, onPan, Modifier.weight(1f))
            }
            Sep()
            Group("EQ", Modifier.weight(3f)) {
                Knob("Low", track.eqLow, -12f..12f, 0f, ::fmtDb, { onEq(0, it) }, Modifier.weight(1f))
                Knob("Mid", track.eqMid, -12f..12f, 0f, ::fmtDb, { onEq(1, it) }, Modifier.weight(1f))
                Knob("High", track.eqHigh, -12f..12f, 0f, ::fmtDb, { onEq(2, it) }, Modifier.weight(1f))
            }
            Sep()
            Group("FX", Modifier.weight(1f)) {
                Knob("Reverb", track.reverb, 0f..1f, 0f, { "${(it * 100).roundToInt()}%" }, onReverb, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Sep() = Box(Modifier.width(1.dp).height(84.dp).background(Color(0xFF2E2E32)))

@Composable
private fun Group(title: String, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Pal.text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Row(content = content)
    }
}

private fun fmtPan(p: Float): String {
    val v = (p * 64).roundToInt()
    return when { v == 0 -> "C"; v < 0 -> "L${-v}"; else -> "R$v" }
}

private fun fmtDb(d: Float): String =
    if (abs(d) < 0.05f) "0 dB" else "%+.1f".format(d)
