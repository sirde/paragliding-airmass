package com.airmass.xctrack.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.airmass.xctrack.R
import com.airmass.xctrack.calc.AtmosphericCalculator
import com.airmass.xctrack.nmea.NmeaFormatter
import com.airmass.xctrack.udp.UdpSender
import com.google.android.material.textfield.TextInputEditText
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TRANSMISSION_INTERVAL_MS = 1000L // 1 Hz
    }

    private var udpSender: UdpSender? = null
    private var isTransmitting = false

    private val handler = Handler(Looper.getMainLooper())
    private var transmissionRunnable: Runnable? = null

    // UI Components
    private lateinit var statusValue: TextView
    private lateinit var portInput: TextInputEditText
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
        updateConnectionStatus(false)
    }

    private fun initializeUI() {
        statusValue = findViewById(R.id.statusValue)
        portInput = findViewById(R.id.portInput)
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

    private fun updateCalculatedValues() {
        try {
            val temperature = temperatureInput.text.toString().toDoubleOrNull() ?: return
            val humidity = humidityInput.text.toString().toDoubleOrNull() ?: return
            val pressure = pressureInput.text.toString().toDoubleOrNull() ?: return

            val data = AtmosphericCalculator.calculateAll(temperature, humidity, pressure)

            val potTempCelsius = data.potentialTemperatureKelvin - 273.15
            potTempValue.text = String.format(Locale.US, "%.2f °C", potTempCelsius)
            specHumValue.text = String.format(Locale.US, "%.2f g/kg", data.specificHumidityGPerKg)

            // Update NMEA preview
            val nmea = NmeaFormatter.formatBoth(data)
            nmeaPreview.text = nmea

        } catch (e: Exception) {
            potTempValue.text = "Error"
            specHumValue.text = "Error"
            nmeaPreview.text = "Invalid input values"
        }
    }

    private fun updateConnectionStatus(isActive: Boolean) {
        if (isActive) {
            statusValue.text = "Transmitting"
            statusValue.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
        } else {
            statusValue.text = "Stopped"
            statusValue.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        }
    }

    private fun startTransmission() {
        val port = portInput.text.toString().toIntOrNull()
        if (port == null || port < 1024 || port > 65535) {
            Toast.makeText(this, "Invalid port number (1024-65535)", Toast.LENGTH_SHORT).show()
            return
        }

        udpSender = UdpSender(port)
        if (!udpSender!!.start()) {
            Toast.makeText(this, "Failed to start UDP sender", Toast.LENGTH_SHORT).show()
            return
        }

        isTransmitting = true
        startStopButton.text = "Stop Transmission"
        startStopButton.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        updateConnectionStatus(true)

        // Disable port editing during transmission
        portInput.isEnabled = false

        // Start periodic transmission
        transmissionRunnable = object : Runnable {
            override fun run() {
                transmitData()
                handler.postDelayed(this, TRANSMISSION_INTERVAL_MS)
            }
        }
        handler.post(transmissionRunnable!!)

        Toast.makeText(
            this,
            "Sending NMEA data to localhost:$port\nConfigure XCTrack to listen on this port",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun stopTransmission() {
        isTransmitting = false
        startStopButton.text = "Start Transmission"
        startStopButton.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_blue_dark))

        transmissionRunnable?.let { handler.removeCallbacks(it) }
        transmissionRunnable = null

        udpSender?.stop()
        udpSender = null

        // Re-enable port editing
        portInput.isEnabled = true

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

            udpSender?.sendData(nmea)

        } catch (e: Exception) {
            // Silently ignore transmission errors
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isTransmitting) {
            stopTransmission()
        }
    }
}
