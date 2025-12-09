# AirMass UDP Setup Guide

## Overview

AirMass now sends atmospheric data via **UDP to localhost**, perfect for running both AirMass and XCTrack on the same Android device.

## How It Works

```
AirMass App → UDP Socket → localhost:port → XCTrack App
```

Both apps run on the same phone, communicating via UDP on localhost (127.0.0.1).

## Setup Steps

### 1. Configure XCTrack to Listen on UDP

**In XCTrack:**
1. Open **Menu → Settings → Sensors**
2. Look for **UDP** or **Network** sensor option
3. Select **UDP** as input source
4. Note the **port number** XCTrack listens on (e.g., 10110, 4352, etc.)
5. Enable the UDP sensor

**Common XCTrack UDP Ports:**
- 10110 (default in AirMass)
- 4352
- 10000

Check XCTrack documentation or settings for the exact port.

### 2. Configure AirMass

**In AirMass App:**
1. Open the app
2. Enter the **same port number** that XCTrack is listening on
3. Enter your atmospheric values:
   - Temperature (°C)
   - Relative Humidity (%)
   - Static Air Pressure (hPa)
4. Verify calculated values appear
5. Tap **"Start Transmission"**

### 3. Verify Data Reception

**Check XCTrack:**
- Go to sensor display/widget
- You should see:
  - Pressure readings
  - Temperature readings
  - Calculated atmospheric values (if supported)

**Check AirMass:**
- Status should show "Transmitting" in green
- NMEA Preview shows the data being sent

## Data Format

AirMass sends two NMEA sentences every second:

**LK8EX1** (Standard atmospheric data):
```
$LK8EX1,101325,99999,0,20,1100,*5A
```

**XCTOD** (Calculated values):
```
$XCTOD,Pot Temp,293.15 K,Spec Hum,8.72 g/kg,Rel Hum,60.0 %
```

## Troubleshooting

### XCTrack Not Receiving Data

**1. Check Port Numbers Match**
- AirMass port = XCTrack listening port
- Common mistake: different ports

**2. Verify Transmission Started**
- AirMass status shows "Transmitting" (green)
- No error toasts appeared

**3. Restart Both Apps**
- Stop transmission in AirMass
- Close and reopen both apps
- Reconfigure and start again

**4. Check XCTrack UDP Settings**
- Ensure UDP sensor is **enabled**
- Check it's listening on **localhost/127.0.0.1**
- Verify correct port

### Invalid Port Error

**Error**: "Invalid port number (1024-65535)"

**Solution**:
- Enter a port between 1024 and 65535
- Match XCTrack's listening port exactly

### UDP Sender Failed to Start

**Possible causes:**
- Port already in use by another app
- Try a different port number
- Restart the phone

## Testing Without XCTrack

You can verify AirMass is sending data using a UDP listener tool:

**Option 1: Android App**
- Install "UDP Receiver" from Play Store
- Set it to listen on the same port as AirMass
- Start AirMass transmission
- You should see NMEA sentences appear

**Option 2: Computer + ADB**
```bash
# Forward port from phone to computer
adb forward tcp:10110 tcp:10110

# Listen on computer
nc -ul 10110
```

You should see NMEA sentences every second.

## Advantages of UDP vs BLE

✅ **Same Device**: Both apps on one phone
✅ **Simpler**: No Bluetooth pairing complexity
✅ **Reliable**: No BLE peripheral mode issues
✅ **Fast**: Low latency localhost communication
✅ **No Permissions**: No Bluetooth/Location permissions needed

## Port Recommendations

Choose a port that:
- Matches what XCTrack expects
- Is above 1024 (not system reserved)
- Isn't used by other apps

**Common choices:**
- **10110** - Default in AirMass
- **4352** - Common for flight instruments
- **10000** - Round number, easy to remember

## Next Steps

1. **Build the Updated App:**
   ```bash
   ./gradlew clean installDebug
   ```

2. **Install on Your Phone**

3. **Configure XCTrack UDP Sensor**

4. **Match Port Numbers**

5. **Start Transmission**

6. **Verify Data Flow**

## Future Phase: Real Sensors

In Phase 2, you can:
- Connect to physical BME280/BMP280 sensors via Bluetooth
- AirMass receives sensor data → calculates values → sends to XCTrack via UDP
- Complete pipeline: Physical Sensor → AirMass → XCTrack

---

**Ready to test!** Build the app and configure XCTrack's UDP sensor. 🚀
