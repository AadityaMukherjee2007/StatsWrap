# StatsWrap ProGuard / R8 rules
# Conservative rules to keep the build green under R8 minification.

# ---------------------------------------------------------------------------
# Room
# ---------------------------------------------------------------------------
# Room generates implementation classes that rely on reflection over @Entity
# and @Dao classes. Keep all Room internals and any subclass of RoomDatabase.
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.paging.**

# Our entities — Room requires field-name preservation for @ColumnInfo mappings.
-keep class com.statswrap.data.Category { *; }
-keep class com.statswrap.data.LogEntry { *; }
-keep class com.statswrap.data.DailyWrap { *; }
-keep class com.statswrap.data.UserSettings { *; }

# ---------------------------------------------------------------------------
# Hilt / Dagger
# ---------------------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep class * extends dagger.hilt.android.internal.managers.* { *; }
-keep,allowobfuscation,allowshrinking @dagger.hilt.android.lifecycle.HiltViewModel class *
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# ---------------------------------------------------------------------------
# Compose
# ---------------------------------------------------------------------------
# Most Compose rules ship in the default android-optimize.txt proguard file,
# but a few extras are useful for runtime stability.
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# ---------------------------------------------------------------------------
# Coroutines
# ---------------------------------------------------------------------------
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# ---------------------------------------------------------------------------
# DataStore (Preferences)
# ---------------------------------------------------------------------------
-keep class androidx.datastore.preferences.protobuf.** { *; }
-dontwarn androidx.datastore.**

# ---------------------------------------------------------------------------
# Firebase (optional — only loaded if google-services.json is added)
# ---------------------------------------------------------------------------
-dontwarn com.google.firebase.**

# ---------------------------------------------------------------------------
# Kotlin metadata — keep so reflection-based libs (Hilt, Room) still work
# after R8 strips class names.
# ---------------------------------------------------------------------------
-keep class kotlin.Metadata { *; }
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, Exceptions

# ---------------------------------------------------------------------------
# Standard Android keep rules
# ---------------------------------------------------------------------------
# Keep custom Views and View constructors used by reflection / XML inflation.
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
}
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
# Keep enum values()/valueOf() for any Room TypeConverters using enums.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
