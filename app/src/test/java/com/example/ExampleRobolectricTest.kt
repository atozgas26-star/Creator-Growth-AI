package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.ServiceLocator
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `firebase resources and services initialize and app opens to auth screen`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val requiredResNames = listOf(
      "google_app_id",
      "project_id",
      "default_web_client_id",
      "firestore_database_id"
    )
    requiredResNames.forEach { resName ->
      val resId = context.resources.getIdentifier(resName, "string", context.packageName)
      assertTrue("Expected compiled string resource $resName", resId != 0)
      assertTrue("Expected non-blank $resName", context.getString(resId).isNotBlank())
    }

    composeTestRule.waitForIdle()

    assertTrue("Expected FirebaseApp initialized", FirebaseApp.getApps(context).isNotEmpty())
    assertNotNull("Expected FirebaseAuth instance", Firebase.auth)
    assertNotNull("Expected Cloud Firestore instance", ServiceLocator.firestore(context))

    // Must open to AuthScreen (Sign in with Google), NOT Firebase Setup Required
    assertEquals(
      "Firebase Setup Required screen must not appear when google-services.json is configured",
      0,
      composeTestRule.onAllNodesWithTag("firebase_retry_button").fetchSemanticsNodes().size
    )
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "xxxhdpi")
  fun `main activity launches at xxxhdpi without upscaling raster drawables`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val resIds = listOf(
      R.drawable.img_hero_creator,
      R.drawable.img_connect_youtube,
      R.drawable.ic_launcher_art
    )
    resIds.forEach { resId ->
      val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeResource(context.resources, resId, opts)
      assertTrue("Expected width <= 1024 at xxxhdpi, got ${opts.outWidth}", opts.outWidth in 1..1024)
      assertTrue("Expected height <= 1024 at xxxhdpi, got ${opts.outHeight}", opts.outHeight in 1..1024)
    }

    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    assertNotNull(controller.get())
    controller.pause().stop().destroy()
  }
}
