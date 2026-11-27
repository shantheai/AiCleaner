# AI Cleaner — Release ProGuard / R8 Rules
# Preserves AndroidX ExifInterface, Room Databases/Entities, DataStore, and Hardware Crypto helpers.

-keep class androidx.exifinterface.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

-keep class com.example.data.database.** { *; }
-keep class com.example.domain.model.** { *; }
-keepclassmembers class * {
    @androidx.room.ColumnInfo <fields>;
    @androidx.room.PrimaryKey <fields>;
}

# Keep Quick Settings Tile, JobService, Widget, and Automation Receiver entry points
-keep public class com.example.service.** { *; }
-keep public class com.example.widget.** { *; }

# Keep offline diagnostics & privacy analyzer models for release builds
-keep class com.example.diagnostics.** { *; }
-keep class com.example.security.** { *; }

# Keep TensorFlow Lite native methods and support classes
-keep class org.tensorflow.lite.** { *; }
-keep class org.tensorflow.lite.support.** { *; }
-dontwarn org.tensorflow.lite.**

# Keep OSMDroid offline map rendering and archive tile providers
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Keep Jetpack Media3 Transformer, Effects, and hardware encoder bridges
-keep class androidx.media3.transformer.** { *; }
-keep class androidx.media3.effect.** { *; }
-keep class androidx.media3.common.** { *; }
-dontwarn androidx.media3.**

# Keep modular optional cloud sync bridge boundary
-keep class com.example.data.sync.** { *; }

# Keep source file and line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
