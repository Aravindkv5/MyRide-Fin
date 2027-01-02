# Keep Room database schema entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep BuildConfig fields used in Settings/About
-keep class com.myride.vehicletracker.BuildConfig { *; }

# Keep Firebase model metadata / play-services reflection safe
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**
-dontwarn org.w3c.dom.**
