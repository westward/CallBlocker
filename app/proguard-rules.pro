# Keep all model classes used by Room
-keep class ua.cv.westward.smscallblocker.model.** { *; }
-keep class ua.cv.westward.smscallblocker.persistence.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keepattributes *Annotation*

# Room
-keep class androidx.room.** { *; }
