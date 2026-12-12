package com.adjoetest.app.order

enum class OrderStage {
    PREPARING,
    PICKED_UP,
    ON_THE_WAY,
    DELIVERED,
}

data class OrderState(
    val restaurantName: String = "Saffron Street Kitchen",
    val itemsSummary: String = "2x Crispy Dumplings, 1x Sesame Noodles",
    val totalMinutes: Int = OrderSimulator.DEFAULT_TOTAL_MINUTES,
    val remainingMinutes: Int = OrderSimulator.DEFAULT_TOTAL_MINUTES,
    val stage: OrderStage = OrderStage.PREPARING,
) {
    val progress: Float
        get() = (1f - remainingMinutes.toFloat() / totalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
}

/**
 * Pure Kotlin state machine for the simulated food-delivery countdown.
 * Keeps order progression deterministic and unit-testable without Android dependencies.
 */
class OrderSimulator {

    fun advanceOneMinute(current: OrderState): OrderState =
        Companion.advanceOneMinute(current)

    fun stageForRemaining(
        remainingMinutes: Int,
        totalMinutes: Int = DEFAULT_TOTAL_MINUTES,
    ): OrderStage = Companion.stageForRemaining(remainingMinutes, totalMinutes)

    fun restart(): OrderState = Companion.restart()

    companion object {
        const val DEFAULT_TOTAL_MINUTES = 25

        // One simulated delivery minute elapses every 5 real seconds (~2 min full demo cycle).
        const val REAL_SECONDS_PER_SIMULATED_MINUTE = 5L

        fun advanceOneMinute(current: OrderState): OrderState {
            val nextRemaining = (current.remainingMinutes - 1).coerceAtLeast(0)
            return current.copy(
                remainingMinutes = nextRemaining,
                stage = stageForRemaining(nextRemaining, current.totalMinutes),
            )
        }

        fun stageForRemaining(
            remainingMinutes: Int,
            totalMinutes: Int = DEFAULT_TOTAL_MINUTES,
        ): OrderStage = when {
            remainingMinutes <= 0 -> OrderStage.DELIVERED
            remainingMinutes <= 10 -> OrderStage.ON_THE_WAY
            remainingMinutes <= 18 -> OrderStage.PICKED_UP
            else -> OrderStage.PREPARING
        }

        fun restart(): OrderState = OrderState(
            totalMinutes = DEFAULT_TOTAL_MINUTES,
            remainingMinutes = DEFAULT_TOTAL_MINUTES,
            stage = OrderStage.PREPARING,
        )
    }
}
