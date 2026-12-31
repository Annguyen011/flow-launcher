# Flow Launcher ProGuard / R8 Rules

# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.flow.launcher.**$$serializer { *; }
-keepclassmembers class com.flow.launcher.** {
    *** Companion;
}
-keepclasseswithmembers class com.flow.launcher.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Strip debug/verbose Log calls in release builds for lean DEX & zero runtime log overhead
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
