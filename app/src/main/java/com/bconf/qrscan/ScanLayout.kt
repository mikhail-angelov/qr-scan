package com.bconf.qrscan

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF0B1020)
private val Panel = Color(0xFF1C2740)
private val Blue = Color(0xFF405BFC)
private val Mint = Color(0xFF79F5D4)
private val Muted = Color(0xFFB4C0D8)
private val StrokeColor = Color.White.copy(alpha = 0.11f)

@Composable
fun ScanLayout(content: @Composable () -> Unit) {
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showPrivacy) { showPrivacy = false }
    MaterialTheme(colorScheme = darkColorScheme(primary = Mint, background = Night)) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF142144), Night, Night)))
                .safeDrawingPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Logo(38)
                Text(stringResource(R.string.app_name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { showPrivacy = !showPrivacy },
                    colors = ButtonDefaults.textButtonColors(contentColor = Mint),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.background(Mint.copy(alpha = 0.09f), CircleShape),
                ) {
                    Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(17.dp))
                    Text(
                        stringResource(if (showPrivacy) R.string.back else R.string.privacy),
                        Modifier.padding(start = 6.dp),
                    )
                }
            }
            if (showPrivacy) PrivacyScreen() else content()
        }
    }
}

@Composable
private fun PrivacyScreen() {
    val resources = LocalResources.current
    val policy = remember(resources) {
        resources.openRawResource(R.raw.privacy).bufferedReader().use { it.readText().trim() }
    }
    Column(
        Modifier.widthIn(max = 520.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.privacy_title), color = Color.White, style = MaterialTheme.typography.headlineSmall)
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                for (paragraph in policy.split("\n\n")) {
                    if ('\n' in paragraph) {
                        Text(paragraph.substringBefore('\n'), color = Mint, fontWeight = FontWeight.SemiBold)
                    }
                    Text(paragraph.substringAfter('\n'), color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
                }
            }
        }
    }
}

@Composable
private fun Logo(size: Int) {
    Image(
        painterResource(R.drawable.ic_launcher_foreground), null,
        Modifier.size(size.dp).background(Blue, RoundedCornerShape(30)),
    )
}

