package com.overdub.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.overdub.app.ui.MainScreen
import com.overdub.app.ui.SettingsScreen
import java.io.File

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                App()
            }
        }
    }

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Paylaş"))
    }

    @Composable
    private fun App() {
        val tracks by vm.tracks.collectAsStateWithLifecycle()
        val mode by vm.mode.collectAsStateWithLifecycle()
        val pos by vm.positionMs.collectAsStateWithLifecycle()
        val bt by vm.btMode.collectAsStateWithLifecycle()
        val btLat by vm.btLatency.collectAsStateWithLifecycle()
        val wiredLat by vm.wiredLatency.collectAsStateWithLifecycle()
        val snackbar = remember { SnackbarHostState() }
        var showSettings by remember { mutableStateOf(false) }
        var pendingAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }

        LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

        val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) pendingAfterPermission?.invoke()
            else vm.notify("Kayıt için mikrofon izni gerekli")
            pendingAfterPermission = null
        }
        val withMic: (() -> Unit) -> Unit = { action ->
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) action()
            else { pendingAfterPermission = action; permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
        val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) vm.importUri(uri)
        }

        if (showSettings) {
            SettingsScreen(
                mode = mode, btMode = bt, btLatency = btLat, wiredLatency = wiredLat, snackbar = snackbar,
                onBtLatency = vm::setBtLatency, onWiredLatency = vm::setWiredLatency,
                onCalibrate = { withMic { vm.calibrate() } },
                onBack = { showSettings = false },
            )
        } else {
            MainScreen(
                tracks = tracks, mode = mode, positionMs = pos, btMode = bt, snackbar = snackbar,
                onPlay = vm::play,
                onRecord = { withMic { vm.record() } },
                onStop = vm::stop,
                onBtMode = vm::setBtMode,
                onSettings = { showSettings = true },
                onImport = { pickFile.launch(arrayOf("audio/*")) },
                onShare = { vm.export(::share) },
                onVolume = vm::setVolume, onPan = vm::setPan,
                onMute = vm::toggleMute, onDelete = vm::delete,
            )
        }
    }
}
