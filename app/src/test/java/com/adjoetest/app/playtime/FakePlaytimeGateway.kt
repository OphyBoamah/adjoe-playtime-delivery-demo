package com.adjoetest.app.playtime

import android.app.Activity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory [PlaytimeGateway] fake for deterministic unit testing.
 */
class FakePlaytimeGateway(
    initialInitialized: Boolean = false,
    initialStatus: SdkStatusUi = SdkStatusUi(
        sdkVersion = "5.1.6-test",
        isInitialized = initialInitialized,
    ),
) : PlaytimeGateway {

    private val _isInitialized = MutableStateFlow(initialInitialized)
    override val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _callLogs = MutableStateFlow<List<SdkCallLog>>(emptyList())
    override val callLogs: StateFlow<List<SdkCallLog>> = _callLogs.asStateFlow()

    var currentStatus: SdkStatusUi = initialStatus

    var campaignsResult: GatewayResult<List<CampaignCardUi>> = GatewayResult.Success(emptyList())
    val campaignsResultQueue: ArrayDeque<GatewayResult<List<CampaignCardUi>>> = ArrayDeque()

    var installedCampaignsResult: GatewayResult<List<InstalledGameUi>> =
        GatewayResult.Success(emptyList())
    val installedCampaignsResultQueue: ArrayDeque<GatewayResult<List<InstalledGameUi>>> =
        ArrayDeque()

    var acceptTosResult: GatewayResult<Unit> = GatewayResult.Success(Unit)
    var withdrawTosResult: GatewayResult<Unit> = GatewayResult.Success(Unit)
    var showPermissionsPromptResult: GatewayResult<Unit> = GatewayResult.Success(Unit)
    var recordImpressionResult: GatewayResult<Unit> = GatewayResult.Success(Unit)
    var showCampaignDetailsResult: GatewayResult<Unit> = GatewayResult.Success(Unit)
    var openInstalledCampaignResult: GatewayResult<Unit> = GatewayResult.Success(Unit)

    var fetchDelayMs: Long = 0L

    var getCampaignsCalls: Int = 0
        private set
    var getInstalledCampaignsCalls: Int = 0
        private set
    val impressedIds: MutableList<String> = mutableListOf()
    var acceptTosCalls: Int = 0
        private set
    var withdrawTosCalls: Int = 0
        private set
    var showDetailsCalls: Int = 0
        private set
    var openInstalledCalls: Int = 0
        private set
    var showPermissionsPromptCalls: Int = 0
        private set

    fun setInitialized(initialized: Boolean) {
        currentStatus = currentStatus.copy(isInitialized = initialized)
        _isInitialized.value = initialized
    }

    fun emitCallLogs(logs: List<SdkCallLog>) {
        _callLogs.value = logs
    }

    override fun getStatus(): SdkStatusUi = currentStatus

    override suspend fun acceptTos(): GatewayResult<Unit> {
        acceptTosCalls++
        if (acceptTosResult is GatewayResult.Success) {
            currentStatus = currentStatus.copy(isTosAccepted = true)
        }
        return acceptTosResult
    }

    override suspend fun withdrawTos(): GatewayResult<Unit> {
        withdrawTosCalls++
        if (withdrawTosResult is GatewayResult.Success) {
            currentStatus = currentStatus.copy(isTosAccepted = false)
        }
        return withdrawTosResult
    }

    override suspend fun showPermissionsPrompt(activity: Activity): GatewayResult<Unit> {
        showPermissionsPromptCalls++
        if (showPermissionsPromptResult is GatewayResult.Success) {
            currentStatus = currentStatus.copy(isUsagePermissionAccepted = true)
        }
        return showPermissionsPromptResult
    }

    override suspend fun getCampaigns(): GatewayResult<List<CampaignCardUi>> {
        getCampaignsCalls++
        if (fetchDelayMs > 0L) {
            delay(fetchDelayMs)
        }
        return if (campaignsResultQueue.isNotEmpty()) {
            campaignsResultQueue.removeFirst()
        } else {
            campaignsResult
        }
    }

    override suspend fun getInstalledCampaigns(): GatewayResult<List<InstalledGameUi>> {
        getInstalledCampaignsCalls++
        if (fetchDelayMs > 0L) {
            delay(fetchDelayMs)
        }
        return if (installedCampaignsResultQueue.isNotEmpty()) {
            installedCampaignsResultQueue.removeFirst()
        } else {
            installedCampaignsResult
        }
    }

    override suspend fun recordImpression(campaignId: String): GatewayResult<Unit> {
        impressedIds += campaignId
        return recordImpressionResult
    }

    override suspend fun showCampaignDetails(
        activity: Activity,
        campaignId: String,
    ): GatewayResult<Unit> {
        showDetailsCalls++
        return showCampaignDetailsResult
    }

    override suspend fun openInstalledCampaign(campaignId: String): GatewayResult<Unit> {
        openInstalledCalls++
        return openInstalledCampaignResult
    }
}
