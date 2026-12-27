package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseInitialized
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
  fun `google services client id resolves cleanly when bundled`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val clientResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    val appIdResId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
    if (appIdResId != 0) {
      assertTrue("default_web_client_id should exist alongside google_app_id", clientResId != 0)
      assertTrue("default_web_client_id should be non-blank", context.getString(clientResId).isNotBlank())
      assertTrue("FirebaseApp should initialize cleanly when google-services.json is bundled", configureAppCheck(context, null))
    }
  }

  @Test
  fun `AppUpdateChecker merges GitHub APK download URL with pushed announcement`() {
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.6", "1.5"))
    assertFalse(com.example.util.AppUpdateChecker.isVersionNewer("1.5", "1.5"))

    val gh = com.example.util.AppUpdateInfo(
      currentVersion = "1.5",
      latestVersion = "1.6",
      releaseNotes = "GitHub notes",
      downloadPageUrl = "https://github.com/aki28nk/Bentoki-Notes/releases/tag/v1.6",
      hasUpdate = true,
      apkAssetName = "BentokiNotes-v1.6-release.apk",
      apkDownloadUrl = "https://github.com/aki28nk/Bentoki-Notes/releases/download/v1.6/BentokiNotes-v1.6-release.apk"
    )
    val pushed = com.example.data.WhatsNewAnnouncement(
      version = "v1.6",
      title = "New Release",
      message = "Admin highlight"
    )
    val merged = com.example.util.AppUpdateChecker.merge(gh, pushed)
    assertTrue(merged.hasUpdate)
    assertTrue(merged.apkDownloadUrl.endsWith(".apk"))
    assertTrue(merged.releaseNotes == "Admin highlight")
  }

  @Test
  fun `MainActivity creates without crashing`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).create()
    val activity = controller.get()
    assertNotNull("MainActivity instance should exist", activity)
    assertFalse("MainActivity should not finish on launch", activity.isFinishing)
    controller.destroy()
  }
}
