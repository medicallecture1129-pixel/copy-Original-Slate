# Keep app entrypoints, Navigation @Serializable routes, Room entities, and models
-keep class com.example.MainActivity { *; }
-keep class com.example.*Route* { *; }
-keep class com.example.NotePdfApp { *; }
-keep class com.example.widget.NotePdfWidgetProvider { *; }
-keep class com.example.overlay.** { *; }
-keep class com.example.recording.** { *; }
-keep class com.example.model.** { *; }
-keep class com.example.sync.** { *; }
-keep class com.example.security.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.data.local.entity.** { *; }
-keep class com.example.data.preferences.** { *; }
-keep class com.example.pdf.BackupAndReminderManager$* { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Kotlinx Serialization generated serializers for @Serializable routes and models
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.SerializationKt
-keep @kotlinx.serialization.Serializable class com.example.** { *; }
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}

# Consumer rules from PDFBox-Android, ML Kit, Firebase, CameraX, Room are included automatically.
-dontwarn com.tom_roush.**
-dontwarn org.bouncycastle.**
-dontwarn java.awt.**
-dontwarn javax.swing.**
-dontwarn javax.naming.**
-dontwarn com.google.mlkit.**
-dontwarn com.google.firebase.**
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# Strip verbose/debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

