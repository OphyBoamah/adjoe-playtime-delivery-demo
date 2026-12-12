package com.adjoetest.app.playtime

import android.app.Activity
import android.util.Log
import io.adjoe.sdk.AppCategory
import io.adjoe.sdk.CampaignOptions
import io.adjoe.sdk.DisplayFormat
import io.adjoe.sdk.InstalledCampaignOptions
import io.adjoe.sdk.Playtime
import io.adjoe.sdk.PlaytimeErrorType
import io.adjoe.sdk.PlaytimeException
import io.adjoe.sdk.StudioPlacement
import io.adjoe.sdk.studio.PlaytimeCampaign
import io.adjoe.sdk.studio.PlaytimeCampaignStatus
import io.adjoe.sdk.studio.PlaytimeCampaignsListener
import io.adjoe.sdk.studio.PlaytimeCampaignsResponse
import io.adjoe.sdk.studio.PlaytimeDeeplinkListener
import io.adjoe.sdk.studio.PlaytimeExecuteImpressionListener
import io.adjoe.sdk.studio.PlaytimeImpressionType
import io.adjoe.sdk.studio.PlaytimeOpenInstalledCampaignListener
import io.adjoe.sdk.studio.PlaytimePermissionsListener
import io.adjoe.sdk.studio.PlaytimeStudio
import io.adjoe.sdk.studio.PlaytimeTosListener
import io.adjoe.sdk.studio.TosConsentAction
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Production [PlaytimeGateway] backed by the adjoe Playtime Studio SDK.
 *
 * SDK [PlaytimeCampaign] instances are cached verbatim by opaque ID and passed back
 * unmodified to impression, details, and launch calls as required by the SDK contract.
 * No [Activity] reference is retained across calls.
 */
class AdjoePlaytimeGateway : PlaytimeGateway {

    private val _isInitialized = MutableStateFlow(false)
    override val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _callLogs = MutableStateFlow<List<SdkCallLog>>(emptyList())
    override val callLogs: StateFlow<List<SdkCallLog>> = _callLogs.asStateFlow()

    // Stores exact SDK-returned PlaytimeCampaign objects so we never construct or mutate them.
    private val campaignCache = ConcurrentHashMap<String, PlaytimeCampaign>()

    internal fun onInitSuccess() {
        _isInitialized.value = true
        appendLog(method = "initPlaytime", success = true, detail = "SDK initialized")
    }

    internal fun onInitError(error: PlaytimeException) {
        _isInitialized.value = false
        val mapped = error.toPlaytimeError()
        logError("initPlaytime", mapped)
        appendLog(method = "initPlaytime", success = false, error = mapped)
    }

