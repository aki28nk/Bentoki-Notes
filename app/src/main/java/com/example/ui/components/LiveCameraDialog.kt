package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.view.Display
import android.view.Surface
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.SolarYellow
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun LiveCameraDialog(
    onPhotoCaptured: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val composeLifecycleOwner = LocalLifecycleOwner.current
    val lifecycleOwner = remember(context, composeLifecycleOwner) {
        var ctx: android.content.Context? = context
        var found: androidx.lifecycle.LifecycleOwner? = null
        while (ctx is android.content.ContextWrapper) {
            if (ctx is androidx.lifecycle.LifecycleOwner) {
                found = ctx
                break
            }
            ctx = ctx.baseContext
        }
        found ?: (ctx as? androidx.lifecycle.LifecycleOwner) ?: composeLifecycleOwner
    }
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var isCapturing by remember { mutableStateOf(false) }
    var showFlashPulse by remember { mutableStateOf(false) }

    var fallbackTempUri by remember { mutableStateOf<Uri?>(null) }
    val systemCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = fallbackTempUri
        if (success && uri != null) {
            scope.launch {
                val saved = ImageStorageHelper.importImageFromUri(context, uri, prefix = "cam")
                if (saved != null) {
                    haptics.success()
                    onPhotoCaptured(saved)
                } else {
                    Toast.makeText(context, "Could not save photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            cameraError = "Camera permission is needed to take a live photo."
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val hostView = LocalView.current
    var displayRotation by remember {
        mutableIntStateOf(hostView.display?.rotation ?: Surface.ROTATION_0)
    }
    var previewUseCase by remember { mutableStateOf<Preview?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(displayRotation)
            .build()
    }
    LaunchedEffect(flashMode) {
        imageCapture.flashMode = flashMode
    }
    LaunchedEffect(displayRotation, previewUseCase) {
        imageCapture.targetRotation = displayRotation
        previewUseCase?.targetRotation = displayRotation
    }

    DisposableEffect(context) {
        val dm = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                val rot = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                if (rot != displayRotation) displayRotation = rot
            }
        }
        dm?.registerDisplayListener(listener, null)
        onDispose { dm?.unregisterDisplayListener(listener) }
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(hasPermission, lensFacing) {
        if (!hasPermission) return@DisposableEffect onDispose { }
        var disposed = false
        var provider: ProcessCameraProvider? = null
        try {
            val future = ProcessCameraProvider.getInstance(context)
            val listener = Runnable {
                if (disposed) return@Runnable
                try {
                    provider = future.get()
                    if (disposed) return@Runnable
                    val preview = Preview.Builder()
                        .setTargetRotation(displayRotation)
                        .build()
                        .also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                    previewUseCase = preview
                    imageCapture.targetRotation = displayRotation
                    val selector = CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build()
                    provider?.unbindAll()
                    provider?.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    cameraError = null
                } catch (e: Exception) {
                    cameraError = e.localizedMessage ?: "Live camera unavailable on this device."
                }
            }
            future.addListener(listener, ContextCompat.getMainExecutor(context))
        } catch (e: Exception) {
            cameraError = e.localizedMessage ?: "Live camera unavailable on this device."
        }
        onDispose {
            disposed = true
            previewUseCase = null
            try {
                provider?.unbindAll()
            } catch (_: Exception) { }
        }
    }

    fun launchSystemCameraFallback() {
        try {
            val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
            val file = File(dir, "photo_${UUID.randomUUID()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            fallbackTempUri = uri
            systemCameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Camera unavailable: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun capturePhoto() {
        if (isCapturing) return
        isCapturing = true
        haptics.tap()
        showFlashPulse = true
        scope.launch {
            delay(130)
            showFlashPulse = false
        }
        val dir = File(context.filesDir, "note_images").apply { mkdirs() }
        val outFile = File(dir, "cam_${UUID.randomUUID()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(outFile).build()
        try {
            imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        isCapturing = false
                        haptics.success()
                        onPhotoCaptured(outFile.absolutePath)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        isCapturing = false
                        Toast.makeText(context, "Capture failed: ${exception.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        } catch (e: Exception) {
            isCapturing = false
            Toast.makeText(context, "Capture failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // Force white status & navigation bar icons over the black live camera viewfinder
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, dialogView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val isLandscape = maxWidth > maxHeight
            val isTablet = minOf(maxWidth, maxHeight) >= 600.dp

            if (hasPermission && cameraError == null) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 460.dp)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1F1F24),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Camera",
                                tint = SolarYellow,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = cameraError ?: "Camera permission required",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!hasPermission) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color.Black),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Allow Camera", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Button(
                                onClick = { launchSystemCameraFallback() },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color.Black),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Open Camera App", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Shutter flash pulse
            AnimatedVisibility(
                visible = showFlashPulse,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.6f))
                )
            }

            val shutterScale by animateFloatAsState(
                targetValue = if (isCapturing) 0.86f else 1f,
                animationSpec = spring(dampingRatio = 0.5f),
                label = "shutter_scale"
            )
            val flashIcon = when (flashMode) {
                ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
                else -> Icons.Rounded.FlashAuto
            }

            if (isLandscape) {
                // Landscape layout: close badge at top-left, full control rail on right edge!
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(16.dp)
                ) {
                    IconButton(
                        onClick = { haptics.tap(); onDismiss() },
                        modifier = Modifier.size(48.dp).testTag("live_camera_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = if (isTablet) 28.dp else 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                flashMode = when (flashMode) {
                                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("live_camera_flash")
                        ) {
                            Icon(flashIcon, contentDescription = "Toggle flash", tint = SolarYellow)
                        }
                    }

                    if (hasPermission && cameraError == null) {
                        Box(
                            modifier = Modifier
                                .size(if (isTablet) 90.dp else 78.dp)
                                .scale(shutterScale)
                                .clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = !isCapturing) { capturePhoto() }
                                .testTag("live_camera_shutter"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp,
                                    color = Color.Black
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                        CameraSelector.LENS_FACING_FRONT
                                    } else {
                                        CameraSelector.LENS_FACING_BACK
                                    }
                                },
                                modifier = Modifier.fillMaxSize().testTag("live_camera_flip")
                            ) {
                                Icon(
                                    Icons.Rounded.Cameraswitch,
                                    contentDescription = "Switch camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            } else {
                // Portrait & Tablet Portrait layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = if (isTablet) 32.dp else 16.dp, vertical = 14.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.5f)) {
                        IconButton(
                            onClick = { haptics.tap(); onDismiss() },
                            modifier = Modifier.size(48.dp).testTag("live_camera_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
                        }
                    }

                    Surface(shape = RoundedCornerShape(24.dp), color = Color.Black.copy(alpha = 0.5f)) {
                        Text(
                            text = if (isTablet) "Live Photo • Tablet" else "Live Photo",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.5f)) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                flashMode = when (flashMode) {
                                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("live_camera_flash")
                        ) {
                            Icon(flashIcon, contentDescription = "Toggle flash", tint = SolarYellow)
                        }
                    }
                }

                if (hasPermission && cameraError == null) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 32.dp, vertical = if (isTablet) 36.dp else 28.dp)
                            .align(Alignment.BottomCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.size(54.dp))

                        Box(
                            modifier = Modifier
                                .size(if (isTablet) 90.dp else 82.dp)
                                .scale(shutterScale)
                                .clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = !isCapturing) { capturePhoto() }
                                .testTag("live_camera_shutter"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp,
                                    color = Color.Black
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                        CameraSelector.LENS_FACING_FRONT
                                    } else {
                                        CameraSelector.LENS_FACING_BACK
                                    }
                                },
                                modifier = Modifier.fillMaxSize().testTag("live_camera_flip")
                            ) {
                                Icon(
                                    Icons.Rounded.Cameraswitch,
                                    contentDescription = "Switch camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
