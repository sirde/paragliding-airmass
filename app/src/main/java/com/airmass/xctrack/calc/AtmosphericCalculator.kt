package com.airmass.xctrack.calc

import kotlin.math.pow
import kotlin.math.exp

/**
 * Atmospheric calculations for paragliding meteorology
 */
object AtmosphericCalculator {

    // Constants
    private const val R_CP = 0.286  // R/cp for dry air (dimensionless)
    private const val P0 = 1000.0   // Reference pressure (hPa)

    /**
     * Calculate potential temperature (θ)
     *
     * θ = T × (P₀/P)^(R/cp)
     *
     * @param temperatureCelsius Temperature in °C
     * @param pressureHPa Static air pressure in hPa
     * @return Potential temperature in Kelvin
     */
    fun calculatePotentialTemperature(
        temperatureCelsius: Double,
        pressureHPa: Double
    ): Double {
        val temperatureKelvin = temperatureCelsius + 273.15
        return temperatureKelvin * (P0 / pressureHPa).pow(R_CP)
    }

    /**
     * Calculate saturation vapor pressure using Tetens formula
     *
     * e_s = 6.112 × exp(17.67 × T / (T + 243.5))
     *
     * @param temperatureCelsius Temperature in °C
     * @return Saturation vapor pressure in hPa
     */
    private fun calculateSaturationVaporPressure(temperatureCelsius: Double): Double {
        return 6.112 * exp(17.67 * temperatureCelsius / (temperatureCelsius + 243.5))
    }

    /**
     * Calculate actual vapor pressure from relative humidity
     *
     * e = (RH / 100) × e_s
     *
     * @param temperatureCelsius Temperature in °C
     * @param relativeHumidityPercent Relative humidity in %
     * @return Actual vapor pressure in hPa
     */
    private fun calculateActualVaporPressure(
        temperatureCelsius: Double,
        relativeHumidityPercent: Double
    ): Double {
        val es = calculateSaturationVaporPressure(temperatureCelsius)
        return (relativeHumidityPercent / 100.0) * es
    }

    /**
     * Calculate specific humidity (q)
     *
     * q = 0.622 × e / (P - 0.378 × e)
     *
     * @param temperatureCelsius Temperature in °C
     * @param relativeHumidityPercent Relative humidity in %
     * @param pressureHPa Static air pressure in hPa
     * @return Specific humidity in g/kg
     */
    fun calculateSpecificHumidity(
        temperatureCelsius: Double,
        relativeHumidityPercent: Double,
        pressureHPa: Double
    ): Double {
        val e = calculateActualVaporPressure(temperatureCelsius, relativeHumidityPercent)
        val q = 0.622 * e / (pressureHPa - 0.378 * e)
        return q * 1000.0  // Convert from kg/kg to g/kg
    }

    /**
     * Data class to hold all calculated atmospheric values
     */
    data class AtmosphericData(
        val temperatureCelsius: Double,
        val relativeHumidityPercent: Double,
        val pressureHPa: Double,
        val potentialTemperatureKelvin: Double,
        val specificHumidityGPerKg: Double
    )

    /**
     * Calculate all atmospheric values from input measurements
     */
    fun calculateAll(
        temperatureCelsius: Double,
        relativeHumidityPercent: Double,
        pressureHPa: Double
    ): AtmosphericData {
        return AtmosphericData(
            temperatureCelsius = temperatureCelsius,
            relativeHumidityPercent = relativeHumidityPercent,
            pressureHPa = pressureHPa,
            potentialTemperatureKelvin = calculatePotentialTemperature(
                temperatureCelsius,
                pressureHPa
            ),
            specificHumidityGPerKg = calculateSpecificHumidity(
                temperatureCelsius,
                relativeHumidityPercent,
                pressureHPa
            )
        )
    }
}
