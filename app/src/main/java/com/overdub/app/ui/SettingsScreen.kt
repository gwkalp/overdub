package com.overdub.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.overdub.app.Mode
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    mode: Mode,
    btMode: Boolean,
    btLatency: Int,
    wiredLatency: Int,
    snackbar: SnackbarHostState,
    onBtLatency: (Int) -> Unit,
    onWiredLatency: (Int) -> Unit,
    onCalibrate: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val calibrating = mode == Mode.Calibrating
    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().background(Pal.bar).statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconAction(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, onBar = true, tint = Pal.barText)
                    Text("Latency", style = Type.title, color = Pal.barText, modifier = Modifier.padding(start = 4.dp))
                }
                ProgressLine(mode)
            }
        },
        containerColor = Pal.bg,
        snackbarHost = { SnackbarHost(snackbar) { Snackbar(it, shape = Radius.group, containerColor = Pal.control, contentColor = Pal.text) } },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "When you overdub, each new take is shifted earlier by this amount. " +
                    "With BT on, the Bluetooth value is used; otherwise the wired value.",
                style = Type.body, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Section {
                LatencySlider("Bluetooth headphones", btLatency, active = btMode, onBtLatency)
                Spacer(Modifier.height(12.dp))
                LatencySlider("Wired / speaker", wiredLatency, active = !btMode, onWiredLatency)
            }
            Section {
                Text("Auto calibration", style = Type.trackName)
                Spacer(Modifier.height(2.dp))
                Text("Saves to the ${if (btMode) "Bluetooth" else "wired"} value", style = Type.caption, color = Pal.text3)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Hold one earbud against the phone's microphone, turn the volume up and tap Calibrate. " +
                        "A few clicks will play; it takes about 5 seconds.",
                    style = Type.body,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onCalibrate, enabled = mode == Mode.Idle, shape = Radius.small,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Pal.mute, contentColor = Color.White,
                        disabledContainerColor = Pal.control, disabledContentColor = Pal.text2,
                    ),
                ) {
                    Text(if (calibrating) "Measuring…" else "Calibrate", style = Type.trackName, color = if (calibrating) Pal.text2 else Color.White)
                }
            }
        }
    }
}

@Composable
private fun LatencySlider(label: String, value: Int, active: Boolean, onChange: (Int) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Type.trackName.copy(color = if (active) Pal.text else Pal.text2), modifier = Modifier.weight(1f))
            Text("$value ms", style = Type.value)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..500f,
            colors = SliderDefaults.colors(
                thumbColor = Pal.text, activeTrackColor = Pal.mute, inactiveTrackColor = Pal.control,
            ),
        )
    }
}
