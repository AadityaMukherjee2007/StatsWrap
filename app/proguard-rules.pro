# ProGuard / R8 rules for StatsWrap
# Conservative rules — keep what's known to break under minification.

# ---------- Room ----------
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Database class * { *; }

# Generated Room code (Impl suffix classes) is referenced via reflection.
-keep class **_Impl { *; }

# ---------- Hilt / Dagger ----------
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keep class * extends dagger.hilt.android.internal.managers.** { *; }
-keep class hilt_aggregated_deps.** { *; }
-keep class dagger.hilt.internal.aggregatedroot.codegen.** { *; }
-keep class dagger.hilt.android.internal.lifecycle.** { *; }

# ---------- Kotlinx Coroutines ----------
-dontwarn kotlinx.coroutines.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# ---------- Kotlin metadata ----------
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }

# ---------- Compose ----------
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}

# ---------- Keep generic signatures for Retrofit-like reflective libs (future-proofing) ----------
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes *Annotation*

# ---------- App entry points (referenced by manifest) ----------
-keep public class com.statswrap.MainActivity { *; }
-keep public class com.statswrap.StatsWrapApp { *; }
