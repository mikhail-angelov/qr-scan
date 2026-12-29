package com.bconf.qrscan

import com.google.zxing.BarcodeFormat
import com.google.zxing.datamatrix.DataMatrixWriter
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

class CameraTest {
    @Test
    fun permissionTakesPriorityOverPreviousCameraFailure() {
        assertEquals(CameraAction.RequestPermission, cameraAction(false, false, true))
        assertEquals(CameraAction.Settings, cameraAction(false, true, true))
        assertEquals(CameraAction.Retry, cameraAction(true, true, true))
        assertEquals(CameraAction.Live, cameraAction(true, false, false))
    }

    @Test
    fun decodesCroppedLumaRowsWithPaddingAndInvertedContrast() {
        val decoder = FrameDecoder()
        val side = 160
        val stride = 256
        val left = 43
        val top = 23
        val buffer = ByteBuffer.allocateDirect((top + side) * stride)
        for (inverted in listOf(false, true)) {
            val text = "offline-$inverted"
            val code = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, side, side)
            for (y in 0 until side) for (x in 0 until side) {
                val value = if (code[x, y] xor inverted) 0 else 255
                buffer.put((y + top) * stride + x + left, value.toByte())
            }
            assertEquals(text, decoder.readLuma(buffer, stride, left, top, side))
        }
    }

    @Test
    fun readsDataMatrixSurroundedByEmptySpace() {
        val text = "offline-data-matrix-12345"
        val matrix = DataMatrixWriter().encode(text, BarcodeFormat.DATA_MATRIX, 160, 160)
        val side = 720
        val frame = ByteBuffer.wrap(ByteArray(side * side) { 0xff.toByte() })
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) frame.put((y + 271) * side + x + 248, 0)
        }
        assertEquals(text, FrameDecoder().readLuma(frame, side, 0, 0, side))
    }
}
