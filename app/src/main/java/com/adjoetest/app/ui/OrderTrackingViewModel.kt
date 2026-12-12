package com.adjoetest.app.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.adjoetest.app.order.OrderSimulator
import com.adjoetest.app.order.OrderStage
import com.adjoetest.app.order.OrderState
import com.adjoetest.app.playtime.CampaignCardUi
import com.adjoetest.app.playtime.CampaignInstallStatus
import com.adjoetest.app.playtime.GatewayResult
import com.adjoetest.app.playtime.InstalledGameUi
import com.adjoetest.app.playtime.PlaytimeError
import com.adjoetest.app.playtime.PlaytimeErrorKind
import com.adjoetest.app.playtime.PlaytimeGateway
import com.adjoetest.app.playtime.SdkCallLog
import com.adjoetest.app.playtime.SdkStatusUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderTrackingState(
    val order: OrderState = OrderSimulator.restart(),
    val mockWalletCredits: Int = 120,
    val sdkStatus: SdkStatusUi = SdkStatusUi(),
    val consentDismissedForSession: Boolean = false,
    val isLoadingCampaigns: Boolean = false,
    val campaigns: List<CampaignCardUi> = emptyList(),
    val installedGames: List<InstalledGameUi> = emptyList(),
    val errorMessage: String? = null,
    val isVpnDetected: Boolean = false,
    val isStatusPanelOpen: Boolean = false,
    val isWalletInfoOpen: Boolean = false,
    val isUsagePromptDialogOpen: Boolean = false,
    val callLogs: List<SdkCallLog> = emptyList(),
) {
    val showConsentCard: Boolean
        get() = !sdkStatus.isTosAccepted && !consentDismissedForSession

    val showEarnCarousel: Boolean
        get() = sdkStatus.isTosAccepted &&
            order.stage != OrderStage.DELIVERED &&
            sdkStatus.campaignsAvailable

    val showVpnBanner: Boolean
        get() = sdkStatus.isTosAccepted &&
            order.stage != OrderStage.DELIVERED &&
            (isVpnDetected || sdkStatus.campaignsState.contains(VPN_DETECTED_STATE))

    val showDeliveredBanner: Boolean
        get() = sdkStatus.isTosAccepted && order.stage == OrderStage.DELIVERED

    val showUsagePermissionButton: Boolean
        get() = sdkStatus.isInitialized &&
            sdkStatus.isTosAccepted &&
            !sdkStatus.isUsagePermissionAccepted

    companion object {
        const val VPN_DETECTED_STATE = "VPN_DETECTED"
    }
}

