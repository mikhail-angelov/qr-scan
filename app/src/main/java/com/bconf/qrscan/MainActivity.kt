package com.bconf.qrscan

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.viewModels
import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect

private const val CAMERA = Manifest.permission.CAMERA

class MainActivity : ComponentActivity() {
    private val scan by viewModels<ScanModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        setContent {
            ScanLayout {
                val state = scan.state
                if (state is ScanState.Result) {
                    BackHandler(onBack = scan::restart)
                    ResultScreen(
                        result = state,
                        onCopy = { copy(state.text) },
                        onOpen = ::open,
                        onRestart = scan::restart,
                    )
                } else {
                    Scanner(state)
                }
            }
        }
    }

    @Composable
    private fun Scanner(state: ScanState) {
        var allowed by remember { mutableStateOf(false) }
        var settings by rememberSaveable { mutableStateOf(false) }
        var resumed by remember { mutableStateOf(false) }
        var unavailable by remember { mutableStateOf(false) }
        LifecycleResumeEffect(Unit) {
            resumed = true
            allowed = checkSelfPermission(CAMERA) == PackageManager.PERMISSION_GRANTED
            if (allowed) settings = false
            onPauseOrDispose {
                resumed = false
                if (scan.state is ScanState.Capturing) scan.cancelRead()
            }
        }
        val permission = rememberLauncherForActivityResult(RequestPermission()) { granted ->
            allowed = granted
            settings = !granted && !shouldShowRequestPermissionRationale(CAMERA)
        }
        val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri == null) {
                scan.cancelSelection()
            } else {
                val resolver = applicationContext.contentResolver
                scan.readSelection { readPhoto(resolver, uri) }
            }
        }

        BackHandler(enabled = state.busy, onBack = scan::cancelRead)
        val action = cameraAction(allowed, settings, unavailable)
        ScannerScreen(
            cameraAction = action,
            active = resumed && (state.canScan || state is ScanState.Capturing),
            reading = state is ScanState.Reading,
            capturing = state is ScanState.Capturing,
            onCapture = scan::capture,
            error = when (state) {
                ScanState.Error.NoCode -> stringResource(R.string.no_code)
                ScanState.Error.Unreadable -> stringResource(R.string.unreadable)
                else -> null
            },
            onCancelRead = scan::cancelRead,
            onCamera = {
                scan.restart()
                when (action) {
                    CameraAction.Retry -> unavailable = false
                    CameraAction.Settings -> startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
                    )
                    CameraAction.RequestPermission -> permission.launch(CAMERA)
                    CameraAction.Live -> Unit
                }
            },
            onPhoto = {
                if (scan.beginSelection()) {
                    try {
                        picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                    } catch (_: ActivityNotFoundException) {
                        scan.cancelSelection()
                        Toast.makeText(this, R.string.no_picker, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onFailure = {
                if (scan.state is ScanState.Capturing) scan.cancelRead()
                unavailable = true
            },
            onResult = { if (resumed) scan.onFrame(it) },
        )
    }

    private fun copy(text: String) {
        val clip = ClipData.newPlainText("QR", text)
        if (Build.VERSION.SDK_INT >= 28) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
        getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    }

    private fun open(link: HttpsLink) {
        val intent = link.viewIntent()
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.open_error, Toast.LENGTH_SHORT).show()
        }
    }
}

internal fun HttpsLink.viewIntent(): Intent =
    Intent(Intent.ACTION_VIEW, address.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
