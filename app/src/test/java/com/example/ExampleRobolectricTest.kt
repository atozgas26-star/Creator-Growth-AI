package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `main activity launches without crashing`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    assertNotNull(activity)
    controller.pause().stop().destroy()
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
