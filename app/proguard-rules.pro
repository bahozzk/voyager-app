# ============================================================
# Voyager (com.bahoz.voyager) — R8 / ProGuard Kuralları
# ============================================================

# Satır numaralarını crash raporları için koru
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Generic tip imzaları, annotation'lar ve inner class'lar (Retrofit, Gson, Firestore)
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Voyager DTO, Entity, Model ve Route sınıfları
-keep class com.bahoz.voyager.data.remote.dto.** { *; }
-keep class com.bahoz.voyager.data.local.** { *; }
-keep class com.bahoz.voyager.domain.models.** { *; }
-keep class com.bahoz.voyager.core.navigation.Route** { *; }

# Retrofit 3 + OkHttp 4 + Gson
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# kotlinx.serialization (Navigation 3 Route sınıfları)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.bahoz.voyager.**$$serializer { *; }
-keepclassmembers class com.bahoz.voyager.** {
    *** Companion;
}

# Room Database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Firebase Auth & Firestore
-keepattributes Exceptions
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# AndroidX Credentials & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# OSMDroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Coil
-dontwarn coil.**

# Coroutines
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.**

# kotlinx-serialization-core 1.9.0 references Kotlin 2.2+ kotlin.time.Instant
# while kotlin-stdlib is pinned to 2.1.10 in app/build.gradle.kts.
-dontwarn kotlin.time.Instant
-dontwarn kotlin.time.Instant$Companion
