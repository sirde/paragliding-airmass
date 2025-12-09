# AirMass XCTrack Sensor Emulator

Android app that emulates a Bluetooth Low Energy (BLE) atmospheric sensor device to send meteorological data to the XCTrack paragliding app.

## Features

- **Mock Sensor Input**: Manual input for Temperature, Relative Humidity, and Static Air Pressure
- **Atmospheric Calculations**:
  - Potential Temperature (θ)
  - Specific Humidity (q)
- **Dual Protocol Support**:
  - **LK8EX1**: Standard NMEA sentence for pressure and temperature
  - **XCTOD**: XCTrack Open Data format for calculated values
- **BLE Peripheral Mode**: Emulates a sensor device that XCTrack can connect to
- **Real-time Preview**: View NMEA sentences before transmission
- **Connection Status**: Monitor XCTrack connection state

## Technical Details

### Atmospheric Calculations

**Potential Temperature (θ)**:
```
θ = T × (P₀/P)^(R/cp)
where:
  T = temperature in Kelvin
  P = pressure in hPa
  P₀ = 1000 hPa (reference pressure)
  R/cp = 0.286 (gas constant ratio for dry air)
```

**Specific Humidity (q)**:
```
q = 0.622 × e / (P - 0.378 × e)
where:
  e = actual vapor pressure (from RH and T)
  P = atmospheric pressure
```

### NMEA Protocols

**LK8EX1 Format**:
```
$LK8EX1,<pressure>,<altitude>,<vario>,<temperature>,<battery>,*<checksum>
```
- pressure: hPa × 100 (e.g., 1013.25 → 101325)
- altitude: 99999 (unavailable, since pressure is provided)
- vario: 0 cm/s (not measuring vertical speed)
- temperature: °C (integer)
- battery: percentage + 1000

**XCTOD Format**:
```
$XCTOD,Pot Temp,<θ> K,Spec Hum,<q> g/kg,Rel Hum,<RH> %
```

### BLE Configuration

- **Service UUID**: `0000FFE0-0000-1000-8000-00805F9B34FB`
- **Characteristic UUID**: `0000FFE1-0000-1000-8000-00805F9B34FB`
- **Device Name**: "AirMass Sensor"
- **Transmission Rate**: 1 Hz (1 message per second)
- **Properties**: Read + Notify

## Requirements

- Android 8.0 (API 26) or higher
- Bluetooth Low Energy support
- Bluetooth permissions (requested at runtime)

## How to Use

1. **Install the app** on your Android device
2. **Grant Bluetooth permissions** when prompted
3. **Enter atmospheric values**:
   - Temperature (°C)
   - Relative Humidity (%)
   - Static Air Pressure (hPa)
4. **Review calculated values**:
   - Potential Temperature (θ) in Kelvin
   - Specific Humidity (q) in g/kg
5. **Start transmission**:
   - Tap "Start Transmission"
   - App begins advertising as "AirMass Sensor"
6. **Connect from XCTrack**:
   - Open XCTrack app
   - Go to Settings → External Devices
   - Scan for and connect to "AirMass Sensor"
7. **Monitor connection status** in the app

## Project Structure

```
app/src/main/java/com/airmass/xctrack/
├── calc/
│   └── AtmosphericCalculator.kt    # Meteorological calculations
├── nmea/
│   └── NmeaFormatter.kt            # LK8EX1 and XCTOD formatters
├── ble/
│   └── BlePeripheralService.kt     # BLE peripheral implementation
└── ui/
    └── MainActivity.kt              # Main app UI and logic
```

## Building

1. Open project in Android Studio
2. Sync Gradle files
3. Build → Make Project
4. Run on device or emulator with BLE support

## Roadmap

### Phase 1: Mock Input ✓ (Current)
- Manual input for T, RH, P
- BLE transmission to XCTrack
- Real-time calculations

### Phase 2: Real Sensor Integration (Next)
- Connect to Bluetooth atmospheric sensors
- Receive data from BME280/BMP280 sensors
- Data pipeline: Physical Sensor → App → XCTrack

### Phase 3: Enhanced Features
- Multiple sensor support
- Data logging and history
- Calibration settings
- Widget for quick access

## Testing with XCTrack

1. Install XCTrack on the same or different Android device
2. Start transmission in AirMass app
3. In XCTrack:
   - Settings → External Devices
   - Enable Bluetooth
   - Scan for devices
   - Select "AirMass Sensor"
4. Verify data reception:
   - Check pressure and temperature in XCTrack
   - View calculated values in External Data widget

## Known Limitations

- Mock data input only (physical sensors not yet implemented)
- Requires separate device or multi-app support for testing
- Battery percentage hardcoded to 100%

## References

- [XCTrack Open Data Format](https://xctrack.org/XCTrackOpenData.html)
- [LK8EX1 Specification](https://github.com/LK8000/LK8000/blob/master/Docs/LK8EX1.txt)
- [XCTrack External Devices](https://xctrack.org/External_Devices.html)

## License

This project is for educational and personal use in paragliding flight computers.

## Contributing

Contributions welcome! Areas for improvement:
- Real sensor integration (BME280, BMP280, etc.)
- Additional atmospheric calculations
- UI/UX enhancements
- Testing and validation

## Author

Created for paragliding atmospheric data transmission to XCTrack.
