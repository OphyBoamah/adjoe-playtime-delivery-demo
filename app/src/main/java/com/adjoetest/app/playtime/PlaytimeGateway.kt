package com.adjoetest.app.playtime

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

interface PlaytimeGateway {
    val isInitialized: StateFlow<Boolean>
    val callLogs: StateFlow<List<SdkCallLog>>

    fun getStatus(): SdkStatusUi

    suspend fun acceptTos(): GatewayResult<Unit>
    suspend fun withdrawTos(): GatewayResult<Unit>
    suspend fun showPermissionsPrompt(activity: Activity): GatewayResult<Unit>

    suspend fun getCampaigns(): GatewayResult<List<CampaignCardUi>>
    suspend fun getInstalledCampaigns(): GatewayResult<List<InstalledGameUi>>

    suspend fun recordImpression(campaignId: String): GatewayResult<Unit>
    suspend fun showCampaignDetails(activity: Activity, campaignId: String): GatewayResult<Unit>
    suspend fun openInstalledCampaign(campaignId: String): GatewayResult<Unit>
}
