# Keep Kotlin Serialization routes & models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** { *** Companion; }
-keepclasseswithmembers class com.example.ui.navigation.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep Room database & entities (library consumer rules handle Coil, Media3, ML Kit, Biometric)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
