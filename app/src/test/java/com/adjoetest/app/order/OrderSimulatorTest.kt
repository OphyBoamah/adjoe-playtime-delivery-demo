package com.adjoetest.app.order

import org.junit.Assert.assertEquals
import org.junit.Test

class OrderSimulatorTest {

    private val simulator = OrderSimulator()

    @Test
    fun initialState_startsAt25MinutesPreparingWithZeroProgress() {
        val initial = OrderState()

        assertEquals(25, initial.totalMinutes)
        assertEquals(25, initial.remainingMinutes)
        assertEquals(OrderStage.PREPARING, initial.stage)
        assertEquals(0f, initial.progress, 0.0001f)
    }

    @Test
    fun advanceOneMinute_transitionsThroughAllStagesInOrder() {
        var state = simulator.restart()
        assertEquals(OrderStage.PREPARING, state.stage)

        // Advance from 25 -> 19 (still PREPARING)
        repeat(6) { state = simulator.advanceOneMinute(state) }
        assertEquals(19, state.remainingMinutes)
        assertEquals(OrderStage.PREPARING, state.stage)

        // Advance to 18 -> PICKED_UP
        state = simulator.advanceOneMinute(state)
        assertEquals(18, state.remainingMinutes)
        assertEquals(OrderStage.PICKED_UP, state.stage)

        // Advance from 18 -> 11 (still PICKED_UP)
        repeat(7) { state = simulator.advanceOneMinute(state) }
        assertEquals(11, state.remainingMinutes)
        assertEquals(OrderStage.PICKED_UP, state.stage)

        // Advance to 10 -> ON_THE_WAY
        state = simulator.advanceOneMinute(state)
        assertEquals(10, state.remainingMinutes)
        assertEquals(OrderStage.ON_THE_WAY, state.stage)

        // Advance from 10 -> 1 (still ON_THE_WAY)
        repeat(9) { state = simulator.advanceOneMinute(state) }
        assertEquals(1, state.remainingMinutes)
        assertEquals(OrderStage.ON_THE_WAY, state.stage)

        // Advance to 0 -> DELIVERED
        state = simulator.advanceOneMinute(state)
        assertEquals(0, state.remainingMinutes)
        assertEquals(OrderStage.DELIVERED, state.stage)
        assertEquals(1f, state.progress, 0.0001f)
    }

    @Test
    fun advanceOneMinute_pastZero_staysClampedAtDelivered() {
        var state = OrderState(
            totalMinutes = 25,
            remainingMinutes = 0,
            stage = OrderStage.DELIVERED,
        )

        repeat(5) { state = simulator.advanceOneMinute(state) }

        assertEquals(0, state.remainingMinutes)
        assertEquals(OrderStage.DELIVERED, state.stage)
        assertEquals(1f, state.progress, 0.0001f)
    }

    @Test
    fun restart_resetsTo25MinutesPreparing() {
        val reset = simulator.restart()

        assertEquals(25, reset.totalMinutes)
        assertEquals(25, reset.remainingMinutes)
        assertEquals(OrderStage.PREPARING, reset.stage)
        assertEquals(0f, reset.progress, 0.0001f)
    }
}
