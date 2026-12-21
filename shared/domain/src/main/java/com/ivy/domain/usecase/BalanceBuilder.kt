package com.ivy.domain.usecase

import com.ivy.data.model.primitive.AssetCode
import com.ivy.data.model.primitive.NonZeroDouble
import com.ivy.data.model.primitive.PositiveDouble
import java.math.BigDecimal

class BalanceBuilder {

    private val balance = mutableMapOf<AssetCode, NonZeroDouble>()

    /**
     * Updates `balance` with deposits from income and transfers in.
     *
     * @param incomes Deposit amounts from income sources.
     * @param transfersIn Deposit amounts from transfer in sources.
     */
    fun processDeposits(
        incomes: Map<AssetCode, PositiveDouble>,
        transfersIn: Map<AssetCode, PositiveDouble>,
    ) {
        combine(incomes, transfersIn).forEach { (asset, amount) ->
            val sum = BigDecimal.valueOf(balance[asset]?.value ?: 0.0)
                .add(BigDecimal.valueOf(amount.value))
                .stripTrailingZeros()
            if (sum.compareTo(BigDecimal.ZERO) == 0) {
                balance.remove(asset)
            } else {
                NonZeroDouble
                    .from(sum.toDouble())
                    .onRight { newValue ->
                        balance[asset] = newValue
                    }
            }
        }
    }

    /**
     * Updates `balance` with withdrawals from expenses and transfers out.
     *
     * @param expenses Deposit amounts from expense sources.
     * @param transfersOut Deposit amounts from transfer out sources.
     */
    fun processWithdrawals(
        expenses: Map<AssetCode, PositiveDouble>,
        transfersOut: Map<AssetCode, PositiveDouble>,
    ) {
        combine(expenses, transfersOut).forEach { (asset, amount) ->
            val sub = BigDecimal.valueOf(balance[asset]?.value ?: 0.0)
                .subtract(BigDecimal.valueOf(amount.value))
                .stripTrailingZeros()
            if (sub.compareTo(BigDecimal.ZERO) == 0) {
                balance.remove(asset)
            } else {
                NonZeroDouble
                    .from(sub.toDouble())
                    .onLeft {
                        balance.remove(asset)
                    }
                    .onRight { newValue ->
                        balance[asset] = newValue
                    }
            }
        }
    }

    /**
     * Combines two maps by summing their values. If the sum results in an error,
     * the value from the `a` map is used.
     *
     * @return A map with combined values from the two input maps.
     */
    private fun combine(
        a: Map<AssetCode, PositiveDouble>,
        b: Map<AssetCode, PositiveDouble>,
    ): Map<AssetCode, PositiveDouble> {
        val c = a.toMutableMap()
        b.forEach { (asset, amount) ->
            c.merge(asset, amount) { first, second ->
                val exactSum = BigDecimal.valueOf(first.value)
                    .add(BigDecimal.valueOf(second.value))
                    .toDouble()
                PositiveDouble
                    .from(exactSum)
                    .fold(
                        ifLeft = { second },
                        ifRight = { it }
                    )
            }
        }
        return c
    }

    fun build(): Map<AssetCode, NonZeroDouble> = balance
}