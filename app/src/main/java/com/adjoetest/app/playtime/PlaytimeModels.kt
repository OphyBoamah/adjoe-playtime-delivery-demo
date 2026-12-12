package com.adjoetest.app.playtime

enum class CampaignInstallStatus {
    AVAILABLE,
    PENDING,
    INSTALLED,
    FAILED,
}

data class CampaignCardUi(
    val id: String,
    val appName: String,
    val iconUrl: String?,
    val totalCoinsPossible: Int?,
    val originalCoinsPossible: Int?,
    val boostFactor: Float?,
    val rewardLabel: String,
    val originalRewardLabel: String?,
    val boostBadgeLabel: String?,
)

data class InstalledGameUi(
    val id: String,
    val appName: String,
    val iconUrl: String?,
    val status: CampaignInstallStatus,
    val statusLabel: String,
    val isCompleted: Boolean,
    val isExpired: Boolean,
    val canPlayNow: Boolean,
)

enum class PlaytimeErrorKind {
    NETWORK,
    NETWORK_VPN,
    API,
    RESPONSE_FORMAT,
    SDK_CONFIG,
    UNKNOWN,
}

data class PlaytimeError(
    val code: String,
    val errorType: PlaytimeErrorKind,
    val isRetryable: Boolean,
    val message: String?,
)

data class SdkStatusUi(
    val sdkVersion: String = "unknown",
    val isInitialized: Boolean = false,
    val userId: String? = null,
    val isTosAccepted: Boolean = false,
    val isUsagePermissionAccepted: Boolean = false,
    val isFraud: Boolean = false,
    val campaignsAvailable: Boolean = false,
    val campaignsState: List<String> = emptyList(),
    val testGroup: Int? = null,
)

data class SdkCallLog(
    val timestampMs: Long,
    val method: String,
    val success: Boolean,
    val detail: String? = null,
    val error: PlaytimeError? = null,
)

sealed class GatewayResult<out T> {
    data class Success<T>(val data: T) : GatewayResult<T>()
    data class Failure(val error: PlaytimeError) : GatewayResult<Nothing>()
}
