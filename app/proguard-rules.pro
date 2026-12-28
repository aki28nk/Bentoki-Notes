# Bentoki Notes R8 / ProGuard keep rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep classes, Firestore document models, and update metadata models
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.** { *; }
-keep class com.example.util.AppUpdateInfo { *; }
-keep class com.example.util.WhatsNewEntry { *; }

# Keep Firestore PropertyName & Parcelable members
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keepnames class * implements android.os.Parcelable
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Keep Firebase initialization, Auth, App Check & Credential Manager Google Sign-In classes
-keep class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.google.firebase.FirebaseApp { *; }
-keep class com.google.firebase.FirebaseOptions { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.android.gms.common.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep in-app update & installer state models
-keep class com.example.util.DownloadState { *; }
-keep class com.example.util.DownloadState$* { *; }

# Defensive dontwarns for optional transitive JVM references
-dontwarn javax.annotation.**
-dontwarn sun.misc.Unsafe
-dontwarn org.conscrypt.**
-dontwarn io.grpc.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.slf4j.**
-dontwarn java.lang.invoke.StringConcatFactory

# Keep ZXing QR codec & Nearby share models
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
-keep class com.example.util.NearbyPeer { *; }
-keep class com.example.util.IncomingNearbyOffer { *; }
-keep class com.example.util.NearbyTransferState { *; }
