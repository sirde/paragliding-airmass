# AirMass XCTrack Setup Guide

## Step 1: Install Android Studio

1. Download Android Studio from https://developer.android.com/studio
2. Install with default settings
3. Launch Android Studio and complete the setup wizard

## Step 2: Open the Project

1. Open Android Studio
2. Select "Open" from the welcome screen
3. Navigate to the AirMass project folder
4. Click OK to open the project
5. Wait for Gradle sync to complete (this may take several minutes the first time)

## Step 3: Resolve Dependencies

Android Studio should automatically download all dependencies. If you encounter issues:

1. Go to File → Sync Project with Gradle Files
2. If errors persist, go to File → Invalidate Caches / Restart

## Step 4: Set Up an Android Device

### Option A: Physical Device (Recommended for BLE testing)

1. Enable Developer Options on your Android device:
   - Go to Settings → About Phone
   - Tap "Build Number" 7 times
   - Return to Settings → System → Developer Options

2. Enable USB Debugging:
   - In Developer Options, turn on "USB Debugging"

3. Connect your device via USB:
   - Connect to computer
   - Allow USB debugging when prompted
   - Device should appear in Android Studio's device dropdown

### Option B: Emulator (Limited BLE support)

1. In Android Studio, go to Tools → Device Manager
2. Click "Create Device"
3. Select a device definition (e.g., Pixel 5)
4. Select a system image (API 26 or higher)
5. Click Finish

**Note**: BLE peripheral mode may not work on emulators. Physical device recommended.

## Step 5: Build and Run

1. Select your device from the device dropdown (top toolbar)
2. Click the green "Run" button (or press Shift+F10)
3. Wait for the app to build and install
4. The app should launch automatically on your device

## Step 6: Grant Permissions

When the app first launches:

1. Grant Bluetooth permissions when prompted
2. If asked, allow the app to make the device discoverable

## Step 7: Test the App

### Basic Functionality Test

1. Enter test values:
   - Temperature: 20.0 °C
   - Relative Humidity: 60.0 %
   - Static Air Pressure: 1013.25 hPa

2. Verify calculated values appear:
   - Potential Temperature: ~293.XX K
   - Specific Humidity: ~8.XX g/kg

3. Check NMEA Preview shows formatted sentences

### BLE Transmission Test

1. Tap "Start Transmission" button
2. Status should change to "Disconnected" (waiting for connection)
3. Device is now advertising as "AirMass Sensor"

## Step 8: Connect from XCTrack

### Prerequisites

- XCTrack app installed on the same or different Android device
- Bluetooth enabled on both devices

### Connection Steps

1. Open XCTrack app
2. Go to Menu → Settings → Sensors
3. Tap "Add new sensor" or "Scan for sensors"
4. Look for "AirMass Sensor" in the list
5. Tap to connect
6. Status in AirMass app should change to "Connected"

### Verify Data Reception

1. In XCTrack, check that sensor data is being received:
   - Look for pressure readings
   - Look for temperature readings
   - Check External Data widget for calculated values

2. Try changing values in AirMass app to see updates in XCTrack

## Troubleshooting

### Build Errors

**"SDK location not found"**
- Create `local.properties` file in project root
- Add line: `sdk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk` (Windows)
- Or: `sdk.dir=/Users/YourUsername/Library/Android/sdk` (Mac)

**Gradle sync failed**
- Check internet connection
- Try File → Sync Project with Gradle Files
- Try Build → Clean Project, then Build → Rebuild Project

### Runtime Errors

**"BLE not supported"**
- Device doesn't support Bluetooth Low Energy
- Try a different device with BLE support

**"Bluetooth must be enabled"**
- Enable Bluetooth in device settings
- Grant Bluetooth permissions when prompted

**"Failed to start BLE service"**
- Check Bluetooth permissions are granted
- Restart the app
- Restart Bluetooth on the device

### Connection Issues

**XCTrack doesn't see "AirMass Sensor"**
- Ensure transmission is started in AirMass app
- Check Bluetooth is enabled on both devices
- Try moving devices closer together
- Restart both apps

**Connection drops frequently**
- Keep devices close together
- Check battery optimization isn't killing the app
- Disable battery optimization for both apps

## Next Steps

### Phase 2: Real Sensor Integration

To add support for physical sensors:

1. Identify your sensor type (BME280, BMP280, etc.)
2. Add BLE client functionality to connect to sensor
3. Parse sensor data format
4. Replace mock input with sensor readings

Relevant files to modify:
- `MainActivity.kt`: Add sensor connection UI
- Create new `SensorService.kt` in `ble/` package
- Update `BlePeripheralService.kt` to accept external data

### Testing Checklist

- [ ] App builds without errors
- [ ] UI displays and responds to input
- [ ] Calculations are accurate
- [ ] NMEA preview shows correct format
- [ ] BLE advertising starts successfully
- [ ] XCTrack can discover the device
- [ ] Connection establishes successfully
- [ ] Data transmits at 1Hz rate
- [ ] XCTrack receives and displays data
- [ ] Calculated values appear in External Data widget

## Support Resources

- [Android Bluetooth Guide](https://developer.android.com/guide/topics/connectivity/bluetooth)
- [Android BLE Guide](https://developer.android.com/guide/topics/connectivity/bluetooth/ble-overview)
- [XCTrack Documentation](https://xctrack.org/)
- [LK8EX1 Specification](https://github.com/LK8000/LK8000/blob/master/Docs/LK8EX1.txt)

## Common Development Tasks

### Viewing Logs

1. Open Android Studio → Logcat (bottom panel)
2. Filter by "AirMass" or "BlePeripheralService"
3. Check for error messages or connection status

### Debugging

1. Set breakpoints in code (click left margin)
2. Click "Debug" button instead of "Run"
3. App will pause at breakpoints
4. Inspect variables and step through code

### Modifying Transmission Rate

In `MainActivity.kt`, change:
```kotlin
private const val TRANSMISSION_INTERVAL_MS = 1000L // 1 Hz
```

To 500ms for 2Hz, or 2000ms for 0.5Hz

### Adding New Atmospheric Calculations

1. Add calculation method to `AtmosphericCalculator.kt`
2. Update `AtmosphericData` data class with new field
3. Add formatting to `NmeaFormatter.kt`
4. Update UI in `activity_main.xml` and `MainActivity.kt`
