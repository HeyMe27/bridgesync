# BridgeSync Watch Face ProGuard Rules

# Keep Watch Face Service
-keep class com.bridgesync.watchface.BridgeSyncWatchFaceService { *; }

# Keep Wear OS watchface classes
-keep class androidx.wear.watchface.** { *; }
-keep class androidx.wear.watchface.style.** { *; }
-keep class androidx.wear.watchface.complications.** { *; }