    override fun getStatus(): SdkStatusUi {
        return try {
            val status = Playtime.getStatus()
            val details = status.details
            SdkStatusUi(
                sdkVersion = status.version,
                isInitialized = status.isInitialized,
                userId = status.userId,
                isTosAccepted = status.isTosAccepted,
                isUsagePermissionAccepted = status.isUsagePermissionAccepted,
                isFraud = details.isFraud,
                campaignsAvailable = details.campaignsAvailable,
                campaignsState = details.campaignsState.map { it.name },
                testGroup = details.testGroup,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Playtime.getStatus() unavailable: ${t.message}")
            SdkStatusUi(isInitialized = _isInitialized.value)
        }
    }

    override suspend fun acceptTos(): GatewayResult<Unit> =
        updateTosConsent(TosConsentAction.ACCEPT, "updateTosConsent(ACCEPT)")

    override suspend fun withdrawTos(): GatewayResult<Unit> =
        updateTosConsent(TosConsentAction.WITHDRAW, "updateTosConsent(WITHDRAW)")

    private suspend fun updateTosConsent(
        action: TosConsentAction,
        methodName: String,
    ): GatewayResult<Unit> = suspendCancellableCoroutine { cont ->
        try {
            PlaytimeStudio.updateTosConsent(
                action,
                object : PlaytimeTosListener {
                    override fun onUpdated() {
                        appendLog(method = methodName, success = true)
                        if (cont.isActive) {
                            cont.resume(GatewayResult.Success(Unit))
                        }
                    }

                    override fun onError(error: PlaytimeException) {
                        val mapped = error.toPlaytimeError()
                        logError(methodName, mapped)
                        appendLog(method = methodName, success = false, error = mapped)
                        if (cont.isActive) {
                            cont.resume(GatewayResult.Failure(mapped))
                        }
                    }
                },
            )
        } catch (t: Throwable) {
            val mapped = t.toPlaytimeError()
            logError(methodName, mapped)
            appendLog(method = methodName, success = false, error = mapped)
            if (cont.isActive) {
                cont.resume(GatewayResult.Failure(mapped))
            }
        }
    }

    override suspend fun showPermissionsPrompt(activity: Activity): GatewayResult<Unit> =
        suspendCancellableCoroutine { cont ->
            val methodName = "showPermissionsPrompt"
            try {
                PlaytimeStudio.showPermissionsPrompt(
                    activity,
                    object : PlaytimePermissionsListener {
                        override fun onReceived() {
                            appendLog(method = methodName, success = true)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(Unit))
                            }
                        }

                        override fun onError(error: PlaytimeException) {
                            val mapped = error.toPlaytimeError()
                            logError(methodName, mapped)
                            appendLog(method = methodName, success = false, error = mapped)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Failure(mapped))
                            }
                        }
                    },
                )
            } catch (t: Throwable) {
                val mapped = t.toPlaytimeError()
                logError(methodName, mapped)
                appendLog(method = methodName, success = false, error = mapped)
                if (cont.isActive) {
                    cont.resume(GatewayResult.Failure(mapped))
                }
            }
        }

    override suspend fun getCampaigns(): GatewayResult<List<CampaignCardUi>> =
        suspendCancellableCoroutine { cont ->
            val methodName = "getCampaigns"
            val options = CampaignOptions(
                placement = StudioPlacement.OrderPage,
                category = AppCategory.GAMING,
                displayFormat = DisplayFormat.Carousel,
            )
            try {
                PlaytimeStudio.getCampaigns(
                    options,
                    object : PlaytimeCampaignsListener {
                        override fun onReceived(response: PlaytimeCampaignsResponse) {
                            // Preserve exact SDK ordering.
                            val cards = response.campaigns.map { campaign ->
                                val id = cacheCampaign(campaign)
                                campaign.toCampaignCardUi(id)
                            }
                            appendLog(
                                method = methodName,
                                success = true,
                                detail = "${cards.size} campaigns",
                            )
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(cards))
                            }
                        }

                        override fun onError(error: PlaytimeException) {
                            val mapped = error.toPlaytimeError()
                            logError(methodName, mapped)
                            appendLog(method = methodName, success = false, error = mapped)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Failure(mapped))
                            }
                        }
                    },
                )
            } catch (t: Throwable) {
                val mapped = t.toPlaytimeError()
                logError(methodName, mapped)
                appendLog(method = methodName, success = false, error = mapped)
                if (cont.isActive) {
                    cont.resume(GatewayResult.Failure(mapped))
                }
            }
        }

    override suspend fun getInstalledCampaigns(): GatewayResult<List<InstalledGameUi>> =
        suspendCancellableCoroutine { cont ->
            val methodName = "getInstalledCampaigns"
            val options = InstalledCampaignOptions(category = AppCategory.GAMING)
            try {
                PlaytimeStudio.getInstalledCampaigns(
                    options,
                    object : PlaytimeCampaignsListener {
                        override fun onReceived(response: PlaytimeCampaignsResponse) {
                            // Preserve exact SDK ordering.
                            val games = response.campaigns.map { campaign ->
                                val id = cacheCampaign(campaign)
                                campaign.toInstalledGameUi(id)
                            }
                            appendLog(
                                method = methodName,
                                success = true,
                                detail = "${games.size} installed",
                            )
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(games))
                            }
                        }

                        override fun onError(error: PlaytimeException) {
                            val mapped = error.toPlaytimeError()
                            logError(methodName, mapped)
                            appendLog(method = methodName, success = false, error = mapped)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Failure(mapped))
                            }
                        }
                    },
                )
            } catch (t: Throwable) {
                val mapped = t.toPlaytimeError()
                logError(methodName, mapped)
                appendLog(method = methodName, success = false, error = mapped)
                if (cont.isActive) {
                    cont.resume(GatewayResult.Failure(mapped))
                }
            }
        }

    override suspend fun recordImpression(campaignId: String): GatewayResult<Unit> {
        val methodName = "executeCampaignImpression"
        val campaign = campaignCache[campaignId]
            ?: return missingCampaignFailure(methodName, campaignId)

        return suspendCancellableCoroutine { cont ->
            try {
                PlaytimeStudio.executeCampaignImpression(
                    campaign,
                    PlaytimeImpressionType.DEFAULT,
                    object : PlaytimeExecuteImpressionListener {
                        override fun onFinished() {
                            appendLog(
                                method = methodName,
                                success = true,
                                detail = campaign.appName,
                            )
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(Unit))
                            }
                        }

                        override fun onAlreadyEngaging() {
                            appendLog(
                                method = methodName,
                                success = true,
                                detail = "${campaign.appName} (already engaging)",
                            )
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(Unit))
                            }
                        }

                        override fun onError(error: PlaytimeException) {
                            val mapped = error.toPlaytimeError()
                            logError(methodName, mapped)
                            appendLog(method = methodName, success = false, error = mapped)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Failure(mapped))
                            }
                        }
                    },
                )
            } catch (t: Throwable) {
                val mapped = t.toPlaytimeError()
                logError(methodName, mapped)
                appendLog(method = methodName, success = false, error = mapped)
                if (cont.isActive) {
                    cont.resume(GatewayResult.Failure(mapped))
                }
            }
        }
    }

    override suspend fun showCampaignDetails(
        activity: Activity,
        campaignId: String,
    ): GatewayResult<Unit> {
        val methodName = "showCampaignDetails"
        val campaign = campaignCache[campaignId]
            ?: return missingCampaignFailure(methodName, campaignId)

        return suspendCancellableCoroutine { cont ->
            try {
                // showCampaignDetails automatically reports an ENGAGED impression in the SDK.
                PlaytimeStudio.showCampaignDetails(
                    activity,
                    campaign,
                    object : PlaytimeDeeplinkListener {
                        override fun onOpened() {
                            appendLog(
                                method = methodName,
                                success = true,
                                detail = campaign.appName,
                            )
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(Unit))
                            }
                        }

                        override fun onError(error: PlaytimeException) {
                            val mapped = error.toPlaytimeError()
                            logError(methodName, mapped)
                            appendLog(method = methodName, success = false, error = mapped)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Failure(mapped))
                            }
                        }
                    },
                )
            } catch (t: Throwable) {
                val mapped = t.toPlaytimeError()
                logError(methodName, mapped)
                appendLog(method = methodName, success = false, error = mapped)
                if (cont.isActive) {
                    cont.resume(GatewayResult.Failure(mapped))
                }
            }
        }
    }

    override suspend fun openInstalledCampaign(campaignId: String): GatewayResult<Unit> {
        val methodName = "openInstalledCampaign"
        val campaign = campaignCache[campaignId]
            ?: return missingCampaignFailure(methodName, campaignId)

        return suspendCancellableCoroutine { cont ->
            try {
                PlaytimeStudio.openInstalledCampaign(
                    campaign,
                    object : PlaytimeOpenInstalledCampaignListener {
                        override fun onOpened() {
                            appendLog(
                                method = methodName,
                                success = true,
                                detail = campaign.appName,
                            )
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Success(Unit))
                            }
                        }

                        override fun onError(error: PlaytimeException) {
                            val mapped = error.toPlaytimeError()
                            logError(methodName, mapped)
                            appendLog(method = methodName, success = false, error = mapped)
                            if (cont.isActive) {
                                cont.resume(GatewayResult.Failure(mapped))
                            }
                        }
                    },
                )
            } catch (t: Throwable) {
                val mapped = t.toPlaytimeError()
                logError(methodName, mapped)
                appendLog(method = methodName, success = false, error = mapped)
                if (cont.isActive) {
                    cont.resume(GatewayResult.Failure(mapped))
                }
            }
        }
    }

    private fun cacheCampaign(campaign: PlaytimeCampaign): String {
        val id = campaign.token.ifBlank {
            campaign.campaignUUID?.takeIf { it.isNotBlank() } ?: campaign.appID
        }
        campaignCache[id] = campaign
        return id
    }

    private fun PlaytimeCampaign.toCampaignCardUi(id: String): CampaignCardUi {
        val totalCoins = eventConfig?.totalCoinsPossible
        val originalCoins = eventConfig?.totalOriginalCoinsPossible
        val boostFactor = promotion?.boostFactor
        val reward = CampaignMapper.formatReward(
            totalCoinsPossible = totalCoins,
            totalOriginalCoinsPossible = originalCoins,
            boostFactor = boostFactor,
        )
        return CampaignCardUi(
            id = id,
            appName = appName,
            iconUrl = resolveIconUrl(),
            totalCoinsPossible = totalCoins,
            originalCoinsPossible = reward.originalCoinsPossible,
            boostFactor = boostFactor,
            rewardLabel = reward.rewardLabel,
            originalRewardLabel = reward.originalRewardLabel,
            boostBadgeLabel = reward.boostBadgeLabel,
        )
    }

    private fun PlaytimeCampaign.toInstalledGameUi(id: String): InstalledGameUi {
        val mappedStatus = status.toCampaignInstallStatus()
        val expired = CampaignMapper.isCampaignExpired(rewardingExpiresAt)
        val statusLabel = CampaignMapper.formatInstalledStatus(
            status = mappedStatus,
            totalCoinsCollected = eventConfig?.totalCoinsCollected,
            totalCoinsPossible = eventConfig?.totalCoinsPossible,
        )
        return InstalledGameUi(
            id = id,
            appName = appName,
            iconUrl = resolveIconUrl(),
            status = mappedStatus,
            statusLabel = statusLabel,
            isCompleted = isCompleted,
            isExpired = expired,
            canPlayNow = mappedStatus == CampaignInstallStatus.INSTALLED && !isCompleted && !expired,
        )
    }

    private fun PlaytimeCampaign.resolveIconUrl(): String? =
        iconImage?.takeIf { it.isNotBlank() }
            ?: image?.portrait?.takeIf { it.isNotBlank() }
            ?: image?.landscape?.takeIf { it.isNotBlank() }

    private fun PlaytimeCampaignStatus.toCampaignInstallStatus(): CampaignInstallStatus =
        when (this) {
            PlaytimeCampaignStatus.AVAILABLE -> CampaignInstallStatus.AVAILABLE
            PlaytimeCampaignStatus.PENDING -> CampaignInstallStatus.PENDING
            PlaytimeCampaignStatus.INSTALLED -> CampaignInstallStatus.INSTALLED
            PlaytimeCampaignStatus.FAILED -> CampaignInstallStatus.FAILED
        }

    private fun PlaytimeException.toPlaytimeError(): PlaytimeError =
        PlaytimeError(
            code = code,
            errorType = errorType.toPlaytimeErrorKind(),
            isRetryable = isRetryable,
            message = message,
        )

    private fun Throwable.toPlaytimeError(): PlaytimeError =
        if (this is PlaytimeException) {
            toPlaytimeError()
        } else {
            PlaytimeError(
                code = "UNEXPECTED_ERROR",
                errorType = PlaytimeErrorKind.UNKNOWN,
                isRetryable = false,
                message = message ?: javaClass.simpleName,
            )
        }

    private fun PlaytimeErrorType.toPlaytimeErrorKind(): PlaytimeErrorKind =
        when (this) {
            PlaytimeErrorType.NETWORK -> PlaytimeErrorKind.NETWORK
            PlaytimeErrorType.NETWORK_VPN -> PlaytimeErrorKind.NETWORK_VPN
            PlaytimeErrorType.API -> PlaytimeErrorKind.API
            PlaytimeErrorType.RESPONSE_FORMAT -> PlaytimeErrorKind.RESPONSE_FORMAT
            PlaytimeErrorType.SDK_CONFIG -> PlaytimeErrorKind.SDK_CONFIG
            PlaytimeErrorType.UNKNOWN -> PlaytimeErrorKind.UNKNOWN
        }

    private fun missingCampaignFailure(
        methodName: String,
        campaignId: String,
    ): GatewayResult.Failure {
        val error = PlaytimeError(
            code = "CAMPAIGN_NOT_FOUND",
            errorType = PlaytimeErrorKind.SDK_CONFIG,
            isRetryable = true,
            message = "Campaign $campaignId is not cached; refresh campaigns first.",
        )
        logError(methodName, error)
        appendLog(method = methodName, success = false, error = error)
        return GatewayResult.Failure(error)
    }

    private fun appendLog(
        method: String,
        success: Boolean,
        detail: String? = null,
        error: PlaytimeError? = null,
    ) {
        val entry = SdkCallLog(
            timestampMs = System.currentTimeMillis(),
            method = method,
            success = success,
            detail = detail,
            error = error,
        )
        _callLogs.update { current ->
            (listOf(entry) + current).take(MAX_CALL_LOGS)
        }
    }

    private fun logError(method: String, error: PlaytimeError) {
        Log.e(
            TAG,
            "$method failed: code=${error.code}, errorType=${error.errorType}, " +
                "isRetryable=${error.isRetryable}, message=${error.message}",
        )
    }

    companion object {
        private const val TAG = "AdjoePlaytimeGateway"
        private const val MAX_CALL_LOGS = 20
    }
}
