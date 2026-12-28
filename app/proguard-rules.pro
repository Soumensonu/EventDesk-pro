# EventDesk Pro ProGuard / R8 Production Rules (Group 6 Final Release)

# Preserve source line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room Database Entities, DAOs & Generated Implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class **_Impl { *; }
-dontwarn androidx.room.paging.**

# Jetpack Compose & Material 3
-keepclassmembers class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}

# Moshi & Retrofit / OkHttp
-keepattributes Signature, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepclassmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep class com.squareup.moshi.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Gson (transitive safety)
-keepattributes Signature
-keepclassmembers class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Coil Image Loading
-dontwarn coil.**

# NanoHTTPD (Local Wi-Fi QR Sync Server)
-keep class fi.iki.elonen.** { *; }
-dontwarn fi.iki.elonen.**

# ZXing Core (Native QR Code Generation)
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# WorkManager (Google Drive BYOC Background Sync)
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.work.** { *; }
-dontwarn androidx.work.**

# EventDesk Pro Sync Engine DTOs, Entities & Dormant Cloud Stub
-keep class com.example.core.types.** { *; }
-keep class com.example.core.sync.** { *; }
-keep class com.example.feature.sync.** { *; }
-keep class com.example.core.database.** { *; }
-keep class com.example.core.db.** { *; }
-keep class com.example.core.pdf.** { *; }
-keep class com.example.core.update.** { *; }
-keep class com.example.core.ai.** { *; }
-keep class com.example.feature.ai.** { *; }
