# BOUNZE! Release R8 / ProGuard Configuration
# Preserves Media3 ExoPlayer (HLS, DASH, OkHttpDataSource, MediaSession),
# Room Database, Kotlinx Serialization, OkHttp/Okio, Firebase, and Glance Widgets.

# --- Core Kotlin & Annotations ---
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault
-keep class kotlin.Metadata { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# --- Glance Home Screen Widgets ---
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-keep class com.example.orng.widgets.** { *; }

# --- Media3 ExoPlayer, HLS, DASH, OkHttp DataSource & MediaSession ---
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.exoplayer.hls.** { *; }
-keep class androidx.media3.exoplayer.dash.** { *; }
-keep class androidx.media3.datasource.okhttp.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class androidx.media3.extractor.metadata.icy.** { *; }
-dontwarn androidx.media3.**

# --- OkHttp & Okio (Native HTTP/2 Streaming & Downloads) ---
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Kotlinx Serialization ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.orng.**$$serializer { *; }
-keepclassmembers class com.example.orng.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.orng.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Room Database Entities & DAOs ---
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# --- Firebase & Google Auth ---
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
}

# BOUNZE_KEEP_RULES
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keep class com.example.orng.data.** { *; }
-keep class com.example.orng.online.** { *; }
-keep class com.example.orng.lyrics.** { *; }
-keep class com.example.orng.widgets.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class androidx.media3.** { *; }
-keep class androidx.glance.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.jsoup.**
