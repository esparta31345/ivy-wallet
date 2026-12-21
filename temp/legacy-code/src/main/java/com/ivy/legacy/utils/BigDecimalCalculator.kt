package com.ivy.legacy.utils

import java.math.BigDecimal
import java.math.MathContext

/**
 * Evaluates arithmetic expressions (+, -, *, /, unary +/-, parentheses) using exact
 * [BigDecimal] arithmetic so decimal sums/subtractions like `0.10 + 0.20 - 0.30`
 * never accumulate IEEE-754 floating-point drift.
 */
fun evaluateBigDecimalExpression(expression: String): BigDecimal? {
    val sanitized = buildString(expression.length) {
        for (ch in expression) {
            when (ch) {
                '÷' -> append('/')
                '×' -> append('*')
                '−' -> append('-')
                ' ', '\t', '\n', '\r' -> Unit
                else -> append(ch)
            }
        }
    }
    if (sanitized.isEmpty()) return null

    return try {
        val parser = BigDecimalExpressionParser(sanitized)
        val result = parser.parse()
        if (result.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            result.stripTrailingZeros()
        }
    } catch (_: Exception) {
        null
    }
}

private class BigDecimalExpressionParser(private val input: String) {
    private var pos = 0

    fun parse(): BigDecimal {
        val value = parseAddSub()
        require(pos == input.length) { "Unexpected trailing character at $pos" }
        return value
    }

    private fun parseAddSub(): BigDecimal {
        var result = parseMulDiv()
        while (pos < input.length) {
            when (input[pos]) {
                '+' -> {
                    pos++
                    result = result.add(parseMulDiv())
                }

                '-' -> {
                    pos++
                    result = result.subtract(parseMulDiv())
                }

                else -> return result
            }
        }
        return result
    }

    private fun parseMulDiv(): BigDecimal {
        var result = parseUnary()
        while (pos < input.length) {
            when (input[pos]) {
                '*' -> {
                    pos++
                    result = result.multiply(parseUnary())
                }

                '/' -> {
                    pos++
                    val divisor = parseUnary()
                    require(divisor.compareTo(BigDecimal.ZERO) != 0) { "Division by zero" }
                    result = result.divide(divisor, MathContext.DECIMAL128)
                }

                else -> return result
            }
        }
        return result
    }

    private fun parseUnary(): BigDecimal {
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of expression")
        return when (input[pos]) {
            '+' -> {
                pos++
                parseUnary()
            }

            '-' -> {
                pos++
                parseUnary().negate()
            }

            else -> parsePrimary()
        }
    }

    private fun parsePrimary(): BigDecimal {
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of expression")
        if (input[pos] == '(') {
            pos++
            val value = parseAddSub()
            require(pos < input.length && input[pos] == ')') { "Missing closing parenthesis" }
            pos++
            return value
        }
        val start = pos
        var sawDot = false
        while (pos < input.length) {
            val c = input[pos]
            if (c.isDigit()) {
                pos++
            } else if (c == '.' && !sawDot) {
                sawDot = true
                pos++
            } else {
                break
            }
        }
        require(pos > start) { "Expected number at position $pos" }
        val token = input.substring(start, pos)
        require(token != ".") { "Standalone decimal point" }
        return BigDecimal(token)
    }
}
