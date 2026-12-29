package com.bconf.qrscan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class CameraAction { RequestPermission, Settings, Retry, Live }

fun cameraAction(allowed: Boolean, settings: Boolean, unavailable: Boolean): CameraAction = when {
    !allowed -> if (settings) CameraAction.Settings else CameraAction.RequestPermission
    unavailable -> CameraAction.Retry
    else -> CameraAction.Live
}

sealed interface ScanState {
    data object Scanning : ScanState
    data object Selecting : ScanState
    data object Reading : ScanState
    data object Capturing : ScanState
    enum class Error : ScanState { NoCode, Unreadable }
    class Result(val text: String) : ScanState {
        val link = HttpsLink.parse(text)
    }

    val busy: Boolean get() = this is Reading || this is Capturing
    val canScan: Boolean get() = this is Scanning || this is Error
}

// Survives configuration changes. QR contents never enter saved instance state.
class ScanModel : ViewModel() {
    private var reading: Job? = null
    var state by mutableStateOf<ScanState>(ScanState.Scanning)
        private set

    fun onFrame(text: String) {
        if (state.canScan) state = ScanState.Result(text)
    }

    fun beginSelection(): Boolean {
        if (!state.canScan) return false
        state = ScanState.Selecting
        return true
    }

    fun cancelSelection() {
        if (state is ScanState.Selecting) state = ScanState.Scanning
    }

    fun readSelection(read: suspend () -> String?) {
        // After process recreation the system picker can deliver a result to a fresh model.
        if (state !is ScanState.Selecting && state !is ScanState.Scanning) return
        startRead(ScanState.Reading, read)
    }

    fun capture(read: suspend () -> String?) {
        if (state.canScan) startRead(ScanState.Capturing, read)
    }

    private fun startRead(nextState: ScanState, read: suspend () -> String?) {
        state = nextState
        reading = viewModelScope.launch {
            val next = try {
                read()?.let { ScanState.Result(it) } ?: ScanState.Error.NoCode
            } catch (e: CancellationException) {
                if (isActive) state = ScanState.Scanning
                throw e
            } catch (_: Exception) {
                ScanState.Error.Unreadable
            }
            if (isActive) state = next
        }
    }

    fun cancelRead() {
        if (!state.busy) return
        reading?.cancel()
        state = ScanState.Scanning
    }

    fun restart() {
        if (state is ScanState.Result || state is ScanState.Error) state = ScanState.Scanning
    }
}
