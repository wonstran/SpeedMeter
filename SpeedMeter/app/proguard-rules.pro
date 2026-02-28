# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# Keep MPAndroidChart classes
-keep class com.github.mikephil.charting.** { *; }

# Keep model classes
-keep class com.speedmeter.app.** { *; }
