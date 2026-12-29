package com.bconf.qrscan

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.filters.SdkSuppress
import org.junit.Rule
import org.junit.Test

@SdkSuppress(minSdkVersion = 29)
class ScanUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun pickerShowsPreviewAndOnlyOpensLinkWhenTapped() {
        withQrPhoto(320, "HTTPS://Example.org/Case") { uri ->
            Intents.init()
            try {
                Intents.intending(anyIntent()).respondWith(ActivityResult(Activity.RESULT_OK, Intent().setData(uri)))
                compose.onNodeWithText(compose.activity.getString(R.string.choose_photo)).performClick()
                compose.waitUntil(10_000) {
                    compose.onAllNodesWithText("example.org").fetchSemanticsNodes().isNotEmpty()
                }
                val view = hasAction(Intent.ACTION_VIEW)
                Intents.intended(view, Intents.times(0))
                compose.onNodeWithText(compose.activity.getString(R.string.open_link)).performScrollTo().performClick()
                Intents.intended(view, Intents.times(1))
                compose.onNodeWithText(compose.activity.getString(R.string.scan_again)).performScrollTo().performClick()
                compose.onNodeWithText(compose.activity.getString(R.string.choose_photo)).assertExists()
            } finally {
                Intents.release()
            }
        }
    }
}
