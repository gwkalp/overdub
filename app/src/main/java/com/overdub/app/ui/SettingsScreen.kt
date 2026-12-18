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
                title = { Text("Gecikme ayarları") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
                },
            )
        },
        containerColor = Pal.bg,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                color = Pal.text2,
                text = "Üstüne kayıt alırken yeni kayıt bu kadar geri kaydırılır. " +
                    "BT kulaklık düğmesi açıksa BT değeri, kapalıysa kablolu değeri kullanılır.",
            )
            LatencySlider("BT kulaklık", btLatency, onBtLatency)
            LatencySlider("Kablolu / hoparlör", wiredLatency, onWiredLatency)
            HorizontalDivider()
            Text("Otomatik kalibrasyon (${if (btMode) "BT" else "kablolu"} değerine yazılır)",
                style = MaterialTheme.typography.titleSmall)
            Text(
                color = Pal.text2,
                text = "Kulaklığın bir tekini telefonun mikrofonuna yaklaştır, sesi aç ve Kalibre et'e bas. " +
                    "Birkaç tık sesi çalınacak, yaklaşık 5 saniye sürer.",
            )
            Button(onClick = onCalibrate, enabled = mode == Mode.Idle,
                colors = ButtonDefaults.buttonColors(containerColor = Pal.regionColors[1])) {
                Text(if (mode == Mode.Calibrating) "Ölçülüyor…" else "Kalibre et")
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