class OrderTrackingViewModel(
    private val gateway: PlaytimeGateway,
    private val autoStartOrderTimer: Boolean = true,
    private val tickDelayMs: Long = OrderSimulator.REAL_SECONDS_PER_SIMULATED_MINUTE * 1000L,
    private val pendingPollIntervalMs: Long = 5 * 60 * 1000L,
    private val pendingPollMaxDurationMs: Long = 10 * 60 * 1000L,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrderTrackingState())
    val uiState: StateFlow<OrderTrackingState> = _uiState.asStateFlow()

    private val impressedIdsThisVisit = mutableSetOf<String>()
    private var isScreenVisible = false
    private var orderTimerJob: Job? = null
    private var refreshJob: Job? = null
    private var pendingPollJob: Job? = null

    init {
        observeGateway()
        if (autoStartOrderTimer) {
            startOrderTimer()
        }
    }

    private fun observeGateway() {
        viewModelScope.launch {
            gateway.callLogs.collect { logs ->
                _uiState.update { it.copy(callLogs = logs) }
            }
        }

        viewModelScope.launch {
            gateway.isInitialized.collect { initialized ->
                if (!initialized) return@collect
                val status = gateway.getStatus()
                val vpnFromStatus = status.campaignsState.contains(OrderTrackingState.VPN_DETECTED_STATE)
                _uiState.update {
                    it.copy(
                        sdkStatus = status,
                        isVpnDetected = vpnFromStatus,
                    )
                }
                if (status.isTosAccepted) {
                    refreshContent()
                }
            }
        }
    }

    private fun startOrderTimer() {
        orderTimerJob?.cancel()
        orderTimerJob = viewModelScope.launch {
            while (_uiState.value.order.remainingMinutes > 0) {
                delay(tickDelayMs)
                _uiState.update { state ->
                    state.copy(order = OrderSimulator.advanceOneMinute(state.order))
                }
            }
        }
    }

    fun onScreenResumed() {
        isScreenVisible = true
        if (gateway.isInitialized.value) {
            refreshContent()
        }
    }

    fun onScreenPaused() {
        isScreenVisible = false
        stopPendingPolling()
    }

    fun onRefreshRequested() {
        refreshContent()
    }

    fun onAcceptConsent() {
        if (!gateway.isInitialized.value) return
        viewModelScope.launch {
            when (val result = gateway.acceptTos()) {
                is GatewayResult.Success -> {
                    val status = gateway.getStatus()
                    _uiState.update {
                        it.copy(
                            sdkStatus = status,
                            consentDismissedForSession = false,
                            errorMessage = null,
                        )
                    }
                    refreshContent()
                }
                is GatewayResult.Failure -> {
                    _uiState.update {
                        it.copy(errorMessage = result.error.message ?: "Could not accept terms.")
                    }
                }
            }
        }
    }

    fun onDismissConsent() {
        _uiState.update { it.copy(consentDismissedForSession = true) }
    }

    fun onWithdrawConsent() {
        if (!gateway.isInitialized.value) return
        viewModelScope.launch {
            gateway.withdrawTos()
            impressedIdsThisVisit.clear()
            stopPendingPolling()
            refreshJob?.cancel()
            refreshJob = null
            val status = gateway.getStatus()
            _uiState.update {
                it.copy(
                    sdkStatus = status,
                    campaigns = emptyList(),
                    installedGames = emptyList(),
                    isLoadingCampaigns = false,
                    consentDismissedForSession = false,
                    isVpnDetected = false,
                    errorMessage = null,
                )
            }
        }
    }

    fun onCampaignFullyVisible(campaignId: String) {
        if (!gateway.isInitialized.value || !_uiState.value.sdkStatus.isTosAccepted) return
        if (!impressedIdsThisVisit.add(campaignId)) return
        viewModelScope.launch {
            gateway.recordImpression(campaignId)
        }
    }

    fun onCampaignClicked(activity: Activity, campaignId: String) {
        if (!gateway.isInitialized.value) return
        viewModelScope.launch {
            val result = gateway.showCampaignDetails(activity, campaignId)
            if (result is GatewayResult.Failure) {
                handleError(result.error)
            }
            refreshContent()
        }
    }

    fun onPlayInstalledClicked(campaignId: String) {
        if (!gateway.isInitialized.value) return
        viewModelScope.launch {
            val result = gateway.openInstalledCampaign(campaignId)
            if (result is GatewayResult.Failure) {
                handleError(result.error)
            }
        }
    }

    fun onRequestUsagePermission(activity: Activity) {
        if (!gateway.isInitialized.value) return
        _uiState.update { it.copy(isUsagePromptDialogOpen = false) }
        viewModelScope.launch {
            val result = gateway.showPermissionsPrompt(activity)
            val status = gateway.getStatus()
            _uiState.update { it.copy(sdkStatus = status) }
            if (result is GatewayResult.Failure) {
                handleError(result.error)
            }
        }
    }

    fun onRestartOrderSimulation() {
        impressedIdsThisVisit.clear()
        _uiState.update { it.copy(order = OrderSimulator.restart()) }
        if (autoStartOrderTimer) {
            startOrderTimer()
        }
    }

    fun onToggleStatusPanel(open: Boolean) {
        if (open && gateway.isInitialized.value) {
            _uiState.update { it.copy(sdkStatus = gateway.getStatus(), isStatusPanelOpen = true) }
        } else {
            _uiState.update { it.copy(isStatusPanelOpen = open) }
        }
    }

    fun onToggleWalletInfo(open: Boolean) {
        _uiState.update { it.copy(isWalletInfoOpen = open) }
    }

    fun onToggleUsagePromptDialog(open: Boolean) {
        _uiState.update { it.copy(isUsagePromptDialogOpen = open) }
    }

    private fun refreshContent() {
        if (!gateway.isInitialized.value) return
        // Coalesce overlapping refresh triggers so we never issue duplicate SDK fetches.
        if (refreshJob?.isActive == true) return

        refreshJob = viewModelScope.launch {
            val status = gateway.getStatus()
            val vpnFromStatus = status.campaignsState.contains(OrderTrackingState.VPN_DETECTED_STATE)
            _uiState.update {
                it.copy(
                    sdkStatus = status,
                    isVpnDetected = vpnFromStatus,
                )
            }

            if (!status.isTosAccepted) {
                _uiState.update {
                    it.copy(
                        campaigns = emptyList(),
                        installedGames = emptyList(),
                        isLoadingCampaigns = false,
                    )
                }
                stopPendingPolling()
                return@launch
            }

            _uiState.update { it.copy(isLoadingCampaigns = true, errorMessage = null) }

            // Gate campaign fetches on campaignsAvailable; isFraud is informational only.
            if (status.campaignsAvailable) {
                when (val campaignsResult = fetchWithRetry { gateway.getCampaigns() }) {
                    is GatewayResult.Success -> {
                        _uiState.update {
                            it.copy(
                                campaigns = campaignsResult.data,
                                isVpnDetected = vpnFromStatus,
                            )
                        }
                    }
                    is GatewayResult.Failure -> {
                        handleError(campaignsResult.error)
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        campaigns = emptyList(),
                        isVpnDetected = vpnFromStatus,
                    )
                }
            }

            when (val installedResult = fetchWithRetry { gateway.getInstalledCampaigns() }) {
                is GatewayResult.Success -> {
                    _uiState.update { it.copy(installedGames = installedResult.data) }
                }
                is GatewayResult.Failure -> {
                    handleError(installedResult.error)
                }
            }

            val latestStatus = gateway.getStatus()
            _uiState.update {
                it.copy(
                    sdkStatus = latestStatus,
                    isLoadingCampaigns = false,
                )
            }

            updatePendingPolling()
        }
    }

    private fun handleError(error: PlaytimeError) {
        if (error.errorType == PlaytimeErrorKind.NETWORK_VPN) {
            _uiState.update {
                it.copy(
                    isVpnDetected = true,
                    errorMessage = VPN_ERROR_MESSAGE,
                )
            }
        } else {
            _uiState.update {
                it.copy(errorMessage = error.message ?: "Something went wrong. Please try again.")
            }
        }
    }

    private suspend fun <T> fetchWithRetry(
        maxRetries: Int = MAX_RETRIES,
        initialDelayMs: Long = INITIAL_RETRY_DELAY_MS,
        block: suspend () -> GatewayResult<T>,
    ): GatewayResult<T> {
        var attempt = 0
        var delayMs = initialDelayMs
        while (true) {
            val result = block()
            if (result is GatewayResult.Success) return result
            val error = (result as GatewayResult.Failure).error
            if (!error.isRetryable || attempt >= maxRetries) return result
            delay(delayMs)
            delayMs *= 2
            attempt++
        }
    }

    private fun updatePendingPolling() {
        val hasPending = _uiState.value.installedGames.any {
            it.status == CampaignInstallStatus.PENDING
        }
        if (!isScreenVisible || !hasPending || !_uiState.value.sdkStatus.isTosAccepted) {
            stopPendingPolling()
            return
        }
        if (pendingPollJob?.isActive == true) return

        pendingPollJob = viewModelScope.launch {
            var elapsedMs = 0L
            while (elapsedMs < pendingPollMaxDurationMs && isScreenVisible) {
                delay(pendingPollIntervalMs)
                elapsedMs += pendingPollIntervalMs
                if (!isScreenVisible) break

                refreshContent()
                refreshJob?.join()

                val stillPending = _uiState.value.installedGames.any {
                    it.status == CampaignInstallStatus.PENDING
                }
                if (!stillPending) break
            }
        }
    }

    private fun stopPendingPolling() {
        pendingPollJob?.cancel()
        pendingPollJob = null
    }

    companion object {
        private const val MAX_RETRIES = 2
        private const val INITIAL_RETRY_DELAY_MS = 1_000L
        private const val VPN_ERROR_MESSAGE = "Turn off your VPN to see games"

        fun factory(gateway: PlaytimeGateway): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(OrderTrackingViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return OrderTrackingViewModel(gateway = gateway) as T
                }
            }
    }
}
