package com.example.domain

import java.util.Locale
import kotlin.math.roundToInt

object UnitFormatter {
    private const val KG_TO_LB = 2.20462f
    private const val CM_TO_IN = 2.54f

    private fun safeNonNegative(value: Float): Float =
        if (value.isFinite()) value.coerceAtLeast(0f) else 0f

    fun formatWeightRounded(weightKg: Float, useMetric: Boolean): String {
        val safeKg = safeNonNegative(weightKg)
        return if (useMetric) {
            "${safeKg.roundToInt()} kg"
        } else {
            "${(safeKg * KG_TO_LB).roundToInt()} lb"
        }
    }

    fun formatWeightOneDecimal(weightKg: Float, useMetric: Boolean): String {
        val safeKg = safeNonNegative(weightKg)
        return if (useMetric) {
            String.format(Locale.US, "%.1f kg", safeKg)
        } else {
            String.format(Locale.US, "%.1f lb", safeKg * KG_TO_LB)
        }
    }

    fun formatHeight(heightCm: Float, useMetric: Boolean): String {
        val safeCm = safeNonNegative(heightCm)
        return if (useMetric) {
            "${safeCm.roundToInt()} cm"
        } else {
            val totalInches = (safeCm / CM_TO_IN).roundToInt()
            val feet = totalInches / 12
            val inches = totalInches % 12
            "${feet}'${inches}\""
        }
    }

    fun formatWaist(waistCm: Float, useMetric: Boolean): String {
        val safeCm = safeNonNegative(waistCm)
        return if (useMetric) {
            String.format(Locale.US, "%.1f cm", safeCm)
        } else {
            String.format(Locale.US, "%.1f in", safeCm / CM_TO_IN)
        }
    }
}
