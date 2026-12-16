# Keep kotlinx.serialization annotations on backup models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

# Room generated code references
-keep class * extends androidx.room.RoomDatabase { *; }
