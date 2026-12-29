package com.bconf.qrscan

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import java.io.IOException
import java.nio.ByteBuffer

private val decodeHints = mapOf(
    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE, BarcodeFormat.DATA_MATRIX),
    DecodeHintType.TRY_HARDER to true,
)

private fun decode(source: LuminanceSource): String? {
    val reader = MultiFormatReader().apply { setHints(decodeHints) }
    fun read(input: LuminanceSource) = try {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(input))).text.takeIf { it.isNotBlank() }
    } catch (_: ReaderException) {
        null
    }
    return read(source) ?: read(source.invert())
}

// CameraX supplies YUV_420_888. Both readers use just the luminance plane.
class FrameDecoder {
    private var pixels = ByteArray(0)

    fun read(frame: ImageProxy): String? {
        val plane = frame.planes.first()
        val crop = frame.cropRect
        val side = minOf(crop.width(), crop.height())
        val left = crop.left + (crop.width() - side) / 2
        val top = crop.top + (crop.height() - side) / 2
        return readLuma(plane.buffer, plane.rowStride, left, top, side)
    }

    internal fun readLuma(buffer: ByteBuffer, stride: Int, left: Int, top: Int, side: Int): String? {
        if (pixels.size != side * side) pixels = ByteArray(side * side)
        for (row in 0 until side) {
            buffer.position((top + row) * stride + left)
            buffer.get(pixels, row * side, side)
        }
        return decode(PlanarYUVLuminanceSource(pixels, side, side, 0, 0, side, side, false))
    }
}

internal fun photoSampleSize(edge: Int): Int {
    var sample = 1
    while (edge > 2048L * sample) sample *= 2
    return sample
}

suspend fun readPhoto(resolver: ContentResolver, uri: Uri): String? = runInterruptible(Dispatchers.IO) {
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) throw IOException("Expected a content URI")
    // Replay the same header even for a pipe. Never reopen a provider URI for the second pass.
    val bitmap = resolver.openInputStream(uri)?.buffered()?.use { input ->
        input.mark(2 * 1024 * 1024)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(input, null, options)
        val edge = maxOf(options.outWidth, options.outHeight)
        if (edge <= 0) throw IOException("Invalid image bounds")
        input.reset()
        options.inJustDecodeBounds = false
        options.inSampleSize = photoSampleSize(edge)
        BitmapFactory.decodeStream(input, null, options)
    } ?: throw IOException("Image unavailable")
    decodeBitmap(bitmap)
}

// Try the centre at native resolution before reducing the whole viewfinder to fit in memory.
@Suppress("DEPRECATION") // The four-argument overload also works on Android 8–11.
internal fun decodeCapture(jpeg: ByteArray): String? {
    val decoder = BitmapRegionDecoder.newInstance(jpeg, 0, jpeg.size, false)
    try {
        val side = minOf(decoder.width, decoder.height)
        for (size in listOf((side / 3).coerceIn(1, 2048), side)) {
            val left = (decoder.width - size) / 2
            val top = (decoder.height - size) / 2
            val region = Rect(left, top, left + size, top + size)
            val options = BitmapFactory.Options().apply { inSampleSize = photoSampleSize(size) }
            val bitmap = decoder.decodeRegion(region, options) ?: continue
            decodeBitmap(bitmap)?.let { return it }
        }
        return null
    } finally {
        decoder.recycle()
    }
}

private fun decodeBitmap(bitmap: Bitmap): String? {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = try {
        if (width > 2048 || height > 2048) throw IOException("Image too large")
        IntArray(width * height).also { bitmap.getPixels(it, 0, width, 0, 0, width, height) }
    } finally {
        bitmap.recycle()
    }
    return decode(RGBLuminanceSource(width, height, pixels))
}
