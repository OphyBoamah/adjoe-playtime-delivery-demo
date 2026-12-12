package com.adjoetest.app.playtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampaignMapperTest {

    @Test
    fun formatReward_normalWithoutPromotion_omitsOriginalAndBoost() {
        val result = CampaignMapper.formatReward(
            totalCoinsPossible = 500,
            totalOriginalCoinsPossible = null,
            boostFactor = null,
        )

        assertEquals("Up to 500 credits", result.rewardLabel)
        assertNull(result.originalCoinsPossible)
        assertNull(result.originalRewardLabel)
        assertNull(result.boostBadgeLabel)
    }

    @Test
    fun formatReward_promotedWholeBoost_showsStrikethroughAndDoesNotRecomputeTotal() {
        val result = CampaignMapper.formatReward(
            totalCoinsPossible = 800,
            totalOriginalCoinsPossible = 400,
            boostFactor = 2.0f,
        )

        assertEquals("Up to 800 credits", result.rewardLabel)
        assertEquals(400, result.originalCoinsPossible)
        assertEquals("400 credits", result.originalRewardLabel)
        assertEquals("2x", result.boostBadgeLabel)
    }

    @Test
    fun formatReward_promotedFractionalBoost_formatsOneDecimalPlace() {
        val result = CampaignMapper.formatReward(
            totalCoinsPossible = 600,
            totalOriginalCoinsPossible = 400,
            boostFactor = 1.5f,
        )

        assertEquals("Up to 600 credits", result.rewardLabel)
        assertEquals("400 credits", result.originalRewardLabel)
        assertEquals("1.5x", result.boostBadgeLabel)
    }

    @Test
    fun formatReward_originalEqualOrGreaterThanTotal_hidesStrikethrough() {
        val equalResult = CampaignMapper.formatReward(
            totalCoinsPossible = 500,
            totalOriginalCoinsPossible = 500,
            boostFactor = 2.0f,
        )
        val greaterResult = CampaignMapper.formatReward(
            totalCoinsPossible = 500,
            totalOriginalCoinsPossible = 650,
            boostFactor = 2.0f,
        )

        assertNull(equalResult.originalCoinsPossible)
        assertNull(equalResult.originalRewardLabel)
        assertNull(greaterResult.originalCoinsPossible)
        assertNull(greaterResult.originalRewardLabel)
    }

    @Test
    fun formatReward_boostFactorOneOrLessOrNull_hidesBoostBadge() {
        assertNull(CampaignMapper.formatReward(500, 250, 1.0f).boostBadgeLabel)
        assertNull(CampaignMapper.formatReward(500, 250, 0.5f).boostBadgeLabel)
        assertNull(CampaignMapper.formatReward(500, 250, 0f).boostBadgeLabel)
        assertNull(CampaignMapper.formatReward(500, 250, null).boostBadgeLabel)
    }

    @Test
    fun formatReward_nullTotal_fallsBackToEarnCreditsWithoutOriginal() {
        val result = CampaignMapper.formatReward(
            totalCoinsPossible = null,
            totalOriginalCoinsPossible = 200,
            boostFactor = 2.0f,
        )

        assertEquals("Earn credits", result.rewardLabel)
        assertNull(result.originalCoinsPossible)
        assertNull(result.originalRewardLabel)
    }

    @Test
    fun formatInstalledStatus_formatsAllStatusesCorrectly() {
        assertEquals(
            "Verifying install\u2026",
            CampaignMapper.formatInstalledStatus(CampaignInstallStatus.PENDING, 0, 500),
        )
        assertEquals(
            "120 / 500 credits",
            CampaignMapper.formatInstalledStatus(CampaignInstallStatus.INSTALLED, 120, 500),
        )
        assertEquals(
            "0 / 0 credits",
            CampaignMapper.formatInstalledStatus(CampaignInstallStatus.INSTALLED, null, null),
        )
        assertEquals(
            "Not eligible",
            CampaignMapper.formatInstalledStatus(CampaignInstallStatus.FAILED, null, 500),
        )
        assertEquals(
            "",
            CampaignMapper.formatInstalledStatus(CampaignInstallStatus.AVAILABLE, 0, 500),
        )
    }

    @Test
    fun isCampaignExpired_evaluatesPastFutureAndInvalidTimestamps() {
        val fixedNow = 1_750_000_000_000L // 2025-06-15T14:13:20Z

        assertTrue(
            CampaignMapper.isCampaignExpired(
                rewardingExpiresAt = "2024-01-01T00:00:00Z",
                nowEpochMillis = fixedNow,
            ),
        )
        assertTrue(
            CampaignMapper.isCampaignExpired(
                rewardingExpiresAt = "2024-06-01T12:30:00.5Z",
                nowEpochMillis = fixedNow,
            ),
        )
        assertFalse(
            CampaignMapper.isCampaignExpired(
                rewardingExpiresAt = "2027-01-01T00:00:00.000Z",
                nowEpochMillis = fixedNow,
            ),
        )
        assertFalse(CampaignMapper.isCampaignExpired(null, nowEpochMillis = fixedNow))
        assertFalse(CampaignMapper.isCampaignExpired("", nowEpochMillis = fixedNow))
        assertFalse(CampaignMapper.isCampaignExpired("   ", nowEpochMillis = fixedNow))
        assertFalse(CampaignMapper.isCampaignExpired("not-a-timestamp", nowEpochMillis = fixedNow))
    }
}
