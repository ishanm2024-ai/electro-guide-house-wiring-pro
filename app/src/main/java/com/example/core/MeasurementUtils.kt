package com.example.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

object MeasurementUtils {
    const val FEET_TO_METERS = 0.3048
    const val METERS_TO_FEET = 3.2808399

    fun feetToMeters(ft: Double): Double = ft * FEET_TO_METERS
    fun metersToFeet(m: Double): Double = m * METERS_TO_FEET

    fun feetInchesToFeet(feet: Double, inches: Double): Double = feet + (inches / 12.0)

    fun formatFeetInches(feetValue: Double): String {
        val totalInches = (feetValue * 12.0).roundToInt()
        val ft = totalInches / 12
        val inch = totalInches % 12
        return if (inch == 0) "$ft'" else "$ft' $inch\""
    }

    fun formatLength(feetValue: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> formatFeetInches(feetValue)
            UnitSystem.METRIC -> String.format(Locale.US, "%.2f m", feetToMeters(feetValue))
        }
    }

    fun formatArea(areaSqFt: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> String.format(Locale.US, "%.1f sq ft", areaSqFt)
            UnitSystem.METRIC -> String.format(Locale.US, "%.2f m²", areaSqFt * FEET_TO_METERS * FEET_TO_METERS)
        }
    }

    fun formatCurrency(amount: Double, currencyCode: String = "LKR"): String {
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "$currencyCode ${nf.format(amount)}"
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun feetToFeetAndInchesPair(feetValue: Double): Pair<Int, Int> {
        val clamped = feetValue.coerceAtLeast(0.0)
        val wholeFt = floor(clamped).toInt()
        val inch = ((clamped - wholeFt) * 12.0).roundToInt()
        return if (inch == 12) (wholeFt + 1) to 0 else wholeFt to inch
    }
}
