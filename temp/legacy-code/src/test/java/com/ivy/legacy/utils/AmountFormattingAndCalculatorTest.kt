package com.ivy.legacy.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class AmountFormattingAndCalculatorTest {
    private lateinit var previousLocale: Locale

    @Before
    fun setUp() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun calculator_adds_and_subtracts_decimals_without_floating_point_drift() {
        assertEquals(0, BigDecimal("0.3").compareTo(evaluateBigDecimalExpression("0.10 + 0.20")))
        assertEquals(
            0,
            BigDecimal.ZERO.compareTo(evaluateBigDecimalExpression("10.10 + 5.20 - 15.30"))
        )
        assertEquals(
            0,
            BigDecimal.ZERO.compareTo(evaluateBigDecimalExpression("100 - 33.33 - 66.67"))
        )
        assertEquals(0, BigDecimal("20").compareTo(evaluateBigDecimalExpression("19.99 + 0.01")))
    }

    @Test
    fun calculator_supports_unicode_operators_parentheses_unary_and_division() {
        assertEquals(0, BigDecimal("15").compareTo(evaluateBigDecimalExpression("(2+3)×3")))
        assertEquals(0, BigDecimal("2.5").compareTo(evaluateBigDecimalExpression("5÷2")))
        assertEquals(0, BigDecimal("-4.2").compareTo(evaluateBigDecimalExpression("−1.2−3.0")))
        assertEquals(0, BigDecimal.ZERO.compareTo(evaluateBigDecimalExpression("−0.00")))
        assertNull(evaluateBigDecimalExpression("10÷0"))
        assertNull(evaluateBigDecimalExpression("10+"))
    }

    @Test
    fun formatting_eliminates_negative_zero_and_sub_cent_dust() {
        assertEquals("0.00", (-0.0).format("PEN"))
        assertEquals("0.00", (-1.7763568394002505E-15).format("PEN"))
        assertEquals("0.00", (-0.001).format("PEN"))
        assertEquals("0.00", (-0.001).format(2))
        assertEquals("0", integerPartFormatted(-0.0))
        assertEquals("0", integerPartFormatted(-1.7763568394002505E-15))
        assertEquals("0", integerPartFormatted(-0.001))
        assertEquals("-0", integerPartFormatted(-0.50))
        assertEquals(".00", decimalPartFormatted("PEN", -0.001))
        assertEquals("", compactBalancePrefix(income = 0.10 + 0.20, expenses = 0.30))
        assertEquals(null, balancePrefix(income = 0.0, expenses = -0.001))
    }
}
