package com.ivy.ui

import android.content.Context
import com.ivy.domain.features.Features
import com.ivy.ui.time.DevicePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import javax.inject.Inject
import kotlin.math.abs

const val THOUSAND = 1_000
const val MILLION = 1_000_000
const val BILLION = 1_000_000_000

class FormatMoneyUseCase @Inject constructor(
    private val features: Features,
    private val devicePreferences: DevicePreferences,
    @ApplicationContext private val context: Context
) {

    private val locale = devicePreferences.locale()
    private val withoutDecimalFormatter = DecimalFormat("###,##0", DecimalFormatSymbols(locale))
    private val withDecimalFormatter = DecimalFormat("###,##0.00", DecimalFormatSymbols(locale))
    private val shortenAmountFormatter = DecimalFormat("###,##0.##", DecimalFormatSymbols(locale))

    suspend fun format(value: Double, shortenAmount: Boolean): String {
        val cleanValue = if (value == 0.0) 0.0 else value
        if (abs(cleanValue) >= THOUSAND && shortenAmount) {
            val result = if (abs(cleanValue) >= BILLION) {
                "${shortenAmountFormatter.format(normalizeZero(cleanValue / BILLION, 2))}b"
            } else if (abs(cleanValue) >= MILLION) {
                "${shortenAmountFormatter.format(normalizeZero(cleanValue / MILLION, 2))}m"
            } else {
                "${shortenAmountFormatter.format(normalizeZero(cleanValue / THOUSAND, 2))}k"
            }
            return result
        } else {
            val showDecimalPoint = features.showDecimalNumber.isEnabled(context)

            val (formatter, digits) = when (showDecimalPoint) {
                true -> withDecimalFormatter to 2
                false -> withoutDecimalFormatter to 0
            }
            return formatter.format(normalizeZero(cleanValue, digits))
        }
    }

    private fun normalizeZero(value: Double, digits: Int): Double {
        if (!value.isFinite() || value == 0.0) return if (value == 0.0) 0.0 else value
        val rounded = BigDecimal.valueOf(value).setScale(digits, RoundingMode.HALF_UP)
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) 0.0 else value
    }
}