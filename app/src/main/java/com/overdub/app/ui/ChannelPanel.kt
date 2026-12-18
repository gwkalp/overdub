package com.overdub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.data.Track
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ChannelPanel(
    track: Track?,
    onVolume: (Float) -> Unit,
    onPan: (Float) -> Unit,
    onEq: (Int, Float) -> Unit,
    onReverb: (Float) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF46464B), Color(0xFF2C2C30))))
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        if (track == null) {
            Text("Kanal seç", color = Pal.text2, modifier = Modifier.padding(16.dp))
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Pal.region))
            Spacer(Modifier.width(6.dp))
            Text(track.name, color = Pal.text, fontWeight = FontWeight.Medium, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Group("KANAL", Modifier.weight(2f)) {
                Knob("Ses", track.volume, 0f..1.5f, 1f, { "${(it * 100).roundToInt()}%" }, onVolume, Modifier.weight(1f))
                Knob("Pan", track.pan, -1f..1f, 0f, ::fmtPan, onPan, Modifier.weight(1f))
            }
            Group("EQ", Modifier.weight(3f)) {
                Knob("Low", track.eqLow, -12f..12f, 0f, ::fmtDb, { onEq(0, it) }, Modifier.weight(1f))
                Knob("Mid", track.eqMid, -12f..12f, 0f, ::fmtDb, { onEq(1, it) }, Modifier.weight(1f))
                Knob("High", track.eqHigh, -12f..12f, 0f, ::fmtDb, { onEq(2, it) }, Modifier.weight(1f))
            }
            Group("FX", Modifier.weight(1f)) {
                Knob("Reverb", track.reverb, 0f..1f, 0f, { "${(it * 100).roundToInt()}%" }, onReverb, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Group(title: String, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.padding(horizontal = 2.dp)) {
        Text(title, color = Pal.text2, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp))
        HorizontalDivider(color = Color(0x55000000), modifier = Modifier.padding(vertical = 3.dp))
        Row(content = content)
    }
}

private fun fmtPan(p: Float): String {
    val v = (p * 64).roundToInt()
    return when { v == 0 -> "C"; v < 0 -> "L${-v}"; else -> "R$v" }
}

private fun fmtDb(d: Float): String =
    if (abs(d) < 0.05f) "0 dB" else "%+.1f".format(d)
