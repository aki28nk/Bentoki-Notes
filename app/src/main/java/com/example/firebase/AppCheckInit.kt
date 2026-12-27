package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

import com.google.firebase.FirebaseOptions

private const val TAG = "AppCheckInit"

// Built-in fallback Firebase configuration so GitHub Actions and debug APKs always have Cloud Sign-In enabled
val defaultFirebaseOptions: FirebaseOptions by lazy {
    FirebaseOptions.Builder()
        .setApplicationId("1:823346729972:android:4b247735c8ba2977279fa1")
        .setApiKey("AIzaSyCnEM7E5Iegzub4VeDtQjKjLU6SNHyu4IY")
        .setProjectId("gen-lang-client-0350815048")
        .setStorageBucket("gen-lang-client-0350815048.firebasestorage.app")
        .setGcmSenderId("823346729972")
        .build()
}

fun isFirebaseInitialized(context: Context): Boolean {
    return try {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    } catch (e: Exception) {
        Log.w(TAG, "Unable to inspect FirebaseApp instances", e)
        false
    }
}

fun configureAppCheck(context: Context, intent: Intent?): Boolean {
    return try {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            val app = try {
                FirebaseApp.initializeApp(appContext)
            } catch (e: Exception) {
                Log.w(TAG, "Standard initializeApp threw; using fallback FirebaseOptions: ${e.message}")
                null
            } ?: run {
                FirebaseApp.initializeApp(appContext, defaultFirebaseOptions)
            }
            if (app == null) {
                Log.w(TAG, "FirebaseApp could not be initialized. Falling back to local mode.")
                return false
            }
        }
        try {
            AppCheckProviderInstaller.install(context, intent)
        } catch (e: Exception) {
            Log.w(TAG, "AppCheck install skipped: ${e.message}")
        }
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        isFirebaseInitialized(context)
    }
}

