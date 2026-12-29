package com.bconf.qrscan

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ScanModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val model = ScanModel()

    @Before fun setup() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun photoWinsOverLateFramesAndRepeatedPickerEvents() {
        val pending = CompletableDeferred<String>()
        assertTrue(model.beginSelection())
        model.onFrame("late")
        assertFalse(model.beginSelection())
        model.readSelection { pending.await() }
        dispatcher.scheduler.runCurrent()
        model.onFrame("another frame")
        model.readSelection { "duplicate" }
        model.cancelSelection()
        model.restart()
        assertEquals(ScanState.Reading, model.state)
        pending.complete("photo")
        dispatcher.scheduler.runCurrent()
        model.onFrame("another frame")
        assertEquals("photo", (model.state as ScanState.Result).text)
        model.restart()
        assertEquals(ScanState.Scanning, model.state)
    }

    @Test
    fun cancelAndRetryAfterUnreadableOrMissingQr() {
        model.beginSelection()
        model.cancelSelection()
        assertEquals(ScanState.Scanning, model.state)
        model.beginSelection()
        model.readSelection { throw IOException() }
        dispatcher.scheduler.runCurrent()
        assertEquals(ScanState.Error.Unreadable, model.state)
        assertTrue(model.beginSelection())
        model.readSelection { null }
        dispatcher.scheduler.runCurrent()
        assertEquals(ScanState.Error.NoCode, model.state)
        model.onFrame("first")
        model.onFrame("second")
        assertEquals("first", (model.state as ScanState.Result).text)
    }

    @Test
    fun restoredPickerAndCancelledReadReturnToScanning() {
        model.readSelection { throw CancellationException() }
        dispatcher.scheduler.runCurrent()
        assertTrue(model.state.canScan)
        assertTrue(model.beginSelection())
    }

    @Test
    fun cancelledReadCannotOverwriteRetry() {
        val pending = CompletableDeferred<String>()
        model.beginSelection()
        model.readSelection { pending.await() }
        dispatcher.scheduler.runCurrent()
        model.cancelRead()
        assertTrue(model.beginSelection())
        model.readSelection { "retry" }
        pending.complete("old")
        dispatcher.scheduler.runCurrent()
        assertEquals("retry", (model.state as ScanState.Result).text)
    }

    @Test
    fun captureOwnsTheResultUntilItFinishesOrIsCancelled() {
        val pending = CompletableDeferred<String>()
        model.capture { pending.await() }
        dispatcher.scheduler.runCurrent()
        model.onFrame("stale frame")
        model.capture { "duplicate" }
        assertFalse(model.beginSelection())
        assertEquals(ScanState.Capturing, model.state)
        pending.complete("still")
        dispatcher.scheduler.runCurrent()
        assertEquals("still", (model.state as ScanState.Result).text)
        model.restart()
        model.capture { null }
        dispatcher.scheduler.runCurrent()
        assertEquals(ScanState.Error.NoCode, model.state)
        model.capture { throw IOException() }
        dispatcher.scheduler.runCurrent()
        assertEquals(ScanState.Error.Unreadable, model.state)
        model.capture { "late" }
        model.cancelRead()
        model.onFrame("resumed")
        dispatcher.scheduler.runCurrent()
        assertEquals("resumed", (model.state as ScanState.Result).text)
    }
}
