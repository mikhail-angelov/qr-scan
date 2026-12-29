package com.bconf.qrscan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

// Render the real screens with public examples. Never read a camera, gallery or clipboard.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StoreScreensTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h640dp-port-xxhdpi")
    fun english() = render("en-US", "Choose photo", "Library pickup\nShelf B · Box 42")

    @Test
    @Config(qualifiers = "ru-rRU-w360dp-h640dp-port-xxhdpi")
    fun russian() = render("ru-RU", "Выбрать фото", "Выдача книг\nСтеллаж Б · Ячейка 42")

    @Test
    @Config(sdk = [26, 35], qualifiers = "ru-rRU-w320dp-h568dp-port-xhdpi")
    fun compactScreenKeepsPhotoButtonInPlace() {
        val activity = compose.activity
        val choice = compose.onNodeWithText("Выбрать фото")
        val before = choice.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.runOnIdle {
            assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            val model = ViewModelProvider(activity)[ScanModel::class.java]
            model.beginSelection()
            model.readSelection { null }
        }
        compose.onNodeWithText("QR или Data Matrix не найден.").assertIsDisplayed()
        assertEquals(before, choice.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithText("О данных").performClick()
        compose.onNodeWithText("Конфиденциальность").assertIsDisplayed()
        compose.onNodeWithText("Назад").performClick()
        choice.assertIsDisplayed()
    }

    private fun render(locale: String, photoButton: String, example: String) {
        val dir = File("build/store/$locale").apply { mkdirs() }
        val activity = compose.activity
        renderBrand(activity, dir, locale)
        val model = compose.runOnIdle { ViewModelProvider(activity)[ScanModel::class.java] }

        fun save(name: String) {
            compose.runOnIdle {
                val root = activity.window.decorView
                assertEquals(1080, root.width)
                assertEquals(1920, root.height)
                val image = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                image.setHasAlpha(false)
                root.draw(Canvas(image))
                File(dir, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                image.recycle()
            }
        }

        compose.onNodeWithText(photoButton).assertExists()
        save("01")
        compose.runOnIdle { model.onFrame("https://example.org/library") }
        compose.onNodeWithText("example.org").assertExists()
        save("02")
        compose.runOnIdle {
            model.restart()
            model.onFrame(example)
        }
        compose.onNodeWithText(example).assertExists()
        save("03")
        compose.onNodeWithText(activity.getString(R.string.privacy)).performClick()
        compose.onNodeWithText(activity.getString(R.string.privacy_title)).assertExists()
        save("04")
    }
}
