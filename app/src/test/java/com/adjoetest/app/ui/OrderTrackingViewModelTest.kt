package com.adjoetest.app.ui

import com.adjoetest.app.order.OrderStage
import com.adjoetest.app.playtime.CampaignCardUi
import com.adjoetest.app.playtime.CampaignInstallStatus
import com.adjoetest.app.playtime.FakePlaytimeGateway
import com.adjoetest.app.playtime.GatewayResult
import com.adjoetest.app.playtime.InstalledGameUi
import com.adjoetest.app.playtime.PlaytimeError
import com.adjoetest.app.playtime.PlaytimeErrorKind
import com.adjoetest.app.playtime.SdkStatusUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderTrackingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun consentGating_doesNotFetchBeforeAcceptConsentEvenAfterInitAndResume() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = false,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = false,
                campaignsAvailable = true,
            ),
        )
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )

        gateway.setInitialized(true)
        viewModel.onScreenResumed()
        advanceUntilIdle()

        assertEquals(0, gateway.getCampaignsCalls)
        assertEquals(0, gateway.getInstalledCampaignsCalls)
        assertTrue(viewModel.uiState.value.showConsentCard)
        assertFalse(viewModel.uiState.value.showEarnCarousel)
    }

    @Test
    fun acceptConsent_callsAcceptTosAndFetchesCampaignsAndInstalledGames() = runTest {
        val sampleCampaign = sampleCampaign("c-1", "Tile Quest")
        val sampleInstalled = sampleInstalledGame("g-1", "Puzzle Drift")
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = false,
                campaignsAvailable = true,
            ),
        ).apply {
            campaignsResult = GatewayResult.Success(listOf(sampleCampaign))
            installedCampaignsResult = GatewayResult.Success(listOf(sampleInstalled))
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        viewModel.onAcceptConsent()
        advanceUntilIdle()

        assertEquals(1, gateway.acceptTosCalls)
        assertEquals(1, gateway.getCampaignsCalls)
        assertEquals(1, gateway.getInstalledCampaignsCalls)
        assertEquals(listOf(sampleCampaign), viewModel.uiState.value.campaigns)
        assertEquals(listOf(sampleInstalled), viewModel.uiState.value.installedGames)
        assertTrue(viewModel.uiState.value.showEarnCarousel)
    }

    @Test
    fun campaignsUnavailable_doesNotCallGetCampaignsAndHidesCarousel() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = false,
            ),
        )
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        assertEquals(0, gateway.getCampaignsCalls)
        assertEquals(1, gateway.getInstalledCampaignsCalls)
        assertFalse(viewModel.uiState.value.showEarnCarousel)
    }

    @Test
    fun fraudFlagTrueWithCampaignsAvailable_stillFetchesAndShowsCampaigns() = runTest {
        val sampleCampaign = sampleCampaign("c-1", "Word Harbor")
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                isFraud = true,
                campaignsAvailable = true,
            ),
        ).apply {
            campaignsResult = GatewayResult.Success(listOf(sampleCampaign))
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        assertEquals(1, gateway.getCampaignsCalls)
        assertEquals(listOf(sampleCampaign), viewModel.uiState.value.campaigns)
        assertTrue(viewModel.uiState.value.sdkStatus.isFraud)
        assertTrue(viewModel.uiState.value.showEarnCarousel)
    }

    @Test
    fun refreshCoalescing_concurrentTriggersOnlyExecuteOneGetCampaignsCall() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = false,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = true,
            ),
        ).apply {
            fetchDelayMs = 500L
            campaignsResult = GatewayResult.Success(listOf(sampleCampaign("c-1", "Merge Cove")))
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )

        gateway.setInitialized(true)
        runCurrent()

        // First refresh is now suspended in getCampaigns(); additional refreshes must coalesce.
        viewModel.onRefreshRequested()
        viewModel.onRefreshRequested()
        viewModel.onScreenResumed()
        advanceUntilIdle()

        assertEquals(1, gateway.getCampaignsCalls)
    }

    @Test
    fun retryPolicy_retriesWhenRetryableAndSucceeds() = runTest {
        val expected = listOf(sampleCampaign("c-1", "Sky Builders"))
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = true,
            ),
        ).apply {
            campaignsResultQueue.addLast(
                GatewayResult.Failure(
                    PlaytimeError(
                        code = "NET_TIMEOUT",
                        errorType = PlaytimeErrorKind.NETWORK,
                        isRetryable = true,
                        message = "Temporary network error",
                    ),
                ),
            )
            campaignsResultQueue.addLast(GatewayResult.Success(expected))
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        assertEquals(2, gateway.getCampaignsCalls)
        assertEquals(expected, viewModel.uiState.value.campaigns)
    }

    @Test
    fun retryPolicy_doesNotRetryWhenNonRetryable() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = true,
            ),
        ).apply {
            campaignsResultQueue.addLast(
                GatewayResult.Failure(
                    PlaytimeError(
                        code = "SDK_BAD_CONFIG",
                        errorType = PlaytimeErrorKind.SDK_CONFIG,
                        isRetryable = false,
                        message = "Invalid configuration",
                    ),
                ),
            )
            campaignsResultQueue.addLast(
                GatewayResult.Success(listOf(sampleCampaign("c-1", "Unused"))),
            )
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        assertEquals(1, gateway.getCampaignsCalls)
        assertTrue(viewModel.uiState.value.campaigns.isEmpty())
        assertEquals("Invalid configuration", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun vpnError_setsVpnDetectedAndFriendlyMessage() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = true,
            ),
        ).apply {
            campaignsResult = GatewayResult.Failure(
                PlaytimeError(
                    code = "VPN_ACTIVE",
                    errorType = PlaytimeErrorKind.NETWORK_VPN,
                    isRetryable = false,
                    message = "VPN connection detected",
                ),
            )
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isVpnDetected)
        assertTrue(viewModel.uiState.value.showVpnBanner)
        assertEquals("Turn off your VPN to see games", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun impressions_duplicateVisibilityOnlyRecordsOncePerVisit() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = true,
            ),
        )
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = false,
        )
        advanceUntilIdle()

        viewModel.onCampaignFullyVisible("id-1")
        viewModel.onCampaignFullyVisible("id-1")
        advanceUntilIdle()

        assertEquals(listOf("id-1"), gateway.impressedIds)
    }

    @Test
    fun deliveredState_hidesEarnCarouselAndShowsDeliveredBanner() = runTest {
        val gateway = FakePlaytimeGateway(
            initialInitialized = true,
            initialStatus = SdkStatusUi(
                isInitialized = true,
                isTosAccepted = true,
                campaignsAvailable = true,
            ),
        ).apply {
            campaignsResult = GatewayResult.Success(listOf(sampleCampaign("c-1", "Tile Quest")))
        }
        val viewModel = OrderTrackingViewModel(
            gateway = gateway,
            autoStartOrderTimer = true,
            tickDelayMs = 1_000L,
        )

        runCurrent()
        assertTrue(viewModel.uiState.value.showEarnCarousel)
        assertFalse(viewModel.uiState.value.showDeliveredBanner)

        advanceUntilIdle()

        assertEquals(OrderStage.DELIVERED, viewModel.uiState.value.order.stage)
        assertEquals(0, viewModel.uiState.value.order.remainingMinutes)
        assertFalse(viewModel.uiState.value.showEarnCarousel)
        assertTrue(viewModel.uiState.value.showDeliveredBanner)
    }

    private fun sampleCampaign(id: String, name: String) = CampaignCardUi(
        id = id,
        appName = name,
        iconUrl = null,
        totalCoinsPossible = 500,
        originalCoinsPossible = null,
        boostFactor = null,
        rewardLabel = "Up to 500 credits",
        originalRewardLabel = null,
        boostBadgeLabel = null,
    )

    private fun sampleInstalledGame(id: String, name: String) = InstalledGameUi(
        id = id,
        appName = name,
        iconUrl = null,
        status = CampaignInstallStatus.INSTALLED,
        statusLabel = "120 / 500 credits",
        isCompleted = false,
        isExpired = false,
        canPlayNow = true,
    )
}
