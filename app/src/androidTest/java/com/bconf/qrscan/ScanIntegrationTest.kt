package com.bconf.qrscan

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class ScanIntegrationTest {
    @Test
    fun readsSmallCodeFromCentreAndFallsBackToWiderCrop() {
        for (x in listOf(1472, 720)) {
            val text = "capture-$x"
            val code = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 128, 128)
            val photo = Bitmap.createBitmap(3072, 2304, Bitmap.Config.ARGB_8888)
            photo.eraseColor(Color.WHITE)
            for (row in 0 until 128) for (col in 0 until 128) {
                if (code[col, row]) photo.setPixel(x + col, 1088 + row, Color.BLACK)
            }
            val jpeg = ByteArrayOutputStream()
            assertTrue(photo.compress(Bitmap.CompressFormat.JPEG, 95, jpeg))
            photo.recycle()
            assertEquals(text, decodeCapture(jpeg.toByteArray()))
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun readsSmallAndLargePhotosWithoutCameraPermission() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(PackageManager.PERMISSION_DENIED, context.checkSelfPermission(Manifest.permission.CAMERA))
        val resolver = context.contentResolver
        for (size in listOf(256, 2304)) {
            val text = "offline-$size"
            withQrPhoto(size, text) { uri ->
                assertEquals(text, runBlocking { readPhoto(resolver, uri) })
            }
        }
    }

    @Test
    fun cancelledPickerCanRetryAndReadSurvivesRecreation() {
        val pending = CompletableDeferred<String>()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val model = ViewModelProvider(activity)[ScanModel::class.java]
                assertTrue(model.beginSelection())
                model.cancelSelection()
                assertTrue(model.beginSelection())
                model.readSelection { pending.await() }
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                val model = ViewModelProvider(activity)[ScanModel::class.java]
                assertEquals(ScanState.Reading, model.state)
                pending.complete("from photo")
            }
            scenario.onActivity { activity ->
                val result = ViewModelProvider(activity)[ScanModel::class.java].state as ScanState.Result
                assertEquals("from photo", result.text)
            }
        }
    }

    @Test
    fun externalIntentUsesTheDisplayedHostAndPreservesEscapes() {
        val link = requireNotNull(HttpsLink.parse("HTTPS://ExAmPlE.org/ABC?X=%2B#Case"))
        val intent = link.viewIntent()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertEquals(link.host, intent.data?.host)
        assertEquals("https://example.org/ABC?X=%2B#Case", intent.dataString)
    }
}

@RequiresApi(29)
internal fun withQrPhoto(size: Int, text: String, check: (Uri) -> Unit) {
    val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val photo = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "qr-test-$size.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
    try {
        val row = IntArray(size)
        for (y in 0 until size) {
            for (x in row.indices) row[x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            photo.setPixels(row, 0, size, 0, y, size, 1)
        }
        requireNotNull(resolver.openOutputStream(uri)).use {
            assertTrue(photo.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        photo.recycle()
        check(uri)
    } finally {
        resolver.delete(uri, null, null)
    }
}
