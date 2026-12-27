package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp

private const val TAG = "AppCheckInit"

fun isFirebaseInitialized(context: Context): Boolean {
    return try {
        FirebaseApp.getApps(context).isNotEmpty()
    } catch (e: Exception) {
        Log.w(TAG, "Unable to inspect FirebaseApp instances", e)
        false
    }
}

fun configureAppCheck(context: Context, intent: Intent?): Boolean {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            val app = FirebaseApp.initializeApp(context)
            if (app == null) {
                Log.w(TAG, "FirebaseApp could not be initialized (google-services.json missing or unconfigured). Falling back to local mode.")
                return false
            }
        }
        AppCheckProviderInstaller.install(context, intent)
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        isFirebaseInitialized(context)
    }
}

