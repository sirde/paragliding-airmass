package com.airmass.xctrack.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.airmass.xctrack.R
import com.airmass.xctrack.ble.BlePeripheralService
import com.airmass.xctrack.calc.AtmosphericCalculator
import com.airmass.xctrack.nmea.NmeaFormatter
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    companion object {
        private const val REQUEST_BLUETOOTH_PERMISSIONS = 1
        private const val REQUEST_ENABLE_BT = 2
        private const val TRANSMISSION_INTERVAL_MS = 1000L // 1 Hz
    }

    private lateinit var bleService: BlePeripheralService
    private var isTransmitting = false

    private val handler = Handler(Looper.getMainLooper())
    private var transmissionRunnable: Runnable? = null

    // UI Components
    private lateinit var statusValue: TextView
    private lateinit var temperatureInput: TextInputEditText
    private lateinit var humidityInput: TextInputEditText
    private lateinit var pressureInput: TextInputEditText
    private lateinit var potTempValue: TextView
    private lateinit var specHumValue: TextView
    private lateinit var startStopButton: Button
    private lateinit var nmeaPreview: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initializeUI()
        initializeBleService()
        checkPermissions()

        // Update calculated values when inputs change
        val inputWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateCalculatedValues()
            }
        }

        temperatureInput.addTextChangedListener(inputWatcher)
        humidityInput.addTextChangedListener(inputWatcher)
        pressureInput.addTextChangedListener(inputWatcher)

        // Initial calculation
        updateCalculatedValues()
    }

    private fun initializeUI() {
        statusValue = findViewById(R.id.statusValue)
        temperatureInput = findViewById(R.id.temperatureInput)
        humidityInput = findViewById(R.id.humidityInput)
        pressureInput = findViewById(R.id.pressureInput)
        potTempValue = findViewById(R.id.potTempValue)
        specHumValue = findViewById(R.id.specHumValue)
        startStopButton = findViewById(R.id.startStopButton)
        nmeaPreview = findViewById(R.id.nmeaPreview)

        startStopButton.setOnClickListener {
            if (isTransmitting) {
                stopTransmission()
            } else {
                startTransmission()
            }
        }
    }

    private fun initializeBleService() {
        bleService = BlePeripheralService(this)

        bleService.onConnectionStateChanged = { isConnected ->
            runOnUiThread {
                updateConnectionStatus(isConnected)
            }
        }
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissions.toTypedArray(),
                REQUEST_BLUETOOTH_PERMISSIONS
            )
        }
    }

    private fun updateCalculatedValues() {
        try {
            val temperature = temperatureInput.text.toString().toDoubleOrNull() ?: return
            val humidity = humidityInput.text.toString().toDoubleOrNull() ?: return
            val pressure = pressureInput.text.toString().toDoubleOrNull() ?: return

            val data = AtmosphericCalculator.calculateAll(temperature, humidity, pressure)

            potTempValue.text = String.format("%.2f K", data.potentialTemperatureKelvin)
            specHumValue.text = String.format("%.2f g/kg", data.specificHumidityGPerKg)

            // Update NMEA preview
            val nmea = NmeaFormatter.formatBoth(data)
            nmeaPreview.text = nmea

        } catch (e: Exception) {
            potTempValue.text = "Error"
            specHumValue.text = "Error"
            nmeaPreview.text = "Invalid input values"
        }
    }

    private fun updateConnectionStatus(isConnected: Boolean) {
        if (isConnected) {
            statusValue.text = "Connected"
            statusValue.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
        } else {
            statusValue.text = "Disconnected"
            statusValue.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        }
    }

    private fun startTransmission() {
        if (!bleService.isSupported()) {
            Toast.makeText(this, "BLE not supported on this device", Toast.LENGTH_SHORT).show()
            return
        }

        if (!bleService.isBluetoothEnabled()) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                checkPermissions()
                return
            }
            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
            return
        }

        if (!bleService.start()) {
            Toast.makeText(this, "Failed to start BLE service", Toast.LENGTH_SHORT).show()
            return
        }

        isTransmitting = true
        startStopButton.text = "Stop Transmission"
        startStopButton.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))

        // Start periodic transmission
        transmissionRunnable = object : Runnable {
            override fun run() {
                transmitData()
                handler.postDelayed(this, TRANSMISSION_INTERVAL_MS)
            }
        }
        handler.post(transmissionRunnable!!)

        Toast.makeText(this, "BLE advertising started. Connect from XCTrack.", Toast.LENGTH_LONG).show()
    }

    private fun stopTransmission() {
        isTransmitting = false
        startStopButton.text = "Start Transmission"
        startStopButton.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_blue_dark))

        transmissionRunnable?.let { handler.removeCallbacks(it) }
        transmissionRunnable = null

        bleService.stop()
        updateConnectionStatus(false)

        Toast.makeText(this, "Transmission stopped", Toast.LENGTH_SHORT).show()
    }

    private fun transmitData() {
        try {
            val temperature = temperatureInput.text.toString().toDoubleOrNull() ?: return
            val humidity = humidityInput.text.toString().toDoubleOrNull() ?: return
            val pressure = pressureInput.text.toString().toDoubleOrNull() ?: return

            val data = AtmosphericCalculator.calculateAll(temperature, humidity, pressure)
            val nmea = NmeaFormatter.formatBoth(data)

            bleService.sendData(nmea)

        } catch (e: Exception) {
            // Silently ignore transmission errors
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Toast.makeText(this, "Permissions granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    "Bluetooth permissions required for this app",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_ENABLE_BT) {
            if (resultCode == RESULT_OK) {
                startTransmission()
            } else {
                Toast.makeText(this, "Bluetooth must be enabled", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isTransmitting) {
            stopTransmission()
        }
    }
}
