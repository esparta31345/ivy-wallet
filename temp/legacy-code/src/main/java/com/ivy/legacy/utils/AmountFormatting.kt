package com.ivy.legacy.utils

import com.ivy.wallet.domain.data.IvyCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.truncate

const val MILLION = 1000000
const val N_100K = 100000
const val THOUSAND = 1000

fun String.amountToDoubleOrNull(): Double? {
    return this.normalizeAmount().toDoubleOrNull()
}

fun String.amountToDouble(): Double {
    return this.normalizeAmount().toDouble()
}

fun String.normalizeAmount(): String {
    return this.removeGroupingSeparator()
        .normalizeDecimalSeparator()
}

fun String.normalizeExpression(): String {
    return this.removeGroupingSeparator()
        .normalizeDecimalSeparator()
}

fun String.removeGroupingSeparator(): String {
    return replace(localGroupingSeparator(), "")
}

fun String.normalizeDecimalSeparator(): String {
    return replace(localDecimalSeparator(), ".")
}

fun localDecimalSeparator(): String {
    return DecimalFormatSymbols.getInstance().decimalSeparator.toString()
}

fun localGroupingSeparator(): String {
    return DecimalFormatSymbols.getInstance().groupingSeparator.toString()
}

/**
 * Eliminates IEEE-754 negative zero (`-0.0`) and sub-cent floating-point dust
 * (such as `-1.77e-15` or `-0.001` at 2 decimals) so balances never display `-0` or `-0.00`.
 */
fun Double.normalizeZero(digits: Int = 2): Double {
    if (!isFinite()) return this
    if (this == 0.0) return 0.0
    val rounded = BigDecimal.valueOf(this).setScale(digits, RoundingMode.HALF_UP)
    return if (rounded.compareTo(BigDecimal.ZERO) == 0) 0.0 else this
}

fun Double.normalizeZero(currency: IvyCurrency?): Double {
    val digits = if (currency?.isCrypto == true) 9 else 2
    return normalizeZero(digits)
}

// Display Formatting
fun Double.format(digits: Int) = "%.${digits}f".format(this.normalizeZero(digits))

fun Double.format(currencyCode: String): String {
    return this.format(IvyCurrency.fromCode(currencyCode))
}

fun Double.format(currency: IvyCurrency?): String {
    return if (currency?.isCrypto == true) {
        val result = this.formatCrypto()
        return when {
            result.lastOrNull() == localDecimalSeparator().firstOrNull() -> {
                val newResult = result.dropLast(1)
                if (newResult.isEmpty()) "0" else newResult
            }

            result.isEmpty() -> {
                "0"
            }

            else -> result
        }
    } else {
        formatFIAT()
    }
}

fun Double.formatCrypto(): String {
    val normalized = this.normalizeZero(9)
    val pattern = "###,###,##0.${"0".repeat(9)}"
    val format = DecimalFormat(pattern)
    val numberStringWithZeros = format.format(normalized)

    var lastTrailingZeroIndex: Int? = null
    for (i in numberStringWithZeros.lastIndex.downTo(0)) {
        if (numberStringWithZeros[i] == '0') {
            lastTrailingZeroIndex = i
        } else {
            break
        }
    }

    val trimmed = if (lastTrailingZeroIndex != null) {
        numberStringWithZeros.substring(0, lastTrailingZeroIndex)
    } else {
        numberStringWithZeros
    }
    return if (trimmed == "-0" || trimmed == "-") "0" else trimmed
}

private fun Double.formatFIAT(): String = DecimalFormat("#,##0.00").format(this.normalizeZero(2))

fun shortenAmount(amount: Double): String {
    val normalized = amount.normalizeZero(2)
    return when {
        abs(normalized) >= MILLION -> {
            formatShortenedNumber(normalized / MILLION, "m")
        }

        abs(normalized) >= THOUSAND -> {
            formatShortenedNumber(normalized / THOUSAND, "k")
        }

        else -> if (normalized == 0.0) "0" else normalized.toString()
    }
}

private fun formatShortenedNumber(
    number: Double,
    extension: String,
): String {
    return if (hasSignificantDecimalPart(number)) {
        "${number.format(2)}$extension"
    } else {
        "${number.toInt()}$extension"
    }
}

fun hasSignificantDecimalPart(number: Double): Boolean {
    // TODO: Review, might cause trouble when integrating crypto
    val intPart = number.toInt()
    return abs(number - intPart) >= 0.009
}

fun shouldShortAmount(amount: Double): Boolean {
    return abs(amount) >= N_100K
}

fun formatInt(number: Int): String {
    return DecimalFormat("#,###,###,###").format(number)
}

fun decimalPartFormatted(currency: String, value: Double): String {
    return if (IvyCurrency.fromCode(currency)?.isCrypto == true) {
        val decimalPartFormatted = value.formatCrypto()
            .split(localDecimalSeparator())
            .getOrNull(1) ?: "null"
        if (decimalPartFormatted.isNotBlank()) {
            "${localDecimalSeparator()}$decimalPartFormatted"
        } else {
            ""
        }
    } else {
        "${localDecimalSeparator()}${decimalPartFormattedFIAT(value)}"
    }
}

private fun decimalPartFormattedFIAT(value: Double): String {
    val absNormalized = abs(value.normalizeZero(2))
    return DecimalFormat(".00").format(absNormalized)
        .split(localDecimalSeparator())
        .getOrNull(1)
        ?: absNormalized.toString()
            .split(localDecimalSeparator())
            .getOrNull(1)
        ?: "null"
}

fun Long.length() = when (this) {
    0L -> 1
    else -> log10(abs(toDouble())).toInt() + 1
}

fun formatInputAmount(
    currency: String,
    amount: String,
    newSymbol: String,
    decimalCountMax: Int = 2,
): String? {
    val newlyEnteredNumberString = amount + newSymbol

    val decimalPartString = newlyEnteredNumberString
        .split(localDecimalSeparator())
        .getOrNull(1)
    val decimalCount = decimalPartString?.length ?: 0

    val amountDouble = newlyEnteredNumberString.amountToDoubleOrNull()

    val decimalCountOkay = IvyCurrency.fromCode(currency)?.isCrypto == true ||
            decimalCount <= decimalCountMax
    if (amountDouble != null && decimalCountOkay) {
        val intPart = truncate(amountDouble).toInt()
        val decimalPartFormatted = if (decimalPartString != null) {
            "${localDecimalSeparator()}$decimalPartString"
        } else {
            ""
        }

        return formatInt(intPart) + decimalPartFormatted
    }

    return null
}

/**
toInt on numbers in the range (-1.0, 0.0) (exclusive of boundaries) will produce a positive int 0
So, this function append negative sign in that case
 */
fun integerPartFormatted(value: Double): String {
    val normalized = value.normalizeZero(2)
    if (normalized == 0.0) return "0"
    val preciseValue = BigDecimal.valueOf(normalized)
    val formattedValue = DecimalFormat("###,###").format(preciseValue.toInt())
    return if (normalized > -1.0 && normalized < 0.0) {
        "-$formattedValue"
    } else {
        formattedValue
    }
}
