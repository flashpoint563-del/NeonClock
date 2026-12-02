# ProGuard / R8 Rules for NeonClock
# Preserves main entry points and wallpaper service for release builds

-keep class com.garl1ck.neonclock.MyWallpaperService { *; }
-keep class com.garl1ck.neonclock.MainActivity { *; }

# Preserve line numbers for stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
