package com.overdub.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.overdub.app.Mode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Pal.subBar, titleContentColor = Pal.text, navigationIconContentColor = Pal.text),
                title = { Text("Latency Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
            )
        },
        containerColor = Pal.bg,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                color = Pal.text2,
                text = "When you overdub, each new take is shifted earlier by this amount. " +
                    "With BT on, the Bluetooth value is used; otherwise the wired value.",
            )
            LatencySlider("Bluetooth headphones", btLatency, onBtLatency)
            LatencySlider("Wired / speaker", wiredLatency, onWiredLatency)
            HorizontalDivider()
            Text("Auto calibration (saves to the ${if (btMode) "Bluetooth" else "wired"} value)",
                style = MaterialTheme.typography.titleSmall)
            Text(
                color = Pal.text2,
                text = "Hold one earbud against the phone's microphone, turn the volume up and tap Calibrate. " +
                    "A few clicks will play; it takes about 5 seconds.",
            )
            Button(onClick = onCalibrate, enabled = mode == Mode.Idle,
                colors = ButtonDefaults.buttonColors(containerColor = Pal.regionColors[1])) {
                Text(if (mode == Mode.Calibrating) "Measuring…" else "Calibrate")
            }
        }
    }
}

@Composable
private fun LatencySlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Text("$label: $value ms", color = Pal.text)
        Slider(
            colors = SliderDefaults.colors(thumbColor = Pal.accent, activeTrackColor = Pal.regionColors[1], inactiveTrackColor = Pal.lane),
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..500f,
        )
    }
}
