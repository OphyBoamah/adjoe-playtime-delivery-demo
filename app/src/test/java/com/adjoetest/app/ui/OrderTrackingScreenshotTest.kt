package com.adjoetest.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.adjoetest.app.order.OrderStage
import com.adjoetest.app.order.OrderState
import com.adjoetest.app.playtime.CampaignCardUi
import com.adjoetest.app.playtime.CampaignInstallStatus
import com.adjoetest.app.playtime.InstalledGameUi
import com.adjoetest.app.playtime.PlaytimeError
import com.adjoetest.app.playtime.PlaytimeErrorKind
import com.adjoetest.app.playtime.SdkCallLog
import com.adjoetest.app.playtime.SdkStatusUi
import com.adjoetest.app.ui.theme.QuickBiteTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class OrderTrackingScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun capture01_firstLaunchConsent() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 25,
                stage = OrderStage.PREPARING,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = false,
                campaignsAvailable = true,
            ),
        )

        renderAndCapture(state, "01_first_launch_consent.png")
    }

    @Test
    fun capture02_loadingSkeletons() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 21,
                stage = OrderStage.PREPARING,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = true,
                isUsagePermissionAccepted = true,
                campaignsAvailable = true,
            ),
            isLoadingCampaigns = true,
            campaigns = emptyList(),
        )

        renderAndCapture(state, "02_loading_skeletons.png")
    }

    @Test
    fun capture03_carouselPromoted() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 16,
                stage = OrderStage.PICKED_UP,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = true,
                isUsagePermissionAccepted = false,
                campaignsAvailable = true,
            ),
            campaigns = listOf(
                CampaignCardUi(
                    id = "promo-1",
                    appName = "Royal Tile Match",
                    iconUrl = null,
                    totalCoinsPossible = 800,
                    originalCoinsPossible = 400,
                    boostFactor = 2.0f,
                    rewardLabel = "Up to 800 credits",
                    originalRewardLabel = "400 credits",
                    boostBadgeLabel = "2x",
                ),
                CampaignCardUi(
                    id = "regular-1",
                    appName = "Harbor Solitaire",
                    iconUrl = null,
                    totalCoinsPossible = 350,
                    originalCoinsPossible = null,
                    boostFactor = null,
                    rewardLabel = "Up to 350 credits",
                    originalRewardLabel = null,
                    boostBadgeLabel = null,
                ),
            ),
        )

        renderAndCapture(state, "03_carousel_promoted.png")
    }

    @Test
    fun capture04_yourGamesStates() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 9,
                stage = OrderStage.ON_THE_WAY,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = true,
                isUsagePermissionAccepted = false,
                campaignsAvailable = false,
            ),
            installedGames = listOf(
                InstalledGameUi(
                    id = "pending-1",
                    appName = "Merge Meadow",
                    iconUrl = null,
                    status = CampaignInstallStatus.PENDING,
                    statusLabel = "Verifying install\u2026",
                    isCompleted = false,
                    isExpired = false,
                    canPlayNow = false,
                ),
                InstalledGameUi(
                    id = "installed-1",
                    appName = "Royal Tile Match",
                    iconUrl = null,
                    status = CampaignInstallStatus.INSTALLED,
                    statusLabel = "180 / 800 credits",
                    isCompleted = false,
                    isExpired = false,
                    canPlayNow = true,
                ),
                InstalledGameUi(
                    id = "completed-1",
                    appName = "Word Bakery",
                    iconUrl = null,
                    status = CampaignInstallStatus.INSTALLED,
                    statusLabel = "500 / 500 credits",
                    isCompleted = true,
                    isExpired = false,
                    canPlayNow = true,
                ),
                InstalledGameUi(
                    id = "failed-1",
                    appName = "Drift Legends",
                    iconUrl = null,
                    status = CampaignInstallStatus.FAILED,
                    statusLabel = "Not eligible",
                    isCompleted = false,
                    isExpired = false,
                    canPlayNow = false,
                ),
            ),
        )

        renderAndCapture(state, "04_your_games_states.png")
    }

    @Test
    fun capture05_deliveredState() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 0,
                stage = OrderStage.DELIVERED,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = true,
                isUsagePermissionAccepted = true,
                campaignsAvailable = true,
            ),
            installedGames = listOf(
                InstalledGameUi(
                    id = "installed-1",
                    appName = "Royal Tile Match",
                    iconUrl = null,
                    status = CampaignInstallStatus.INSTALLED,
                    statusLabel = "240 / 800 credits",
                    isCompleted = false,
                    isExpired = false,
                    canPlayNow = true,
                ),
                InstalledGameUi(
                    id = "pending-1",
                    appName = "Merge Meadow",
                    iconUrl = null,
                    status = CampaignInstallStatus.PENDING,
                    statusLabel = "Verifying install\u2026",
                    isCompleted = false,
                    isExpired = false,
                    canPlayNow = false,
                ),
            ),
        )

        renderAndCapture(state, "05_delivered_state.png")
    }

    @Test
    fun capture06_emptyState() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 14,
                stage = OrderStage.PICKED_UP,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = true,
                isUsagePermissionAccepted = true,
                campaignsAvailable = true,
            ),
            isLoadingCampaigns = false,
            campaigns = emptyList(),
        )

        renderAndCapture(state, "06_empty_state.png")
    }

    @Test
    fun capture07_vpnState() {
        val state = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 12,
                stage = OrderStage.PICKED_UP,
            ),
            sdkStatus = SdkStatusUi(
                sdkVersion = "5.1.6",
                isInitialized = true,
                isTosAccepted = true,
                isUsagePermissionAccepted = true,
                campaignsAvailable = false,
                campaignsState = listOf(OrderTrackingState.VPN_DETECTED_STATE),
            ),
            isVpnDetected = true,
            errorMessage = "Turn off your VPN to see games",
        )

        renderAndCapture(state, "07_vpn_state.png")
    }

    @Test
    fun capture08_statusPanel() {
        val sdkStatus = SdkStatusUi(
            sdkVersion = "5.1.6",
            isInitialized = true,
            userId = "demo_user_4821",
            isTosAccepted = true,
            isUsagePermissionAccepted = true,
            isFraud = false,
            campaignsAvailable = true,
            campaignsState = listOf("READY"),
            testGroup = 2,
        )
        val baseTimeMs = 1_750_000_000_000L
        val callLogs = listOf(
            SdkCallLog(
                timestampMs = baseTimeMs + 8_000L,
                method = "PlaytimeStudio.getInstalledCampaigns",
                success = false,
                error = PlaytimeError(
                    code = "NET_TIMEOUT",
                    errorType = PlaytimeErrorKind.NETWORK,
                    isRetryable = true,
                    message = "Request timed out",
                ),
            ),
            SdkCallLog(
                timestampMs = baseTimeMs + 3_000L,
                method = "PlaytimeStudio.getCampaigns",
                success = true,
                detail = "2 campaigns",
            ),
            SdkCallLog(
                timestampMs = baseTimeMs,
                method = "Playtime.initPlaytime",
                success = true,
                detail = "userId=demo_user_4821",
            ),
        )
        val backgroundState = OrderTrackingState(
            order = OrderState(
                remainingMinutes = 16,
                stage = OrderStage.PICKED_UP,
            ),
            sdkStatus = sdkStatus,
            callLogs = callLogs,
        )

        composeTestRule.setContent {
            QuickBiteTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    OrderTrackingScreen(state = backgroundState)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(top = 72.dp),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                    ) {
                        StatusPanelContent(
                            sdkStatus = sdkStatus,
                            callLogs = callLogs,
                            onRefreshCampaigns = {},
                            onWithdrawConsent = {},
                            onRestartOrderSimulation = {},
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(
            filePath = screenshotPath("08_status_panel.png"),
            roborazziOptions = roborazziOptions,
        )
    }

    private fun renderAndCapture(state: OrderTrackingState, fileName: String) {
        composeTestRule.setContent {
            QuickBiteTheme(darkTheme = false) {
                OrderTrackingScreen(state = state)
            }
        }
        composeTestRule.onRoot().captureRoboImage(
            filePath = screenshotPath(fileName),
            roborazziOptions = roborazziOptions,
        )
    }

    private fun screenshotPath(fileName: String): String =
        File("../docs/screenshots", fileName).path

    private companion object {
        // Small threshold absorbs minor cross-OS font anti-aliasing differences between macOS and Linux CI.
        @OptIn(ExperimentalRoborazziApi::class)
        val roborazziOptions = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f),
        )
    }
}
