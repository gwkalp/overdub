package com.overdub.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import com.overdub.app.ui.Motion
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.overdub.app.ui.MainScreen
import com.overdub.app.ui.OverdubTheme
import com.overdub.app.ui.SettingsScreen
import java.io.File

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            OverdubTheme { App() }
        }
    }

    override fun onStop() {
        super.onStop()
        vm.flushSave()
    }

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Share"))
    }

    @Composable
    private fun App() {
        val tracks by vm.tracks.collectAsStateWithLifecycle()
        val peaks by vm.peaks.collectAsStateWithLifecycle()
        val durations by vm.durationsMs.collectAsStateWithLifecycle()
        val selected by vm.selected.collectAsStateWithLifecycle()
        val mode by vm.mode.collectAsStateWithLifecycle()
        val project by vm.currentProject.collectAsStateWithLifecycle()
        val projects by vm.projects.collectAsStateWithLifecycle()
        val posState = vm.positionMs.collectAsStateWithLifecycle()
        val pos: () -> Long = remember { { posState.value } }
        val levelState = vm.level.collectAsStateWithLifecycle()
        val level: () -> Float = remember { { levelState.value } }
        val bt by vm.btMode.collectAsStateWithLifecycle()
        val btLat by vm.btLatency.collectAsStateWithLifecycle()
        val wiredLat by vm.wiredLatency.collectAsStateWithLifecycle()
        val snackbar = remember { SnackbarHostState() }
        var showSettings by remember { mutableStateOf(false) }
        var pendingAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }

        LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
        LaunchedEffect(Unit) { vm.shareFile.collect { share(it) } }
        val keepOn = mode == Mode.Recording || mode == Mode.Playing || mode is Mode.Exporting || mode == Mode.Calibrating
        LaunchedEffect(keepOn) {
            if (keepOn) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) pendingAfterPermission?.invoke()
            else vm.notify("Microphone permission is needed to record")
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

        val spec = tween<Float>(240, easing = Motion.easing)
        val slide = tween<androidx.compose.ui.unit.IntOffset>(240, easing = Motion.easing)
        AnimatedContent(
            showSettings, label = "screen",
            transitionSpec = {
                val dir = if (targetState) 1 else -1
                (fadeIn(spec) + slideInHorizontally(slide) { dir * it / 12 }) togetherWith
                    (fadeOut(spec) + slideOutHorizontally(slide) { -dir * it / 12 })
            },
        ) { settings ->
        if (settings) {
            SettingsScreen(
                mode = mode, btMode = bt, btLatency = btLat, wiredLatency = wiredLat, snackbar = snackbar,
                onBtLatency = vm::setBtLatency, onWiredLatency = vm::setWiredLatency,
                onCalibrate = { withMic { vm.calibrate() } },
                onBack = { showSettings = false },
            )
        } else {
            MainScreen(
                tracks = tracks, peaks = peaks, durationsMs = durations, selectedId = selected,
                mode = mode, positionMs = pos, level = level, btMode = bt, snackbar = snackbar,
                onPlay = vm::play,
                onRecord = { withMic { vm.record() } },
                onStop = vm::stop,
                onBtMode = vm::setBtMode,
                onSettings = { showSettings = true },
                onImport = { pickFile.launch(arrayOf("audio/*")) },
                onShare = vm::export,
                onSelect = vm::select, onMute = vm::toggleMute, onSolo = vm::toggleSolo, onRename = vm::rename, onDelete = vm::delete,
                onVolume = vm::setVolume, onPan = vm::setPan, onEq = vm::setEq, onReverb = vm::setReverb,
                project = project, projects = projects,
                onNewProject = vm::newProject, onOpenProject = vm::openProject,
                onRenameProject = vm::renameProject, onDeleteProject = vm::deleteProject,
            )
        }
        }
    }
}