@Composable
private fun Action(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val shape = RoundedCornerShape(18.dp)
    Button(
        onClick = onClick,
        modifier = modifier.border(1.dp, StrokeColor, shape),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) Blue else Panel,
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(14.dp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp))
        Text(
            label, Modifier.padding(start = 9.dp), fontSize = 16.sp,
            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun Heading(title: String, subtitle: String) {
    Text(
        title, color = Color.White, fontSize = 26.sp, lineHeight = 32.sp,
        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
    )
    Text(
        subtitle, Modifier.padding(top = 8.dp), color = Muted, fontSize = 15.sp,
        lineHeight = 21.sp, textAlign = TextAlign.Center,
    )
}

@Composable
private fun ZoomBar(control: ZoomControl) {
    val state = control.state
    val steps = listOf(1f, 2f, 4f, 6f).filter { it in state.minZoomRatio..state.maxZoomRatio }
    if (steps.size < 2) return
    Row(
        Modifier.padding(top = 14.dp).background(Panel, CircleShape).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (ratio in steps) {
            val selected = state.zoomRatio == ratio
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(if (selected) Mint else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton) { control.select(ratio) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${ratio.toInt()}×", color = if (selected) Night else Color.White,
                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
fun ScannerScreen(
    cameraAction: CameraAction,
    active: Boolean,
    reading: Boolean,
    capturing: Boolean,
    onCapture: (suspend () -> String?) -> Unit,
    error: String?,
    onCamera: () -> Unit,
    onPhoto: () -> Unit,
    onCancelRead: () -> Unit,
    onFailure: () -> Unit,
    onResult: (String) -> Unit,
) {
    val live = cameraAction == CameraAction.Live
    val running = active && live
    var capture by remember(running) { mutableStateOf<(suspend () -> String?)?>(null) }
    var zoom by remember(running) { mutableStateOf<ZoomControl?>(null) }
    var torch by remember(running) { mutableStateOf<TorchControl?>(null) }

    BoxWithConstraints(Modifier.widthIn(max = 420.dp).fillMaxSize()) {
        val hasZoom = (zoom?.state?.maxZoomRatio ?: 1f) >= 2f && maxHeight >= 250.dp
        val compact = maxHeight < 420.dp
        Column(
            Modifier.fillMaxSize().padding(vertical = if (compact) 2.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.weight(1f, fill = false).widthIn(max = 360.dp).aspectRatio(1f)
                    .clip(RoundedCornerShape(32.dp)).background(Panel),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    running -> Camera(
                        modifier = Modifier.fillMaxSize(),
                        capturing = capturing,
                        onCaptureReady = { capture = it },
                        onTorch = { torch = it },
                        onZoom = { zoom = it },
                        onResult = onResult,
                        onFailure = onFailure,
                    )
                    reading -> CircularProgressIndicator(color = Mint)
                    else -> Placeholder()
                }
                Corners()
                if (capturing) {
                    Box(
                        Modifier.fillMaxSize().background(Night.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator(color = Mint) }
                }
            }
            if (hasZoom) {
                if (capturing) Spacer(Modifier.height(68.dp))
                else zoom?.let { ZoomBar(it) }
            }
            if (!compact) {
                Spacer(Modifier.height(if (hasZoom) 12.dp else 20.dp))
                val title = when {
                    reading || capturing -> stringResource(R.string.reading)
                    cameraAction == CameraAction.Retry -> stringResource(R.string.unavailable)
                    cameraAction == CameraAction.Settings -> stringResource(R.string.access_off)
                    else -> stringResource(R.string.scan_title)
                }
                Text(
                    title, color = Color.White, fontSize = 25.sp, lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
            }
            val hint = when {
                capturing -> stringResource(R.string.steady)
                reading -> stringResource(R.string.processing)
                cameraAction == CameraAction.Retry -> stringResource(R.string.retry_hint)
                live && hasZoom -> stringResource(R.string.zoom_hint)
                live -> stringResource(R.string.focus_hint)
                cameraAction == CameraAction.Settings -> stringResource(R.string.settings_hint)
                else -> stringResource(R.string.start_hint)
            }
            // Reserve the same two lines for guidance, progress and errors.
            Text(
                error ?: hint, Modifier.padding(top = 6.dp),
                color = if (error == null) Muted else Color(0xFFFFBDAD),
                minLines = 2, maxLines = 2, fontSize = 15.sp, lineHeight = 21.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(if (compact) 6.dp else 16.dp))
            if (!live && !reading) {
                val label = when {
                    cameraAction == CameraAction.Retry -> stringResource(R.string.retry)
                    cameraAction == CameraAction.Settings -> stringResource(R.string.settings)
                    else -> stringResource(R.string.camera)
                }
                Action(label, R.drawable.ic_camera, onCamera, Modifier.fillMaxWidth(), primary = true)
                Spacer(Modifier.height(12.dp))
            }
            val shutter = capture
            when {
                reading || capturing -> Action(
                    stringResource(R.string.cancel), R.drawable.ic_cancel, onCancelRead, Modifier.fillMaxWidth(),
                )
                shutter == null -> Action(
                    stringResource(R.string.choose_photo), R.drawable.ic_image, onPhoto, Modifier.fillMaxWidth(),
                )
                else -> Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPhoto, Modifier.size(54.dp).background(Panel, CircleShape)) {
                        Icon(painterResource(R.drawable.ic_image), stringResource(R.string.choose_photo), tint = Color.White)
                    }
                    Action(
                        stringResource(R.string.capture), R.drawable.ic_camera, { onCapture(shutter) },
                        Modifier.weight(1f), primary = true,
                    )
                    torch?.let { control ->
                        IconButton(
                            onClick = control.toggle,
                            modifier = Modifier.size(54.dp).background(if (control.enabled) Mint else Panel, CircleShape),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_flash),
                                if (control.enabled) stringResource(R.string.torch_off) else stringResource(R.string.torch_on),
                                tint = if (control.enabled) Night else Color.White,
                            )
                        }
                    }
                }
            }
            if (!compact) Text(
                stringResource(R.string.no_history), Modifier.padding(top = 16.dp),
                color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Placeholder() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.radialGradient(listOf(Color(0xFF304989), Color(0xFF121D36)), radius = size.width * 0.7f))
        val step = size.width / 16
        for (x in 1..15) for (y in 1..15) {
            drawCircle(Color.White.copy(alpha = 0.13f), 1.dp.toPx(), Offset(step * x, step * y))
        }
        drawCircle(Blue.copy(alpha = 0.12f), size.width * 0.31f)
        drawCircle(StrokeColor, size.width * 0.31f, style = Stroke(1.dp.toPx()))
        drawCircle(StrokeColor, size.width * 0.41f, style = Stroke(1.dp.toPx()))
    }
    Logo(100)
}

@Composable
private fun Corners() {
    Canvas(Modifier.fillMaxSize().padding(14.dp).aspectRatio(1f)) {
        val r = 18.dp.toPx()
        val path = Path().apply {
            moveTo(0f, r * 2)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            lineTo(r * 2, 0f)
        }
        repeat(4) {
            rotate(it * 90f) {
                drawPath(path, Color.Black.copy(alpha = 0.24f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                drawPath(path, Mint, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun ResultScreen(
    result: ScanState.Result,
    onCopy: () -> Unit,
    onOpen: (HttpsLink) -> Unit,
    onRestart: () -> Unit,
) {
    val text = result.text
    val link = result.link
    val host = link?.host
    var copied by remember(text) { mutableStateOf(false) }
    Column(
        Modifier.widthIn(max = 480.dp).fillMaxSize().verticalScroll(rememberScrollState())
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_check), null,
            Modifier.background(Mint.copy(alpha = 0.12f), CircleShape).padding(16.dp).size(32.dp),
            tint = Mint,
        )
        Spacer(Modifier.height(18.dp))
        Heading(
            if (host == null) stringResource(R.string.contents) else stringResource(R.string.https),
            if (host == null) stringResource(R.string.local_result) else stringResource(R.string.check_domain),
        )
        val shape = RoundedCornerShape(22.dp)
        Column(
            Modifier.padding(vertical = 24.dp).fillMaxWidth().background(Panel, shape)
                .border(1.dp, StrokeColor, shape).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (host != null) {
                Text(host, color = Mint, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            }
            Text(text, color = Color.White, fontSize = 16.sp, lineHeight = 24.sp)
        }
        if (link != null) {
            Action(stringResource(R.string.open_link), R.drawable.ic_external, { onOpen(link) }, Modifier.fillMaxWidth(), primary = true)
            Spacer(Modifier.height(12.dp))
        }
        Action(
            if (copied) stringResource(R.string.copied) else stringResource(R.string.copy),
            if (copied) R.drawable.ic_check else R.drawable.ic_copy,
            { onCopy(); copied = true }, Modifier.fillMaxWidth(), primary = host == null,
        )
        Spacer(Modifier.height(12.dp))
        Action(stringResource(R.string.scan_again), R.drawable.ic_scan, onRestart, Modifier.fillMaxWidth())
    }
}
