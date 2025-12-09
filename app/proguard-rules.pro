# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep Bluetooth classes
-keep class android.bluetooth.** { *; }

# Keep NMEA formatter methods
-keep class com.airmass.xctrack.nmea.** { *; }

# Keep atmospheric calculator
-keep class com.airmass.xctrack.calc.** { *; }

# Keep BLE service
-keep class com.airmass.xctrack.ble.** { *; }
