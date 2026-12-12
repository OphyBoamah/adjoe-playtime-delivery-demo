package com.adjoetest.app.playtime

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class RewardDisplay(
    val rewardLabel: String,
    val originalCoinsPossible: Int?,
    val originalRewardLabel: String?,
    val boostBadgeLabel: String?,
)

/**
 * Pure formatting helpers for Playtime campaign and installed-game presentation.
 * Kept free of SDK types so every mapping rule can be unit tested directly.
 */
object CampaignMapper {

    private val ISO_PATTERNS = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
    )

    private val FRACTIONAL_SECONDS_REGEX = Regex("""\.(\d+)""")

    /**
     * Formats reward labels directly from SDK-provided totals without recomputing
     * coin amounts from [boostFactor], because SDK totals already reflect any active boost.
     */
    fun formatReward(
        totalCoinsPossible: Int?,
        totalOriginalCoinsPossible: Int?,
        boostFactor: Float?,
    ): RewardDisplay {
        val rewardLabel = if (totalCoinsPossible != null) {
            "Up to $totalCoinsPossible credits"
        } else {
            "Earn credits"
        }

        val originalCoins = if (
            totalOriginalCoinsPossible != null &&
            totalCoinsPossible != null &&
            totalOriginalCoinsPossible < totalCoinsPossible
        ) {
            totalOriginalCoinsPossible
        } else {
            null
        }

        val originalRewardLabel = originalCoins?.let { "$it credits" }

        val boostBadgeLabel = if (boostFactor != null && boostFactor > 1f) {
            if (boostFactor % 1f == 0f) {
                "${boostFactor.toInt()}x"
            } else {
                String.format(Locale.US, "%.1fx", boostFactor)
            }
        } else {
            null
        }

        return RewardDisplay(
            rewardLabel = rewardLabel,
            originalCoinsPossible = originalCoins,
            originalRewardLabel = originalRewardLabel,
            boostBadgeLabel = boostBadgeLabel,
        )
    }

    fun formatInstalledStatus(
        status: CampaignInstallStatus,
        totalCoinsCollected: Int?,
        totalCoinsPossible: Int?,
    ): String = when (status) {
        CampaignInstallStatus.PENDING -> "Verifying install\u2026"
        CampaignInstallStatus.INSTALLED -> "${totalCoinsCollected ?: 0} / ${totalCoinsPossible ?: 0} credits"
        CampaignInstallStatus.FAILED -> "Not eligible"
        CampaignInstallStatus.AVAILABLE -> ""
    }

    /**
     * Parses an ISO-8601 UTC/offset timestamp and returns true when it is strictly in the past.
     * Uses SimpleDateFormat for minSdk 24 compatibility without core library desugaring.
     */
    fun isCampaignExpired(
        rewardingExpiresAt: String?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (rewardingExpiresAt.isNullOrBlank()) return false
        val normalized = normalizeFractionalSeconds(rewardingExpiresAt.trim())
        val utc = TimeZone.getTimeZone("UTC")
        for (pattern in ISO_PATTERNS) {
            val parser = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = utc
                isLenient = false
            }
            try {
                val parsed = parser.parse(normalized)
                if (parsed != null) {
                    return parsed.time < nowEpochMillis
                }
            } catch (_: ParseException) {
                // Try next ISO-8601 format variant.
            }
        }
        return false
    }

    /**
     * SimpleDateFormat expects exactly 3 fractional digits for `.SSS`.
     * Normalizes 1..9 digit fractional seconds (e.g. `.5` or `.123456`) to 3 digits.
     */
    private fun normalizeFractionalSeconds(timestamp: String): String {
        return FRACTIONAL_SECONDS_REGEX.replace(timestamp) { match ->
            val digits = match.groupValues[1]
            val millis = when {
                digits.length >= 3 -> digits.substring(0, 3)
                else -> digits.padEnd(3, '0')
            }
            ".$millis"
        }
    }
}
