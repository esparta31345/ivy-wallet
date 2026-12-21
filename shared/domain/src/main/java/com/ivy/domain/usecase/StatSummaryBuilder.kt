package com.ivy.domain.usecase

import com.ivy.data.model.PositiveValue
import com.ivy.data.model.primitive.AssetCode
import com.ivy.data.model.primitive.NonNegativeInt
import com.ivy.data.model.primitive.PositiveDouble
import com.ivy.domain.model.StatSummary
import java.math.BigDecimal

class StatSummaryBuilder {
    private var count = 0
    private val values = mutableMapOf<AssetCode, PositiveDouble>()

    fun process(value: PositiveValue) {
        count++
        val asset = value.asset
        // Because it might overflow
        val exactSum = BigDecimal.valueOf(values[asset]?.value ?: 0.0)
            .add(BigDecimal.valueOf(value.amount.value))
            .toDouble()
        PositiveDouble.from(exactSum).onRight { newValue ->
            values[asset] = newValue
        }
    }

    fun build(): StatSummary = StatSummary(
        trnCount = NonNegativeInt.unsafe(count),
        values = values,
    )
}