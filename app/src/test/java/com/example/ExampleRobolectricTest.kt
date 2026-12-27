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
      currentVersion = com.example.BuildConfig.VERSION_NAME,
      latestVersion = "1.9",
      releaseNotes = "GitHub notes",
      downloadPageUrl = "https://github.com/aki28nk/Bentoki-Notes/releases/tag/v1.9",
      hasUpdate = true,
      apkAssetName = "BentokiNotes-v1.9-release.apk",
      apkDownloadUrl = "https://github.com/aki28nk/Bentoki-Notes/releases/download/v1.9/BentokiNotes-v1.9-release.apk"
    )
    val pushed = com.example.data.WhatsNewAnnouncement(
      version = "v1.9",
      title = "New Release",
      message = "Admin highlight"
    )
    val merged = com.example.util.AppUpdateChecker.merge(gh, pushed)
    assertTrue(merged.hasUpdate)
    assertTrue(merged.apkDownloadUrl.endsWith(".apk"))
    assertTrue(merged.releaseNotes == "Admin highlight")
  }

  @Test
  fun `AppUpdateChecker handles v1_8 and v1_9 versions correctly`() {
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.9", "1.8"))
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.8", "1.7"))
    assertFalse(com.example.util.AppUpdateChecker.isVersionNewer("1.7", "1.8"))
    assertFalse(com.example.util.AppUpdateChecker.isVersionNewer("1.8", "1.8"))
  }

  @Test
  fun `defaultFirebaseOptions has required non-blank parameters for fallback`() {
    val options = com.example.firebase.defaultFirebaseOptions
    assertNotNull(options.applicationId)
    assertTrue(options.applicationId.isNotBlank())
    assertNotNull(options.apiKey)
    assertTrue(options.apiKey.isNotBlank())
    assertNotNull(options.projectId)
    assertTrue(!options.projectId.isNullOrBlank())
  }

  @Test
  fun `UiSoundPlayer cat bioacoustic methods can be invoked safely`() {
    // Verifies synthesis algorithms execute safely
    com.example.util.UiSoundPlayer.playCatMeow()
    com.example.util.UiSoundPlayer.playCatGrrrr()
    com.example.util.UiSoundPlayer.playCatBigEye()
    assertTrue(com.example.util.UiSoundPlayer.enabled)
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
