package com.airmass.xctrack.nmea

import com.airmass.xctrack.calc.AtmosphericCalculator
import java.util.Locale

/**
 * NMEA sentence formatter for XCTrack protocols
 */
object NmeaFormatter {

    /**
     * Calculate NMEA checksum (XOR of all bytes between $ and *)
     */
    private fun calculateChecksum(sentence: String): String {
        var checksum = 0
        for (char in sentence) {
            checksum = checksum xor char.code
        }
        return checksum.toString(16).uppercase().padStart(2, '0')
    }

    /**
     * Format LK8EX1 sentence for basic atmospheric data
     *
     * Format: $LK8EX1,pressure,altitude,vario,temperature,battery,*checksum
     *
     * @param data Atmospheric data
     * @param batteryPercent Battery percentage (0-100)
     * @return Formatted LK8EX1 sentence with checksum
     */
    fun formatLK8EX1(
        data: AtmosphericCalculator.AtmosphericData,
        batteryPercent: Int = 100
    ): String {
        // Convert pressure to LK8EX1 format (hPa × 100)
        val pressure = (data.pressureHPa * 100).toInt()

        // Altitude: use 99999 (unavailable) since we're providing pressure
        val altitude = 99999

        // Vario: 0 cm/s (not measuring vertical speed)
        val vario = 0

        // Temperature: rounded to integer
        val temperature = data.temperatureCelsius.toInt()

        // Battery: percentage format (add 1000)
        val battery = 1000 + batteryPercent

        // Build sentence without $ and checksum
        val sentenceBody = "LK8EX1,$pressure,$altitude,$vario,$temperature,$battery,"

        // Calculate checksum
        val checksum = calculateChecksum(sentenceBody)

        // Return complete sentence with line ending
        return "$$sentenceBody*$checksum\n"
    }

    /**
     * Format XCTOD sentence for calculated atmospheric values
     *
     * Format: $XCTOD,label1,value1,label2,value2,...
     *
     * @param data Atmospheric data
     * @return Formatted XCTOD sentence
     */
    fun formatXCTOD(data: AtmosphericCalculator.AtmosphericData): String {
        val potTempCelsius = data.potentialTemperatureKelvin - 273.15
        val potTemp = String.format(Locale.US, "%.2f", potTempCelsius)
        val specHum = String.format(Locale.US, "%.2f", data.specificHumidityGPerKg)
        val relHum = String.format(Locale.US, "%.1f", data.relativeHumidityPercent)

        return "$" + "XCTOD," +
                "Pot Temp,$potTemp °C," +
                "Spec Hum,$specHum g/kg," +
                "Rel Hum,$relHum %\n"
    }

    /**
     * Format both LK8EX1 and XCTOD sentences
     *
     * @param data Atmospheric data
     * @param batteryPercent Battery percentage
     * @return Combined NMEA sentences
     */
    fun formatBoth(
        data: AtmosphericCalculator.AtmosphericData,
        batteryPercent: Int = 100
    ): String {
        return formatLK8EX1(data, batteryPercent) + formatXCTOD(data)
    }
}
