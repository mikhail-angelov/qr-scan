package com.bconf.qrscan

import android.graphics.ImageFormat
import android.util.Size
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.TorchState
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.TapToFocusInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resumeWithException

class TorchControl(val enabled: Boolean, val toggle: () -> Unit)

class ZoomControl(val state: ZoomState, val select: (Float) -> Unit)

@Composable
fun Camera(
    modifier: Modifier,
    capturing: Boolean,
    onCaptureReady: (suspend () -> String?) -> Unit,
    onTorch: (TorchControl) -> Unit,
    onZoom: (ZoomControl) -> Unit,
    onResult: (String) -> Unit,
    onFailure: () -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val controller = remember {
        LifecycleCameraController(context).apply {
            isPinchToZoomEnabled = true
            isTapToFocusEnabled = true
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
            imageCaptureResolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(Size(4096, 3072), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
                )
                .build()
            imageAnalysisResolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(Size(1440, 1080), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
                )
                .build()
        }
    }
    val takingPhoto by rememberUpdatedState(capturing)
    var focus by remember { mutableStateOf<TapToFocusInfo?>(null) }
    val view = remember {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }
    Box(modifier) {
        AndroidView(factory = { view }, modifier = Modifier.matchParentSize())
        val info = focus
        val point = info?.tapPoint
        if (info != null && point != null && info.focusState != CameraController.TAP_TO_FOCUS_NOT_STARTED) {
            val color = when (info.focusState) {
                CameraController.TAP_TO_FOCUS_STARTED -> Color.White
                CameraController.TAP_TO_FOCUS_FOCUSED -> Color(0xFF79F5D4)
                else -> Color(0xFFFFBD80)
            }
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(point.x, point.y)
                drawCircle(Color.Black.copy(alpha = 0.4f), 27.dp.toPx(), center, style = Stroke(4.dp.toPx()))
                drawCircle(color, 27.dp.toPx(), center, style = Stroke(2.dp.toPx()))
            }
        }
    }

    DisposableEffect(controller, owner) {
        val worker = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        val decoder = FrameDecoder()
        var active = true
        var cameraStates: LiveData<CameraState>? = null
        val cameraObserver = Observer<CameraState> { state ->
            if (active && state.error?.type == CameraState.ErrorType.CRITICAL) {
                active = false
                onFailure()
            }
        }
        val focusObserver = Observer<TapToFocusInfo> { focus = it }
        val zoomObserver = Observer<ZoomState> { state ->
            if (active) {
                onZoom(ZoomControl(state) { ratio ->
                    if (active) controller.setZoomRatio(ratio)
                })
            }
        }
        val torchObserver = Observer<Int> { value ->
            if (active && controller.cameraInfo?.hasFlashUnit() == true) {
                val enabled = value == TorchState.ON
                onTorch(TorchControl(enabled) {
                    val command = controller.enableTorch(!enabled)
                    command.addListener({
                        if (active && runCatching { command.get() }.isFailure) {
                            Toast.makeText(context, R.string.torch_error, Toast.LENGTH_SHORT).show()
                        }
                    }, main)
                })
            }
        }
        val ready = controller.initializationFuture
        ready.addListener({
            if (!active) return@addListener
            try {
                ready.get()
                controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS or CameraController.IMAGE_CAPTURE)
                if (!controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    controller.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                }
                controller.setImageAnalysisAnalyzer(worker) { frame ->
                    val text = try {
                        if (takingPhoto) null else decoder.read(frame)
                    } catch (_: RuntimeException) {
                        null
                    } finally {
                        frame.close()
                    }
                    if (text != null) main.execute {
                        if (active) onResult(text)
                    }
                }
                controller.bindToLifecycle(owner)
                view.controller = controller
                view.doOnLayout {
                    if (!active) return@doOnLayout
                    cameraStates = controller.cameraInfo?.cameraState
                    cameraStates?.observe(owner, cameraObserver)
                    controller.torchState.observe(owner, torchObserver)
                    controller.zoomState.observe(owner, zoomObserver)
                    controller.tapToFocusInfoState.observe(owner, focusObserver)
                    onCaptureReady { controller.captureQr() }
                }
            } catch (_: Exception) {
                active = false
                onFailure()
            }
        }, main)

        onDispose {
            active = false
            cameraStates?.removeObserver(cameraObserver)
            controller.torchState.removeObserver(torchObserver)
            controller.zoomState.removeObserver(zoomObserver)
            controller.tapToFocusInfoState.removeObserver(focusObserver)
            controller.clearImageAnalysisAnalyzer()
            view.controller = null
            controller.unbind()
            worker.shutdown()
        }
    }
}

// CameraX delivers JPEG data in memory. Release the camera buffer before decoding crops.
private suspend fun CameraController.captureQr(): String? = suspendCancellableCoroutine { result ->
    takePicture(Dispatchers.IO.asExecutor(), object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
            val decoded = runCatching {
                val jpeg = image.use {
                    if (!result.isActive) return
                    check(it.format == ImageFormat.JPEG)
                    val buffer = it.planes.first().buffer
                    ByteArray(buffer.remaining()).also { bytes -> buffer.get(bytes) }
                }
                decodeCapture(jpeg)
            }
            result.resumeWith(decoded)
        }

        override fun onError(exception: ImageCaptureException) {
            result.resumeWithException(exception)
        }
    })
}
