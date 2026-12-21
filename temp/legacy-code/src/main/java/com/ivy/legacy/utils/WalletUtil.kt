package com.ivy.legacy.utils

import java.math.BigDecimal

fun balancePrefix(
    income: Double,
    expenses: Double
): String? {
    val cleanIncome = income.normalizeZero(2)
    val cleanExpenses = expenses.normalizeZero(2)
    return when {
        cleanExpenses != 0.0 && cleanIncome != 0.0 -> {
            null
        }

        cleanExpenses < 0.0 && cleanIncome == 0.0 -> {
            "-"
        }

        cleanIncome > 0.0 && cleanExpenses == 0.0 -> {
            "+"
        }

        else -> null
    }
}

fun compactBalancePrefix(
    income: Double = 0.0,
    expenses: Double = 0.0
): String {
    val balance = BigDecimal.valueOf(income)
        .subtract(BigDecimal.valueOf(expenses))
        .toDouble()
        .normalizeZero(2)
    return when {
        balance > 0.0 -> "+"
        balance < 0.0 -> "-"
        else -> ""
    }
}
