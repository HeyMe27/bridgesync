# BridgeSync ProGuard Rules

# Keep ANCS/AMS UUID constants
-keep class com.bridgesync.watch.data.ble.BleConstants { *; }

# Keep data classes for Room
-keep class com.bridgesync.watch.data.local.entity.** { *; }

# Keep domain models
-keep class com.bridgesync.watch.domain.model.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Hilt
-keepclasseswithmembers class * {
    @dagger.hilt.* <methods>;
}
