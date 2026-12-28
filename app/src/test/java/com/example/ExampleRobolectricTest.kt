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
      latestVersion = "2.0",
      releaseNotes = "GitHub notes",
      downloadPageUrl = "https://github.com/aki28nk/Bentoki-Notes/releases/tag/v2.0",
      hasUpdate = true,
      apkAssetName = "BentokiNotes-v2.0-release.apk",
      apkDownloadUrl = "https://github.com/aki28nk/Bentoki-Notes/releases/download/v2.0/BentokiNotes-v2.0-release.apk"
    )
    val pushed = com.example.data.WhatsNewAnnouncement(
      version = "v2.0",
      title = "New Release",
      message = "Admin highlight"
    )
    val merged = com.example.util.AppUpdateChecker.merge(gh, pushed)
    assertTrue(merged.hasUpdate)
    assertTrue(merged.apkDownloadUrl.endsWith(".apk"))
    assertTrue(merged.releaseNotes == "Admin highlight")
  }

  @Test
  fun `AppUpdateChecker handles v1_9_3 and earlier versions correctly`() {
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("2.0", "1.9.3"))
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.9.3", "1.9.2"))
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.9.3", "1.9.1"))
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.9.3", "1.9"))
    assertTrue(com.example.util.AppUpdateChecker.isVersionNewer("1.9.2", "1.9.1"))
    assertFalse(com.example.util.AppUpdateChecker.isVersionNewer("1.9.2", "1.9.3"))
    assertFalse(com.example.util.AppUpdateChecker.isVersionNewer("1.9.3", "1.9.3"))
  }

  @Test
  fun `ApkInstallerHelper validates APK magic bytes and resolves update paths`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val file = com.example.util.ApkInstallerHelper.getDownloadedApkFile(context, "1.9.3")
    assertTrue(file.name == "BentokiNotes-v1.9.3.apk")
    assertTrue(file.parentFile?.name == "updates")
    assertNotNull(com.example.util.ApkInstallerHelper.getUpdatesDirectory(context))

    val htmlFile = java.io.File(context.cacheDir, "fake_page.apk").apply { writeText("<html>not apk</html>") }
    val validApk = java.io.File(context.cacheDir, "valid_stub.apk").apply {
      writeBytes(byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 3, 4))
    }
    try {
      assertFalse(com.example.util.ApkInstallerHelper.isValidApkFile(htmlFile))
      assertTrue(com.example.util.ApkInstallerHelper.isValidApkFile(validApk))
    } finally {
      htmlFile.delete()
      validApk.delete()
    }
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
  fun `QrCodeHelper generates and decodes QR codes and parses payloads`() {
    val payload = com.example.util.QrCodeHelper.buildSuperShareQrPayload("A7#kP2!z")
    val bmp = com.example.util.QrCodeHelper.generateQrBitmap(payload, sizePx = 320)
    assertNotNull("QR bitmap should be generated", bmp)
    val decoded = com.example.util.QrCodeHelper.decodeQrFromBitmap(bmp!!)
    assertTrue("Expected decoded QR to match payload, got: $decoded", decoded == payload)

    val parsedCloud = com.example.util.QrCodeHelper.parseQrPayload(payload)
    assertTrue(parsedCloud is com.example.util.ParsedQrPayload.SuperShareCode && parsedCloud.code == "A7#kP2!z")

    val parsedOffline = com.example.util.QrCodeHelper.parseQrPayload("BENTOKI:eyJ2IjoxfQ")
    assertTrue(parsedOffline is com.example.util.ParsedQrPayload.OfflineNote)

    val parsedRaw = com.example.util.QrCodeHelper.parseQrPayload("XYZ123")
    assertTrue(parsedRaw is com.example.util.ParsedQrPayload.SuperShareCode && parsedRaw.code == "XYZ123")
  }

  @Test
  fun `NearbyProtocol encodes decodes service names and framed offer packets`() {
    val serviceName = com.example.util.NearbyProtocol.encodeServiceName("AB12CD", "Pixel 9 Pro")
    assertTrue(serviceName.startsWith("BTK-AB12CD-"))
    assertTrue(com.example.util.NearbyProtocol.extractPeerId(serviceName) == "AB12CD")
    assertTrue(com.example.util.NearbyProtocol.decodePeerDisplayName(serviceName).contains("Pixel"))

    val json = com.example.util.NearbyProtocol.encodeOfferJson(
      offerId = "offer-1",
      senderName = "Alice",
      senderDevice = "Pixel 9",
      kind = "note",
      title = "Trip Plan",
      items = listOf(com.example.util.NearbyTransferItem("Trip Plan", "text", "BENTOKI:eyJ2IjoxfQ"))
    )
    val baos = java.io.ByteArrayOutputStream()
    com.example.util.NearbyProtocol.writePacket(java.io.DataOutputStream(baos), json)
    val readBack = com.example.util.NearbyProtocol.readPacket(
      java.io.DataInputStream(java.io.ByteArrayInputStream(baos.toByteArray()))
    )
    val offer = com.example.util.NearbyProtocol.parseOfferJson(readBack, kotlinx.coroutines.CompletableDeferred())
    assertTrue(offer.senderName == "Alice")
    assertTrue(offer.title == "Trip Plan")
    assertTrue(offer.items.size == 1)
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
