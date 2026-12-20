# Keep Compose runtime & activity entry points
-keep class com.perio.app.MainActivity { *; }
-keep class com.perio.app.PerioApplication { *; }

# Keep FileProvider for in-app APK installation
-keep class androidx.core.content.FileProvider { *; }

# Preserve source file and line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Remove verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
