package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseInitialized
import com.example.ui.components.isChristmasKeyword
import org.junit.Assert.assertFalse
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
  fun `configureAppCheck does not throw in JVM without google-services runtime`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val ready = configureAppCheck(context, null)
    // Either initialized cleanly or fell back to false — never crashes!
    assertTrue(ready == isFirebaseInitialized(context))
  }

  @Test
  fun `MainActivity creates without crashing`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).create()
    val activity = controller.get()
    assertNotNull("MainActivity instance should exist", activity)
    assertFalse("MainActivity should not finish on launch", activity.isFinishing)
    controller.destroy()
  }

  @Test
  fun `Christmas easter egg keyword detection works`() {
    assertTrue(isChristmasKeyword("My Christmas wishlist"))
    assertTrue(isChristmasKeyword("Santa list"))
    assertFalse(isChristmasKeyword("Grocery list"))
  }
}
