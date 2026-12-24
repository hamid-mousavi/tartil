# Keep kotlinx.serialization generated serializers & metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.data.**$$serializer { *; }
-keepclassmembers class com.example.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Media3 / ExoPlayer services & reflection-based classes
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.datasource.** { *; }
-keep class androidx.media3.database.** { *; }
-keep class com.example.player.QuranPlaybackService { *; }
-keep class com.example.player.QuranDownloadService { *; }

# Keep DataStore Preferences protobuf classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep Vosk and JNA native reflection bridges intact under R8
-keep class org.vosk.** { *; }
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.** { public *; }
-keepattributes Signature

# Suppress harmless warnings from optional Media3/Coroutines/JNA annotations
-dontwarn org.checkerframework.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn androidx.media3.**
-dontwarn java.awt.**
-dontwarn javax.swing.**
