package com.adjoetest.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.adjoetest.app.order.OrderStage
import com.adjoetest.app.order.OrderState
import com.adjoetest.app.playtime.CampaignCardUi
import com.adjoetest.app.playtime.CampaignInstallStatus
import com.adjoetest.app.playtime.InstalledGameUi
import com.adjoetest.app.ui.theme.StatusErrorContainer
import com.adjoetest.app.ui.theme.StatusErrorContent
import com.adjoetest.app.ui.theme.StatusLoadingContainer
import com.adjoetest.app.ui.theme.StatusLoadingContent
import com.adjoetest.app.ui.theme.StatusNeutralContainer
import com.adjoetest.app.ui.theme.StatusNeutralContent
import com.adjoetest.app.ui.theme.StatusReadyContainer
import com.adjoetest.app.ui.theme.StatusReadyContent

private const val ADJOE_TOS_URL = "https://adjoe.io/terms-of-service/"

@Composable
fun OrderTrackingRoute(
    viewModel: OrderTrackingViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenResumed()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.onScreenPaused()
    }

    OrderTrackingScreen(
        state = state,
        onAcceptConsent = viewModel::onAcceptConsent,
        onDismissConsent = viewModel::onDismissConsent,
        onCampaignFullyVisible = viewModel::onCampaignFullyVisible,
        onCampaignClicked = { campaignId ->
            context.findActivity()?.let { activity ->
                viewModel.onCampaignClicked(activity, campaignId)
            }
        },
        onPlayInstalledClicked = viewModel::onPlayInstalledClicked,
        onOpenWalletInfo = { viewModel.onToggleWalletInfo(true) },
        onDismissWalletInfo = { viewModel.onToggleWalletInfo(false) },
        onOpenStatusPanel = { viewModel.onToggleStatusPanel(true) },
        onDismissStatusPanel = { viewModel.onToggleStatusPanel(false) },
        onRefreshCampaigns = viewModel::onRefreshRequested,
        onWithdrawConsent = viewModel::onWithdrawConsent,
        onRestartOrderSimulation = viewModel::onRestartOrderSimulation,
        onOpenUsagePromptDialog = { viewModel.onToggleUsagePromptDialog(true) },
        onDismissUsagePromptDialog = { viewModel.onToggleUsagePromptDialog(false) },
        onConfirmUsagePermission = {
            context.findActivity()?.let { activity ->
                viewModel.onRequestUsagePermission(activity)
            }
        },
    )
}

@Composable
fun OrderTrackingScreen(
    state: OrderTrackingState,
    onAcceptConsent: () -> Unit = {},
    onDismissConsent: () -> Unit = {},
    onCampaignFullyVisible: (String) -> Unit = {},
    onCampaignClicked: (String) -> Unit = {},
    onPlayInstalledClicked: (String) -> Unit = {},
    onOpenWalletInfo: () -> Unit = {},
    onDismissWalletInfo: () -> Unit = {},
    onOpenStatusPanel: () -> Unit = {},
    onDismissStatusPanel: () -> Unit = {},
    onRefreshCampaigns: () -> Unit = {},
    onWithdrawConsent: () -> Unit = {},
    onRestartOrderSimulation: () -> Unit = {},
    onOpenUsagePromptDialog: () -> Unit = {},
    onDismissUsagePromptDialog: () -> Unit = {},
    onConfirmUsagePermission: () -> Unit = {},
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                HeaderBar(
                    credits = state.mockWalletCredits,
                    onLongPressTitle = onOpenStatusPanel,
                    onWalletInfoClick = onOpenWalletInfo,
                )
            }

            item(key = "order_card") {
                OrderStatusCard(
                    order = state.order,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (state.showConsentCard) {
                item(key = "consent_card") {
                    ConsentCard(
                        onAccept = onAcceptConsent,
                        onDismiss = onDismissConsent,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (state.showVpnBanner) {
                item(key = "vpn_banner") {
                    VpnBanner(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            if (state.showEarnCarousel) {
                item(key = "earn_carousel") {
                    EarnWhileYouWaitSection(
                        isLoading = state.isLoadingCampaigns,
                        campaigns = state.campaigns,
                        onCampaignFullyVisible = onCampaignFullyVisible,
                        onCampaignClicked = onCampaignClicked,
                    )
                }
            }

            if (state.showDeliveredBanner) {
                item(key = "delivered_banner") {
                    DeliveredBanner(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            if (state.installedGames.isNotEmpty()) {
                item(key = "your_games_header") {
                    Text(
                        text = "Your games",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .testTag("your_games_section"),
                    )
                }

                items(
                    items = state.installedGames,
                    key = { "installed_${it.id}" },
                ) { game ->
                    InstalledGameRow(
                        game = game,
                        onPlayNow = { onPlayInstalledClicked(game.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (state.showUsagePermissionButton) {
                item(key = "usage_permission_button") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TextButton(
                            onClick = onOpenUsagePromptDialog,
                            modifier = Modifier.testTag("usage_permission_button"),
                        ) {
                            Text("Unlock time-based rewards")
                        }
                    }
                }
            }
        }
    }

    if (state.isWalletInfoOpen) {
        AlertDialog(
            onDismissRequest = onDismissWalletInfo,
            title = { Text("QuickBite Credits") },
            text = {
                Text(
                    "Demo value. In production, credits are added by your backend when adjoe sends an S2S payout.",
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissWalletInfo) {
                    Text("Got it")
                }
            },
        )
    }

    if (state.isUsagePromptDialogOpen) {
        AlertDialog(
            onDismissRequest = onDismissUsagePromptDialog,
            title = { Text("Unlock time-based rewards") },
            text = {
                Text(
                    "Allow Android usage access so QuickBite can verify playtime and reward you with credits for every minute played.",
                )
            },
            confirmButton = {
                Button(onClick = onConfirmUsagePermission) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissUsagePromptDialog) {
                    Text("Not now")
                }
            },
        )
    }

    if (state.isStatusPanelOpen) {
        StatusPanelSheet(
            sdkStatus = state.sdkStatus,
            callLogs = state.callLogs,
            onDismiss = onDismissStatusPanel,
            onRefreshCampaigns = onRefreshCampaigns,
            onWithdrawConsent = onWithdrawConsent,
            onRestartOrderSimulation = onRestartOrderSimulation,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeaderBar(
    credits: Int,
    onLongPressTitle: () -> Unit,
    onWalletInfoClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "QuickBite",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .testTag("header_title")
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongPressTitle,
                ),
        )

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .testTag("wallet_chip")
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onWalletInfoClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Credits: $credits",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Wallet info",
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun OrderStatusCard(
    order: OrderState,
    modifier: Modifier = Modifier,
) {
    val stageLabel = when (order.stage) {
        OrderStage.PREPARING -> "Preparing"
        OrderStage.PICKED_UP -> "Picked up"
        OrderStage.ON_THE_WAY -> "On the way"
        OrderStage.DELIVERED -> "Delivered"
    }
    val etaLabel = if (order.remainingMinutes <= 0) {
        "Delivered"
    } else {
        "Arriving in ${order.remainingMinutes} min"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_status_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.restaurantName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = order.itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { order.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeliveryDining,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = etaLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ConsentCard(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("consent_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Earn while you wait",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Play games while you wait and earn delivery credits.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "adjoe Terms",
                style = MaterialTheme.typography.bodySmall.copy(
                    textDecoration = TextDecoration.Underline,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .testTag("consent_terms_link")
                    .clickable { uriHandler.openUri(ADJOE_TOS_URL) },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAccept,
                    modifier = Modifier.testTag("consent_accept_button"),
                ) {
                    Text("I agree")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("consent_dismiss_button"),
                ) {
                    Text("Not now")
                }
            }
        }
    }
}

@Composable
private fun VpnBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vpn_banner"),
        colors = CardDefaults.cardColors(
            containerColor = StatusLoadingContainer,
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.VpnLock,
                contentDescription = null,
                tint = StatusLoadingContent,
            )
            Text(
                text = "Turn off your VPN to see games",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusLoadingContent,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun DeliveredBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("delivered_banner"),
        colors = CardDefaults.cardColors(
            containerColor = StatusReadyContainer,
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = StatusReadyContent,
            )
            Text(
                text = "Your order arrived. Keep playing from 'Your games' to earn more credits.",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusReadyContent,
            )
        }
    }
}

@Composable
private fun EarnWhileYouWaitSection(
    isLoading: Boolean,
    campaigns: List<CampaignCardUi>,
    onCampaignFullyVisible: (String) -> Unit,
    onCampaignClicked: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("earn_carousel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Earn while you wait",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        when {
            isLoading && campaigns.isEmpty() -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(3) {
                        CampaignSkeletonCard()
                    }
                }
            }

            campaigns.isEmpty() -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = "No games available right now. Check back on your next order.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = campaigns,
                        key = { it.id },
                    ) { campaign ->
                        CampaignCard(
                            campaign = campaign,
                            onFullyVisible = { onCampaignFullyVisible(campaign.id) },
                            onClick = { onCampaignClicked(campaign.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignSkeletonCard() {
    Card(
        modifier = Modifier
            .width(164.dp)
            .height(188.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

@Composable
private fun CampaignCard(
    campaign: CampaignCardUi,
    onFullyVisible: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(164.dp)
            .onFullyVisible(key = campaign.id, onVisible = onFullyVisible)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("campaign_card_${campaign.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                AppIconBox(iconUrl = campaign.iconUrl, sizeDp = 56)

                campaign.boostBadgeLabel?.let { badge ->
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Text(
                text = campaign.appName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = campaign.rewardLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
                campaign.originalRewardLabel?.let { original ->
                    Text(
                        text = original,
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.LineThrough,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InstalledGameRow(
    game: InstalledGameUi,
    onPlayNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (chipBg, chipFg, chipText) = when (game.status) {
        CampaignInstallStatus.PENDING -> Triple(
            StatusLoadingContainer,
            StatusLoadingContent,
            "Verifying install\u2026",
        )
        CampaignInstallStatus.INSTALLED -> Triple(
            StatusReadyContainer,
            StatusReadyContent,
            game.statusLabel,
        )
        CampaignInstallStatus.FAILED -> Triple(
            StatusErrorContainer,
            StatusErrorContent,
            "Not eligible",
        )
        CampaignInstallStatus.AVAILABLE -> Triple(
            StatusNeutralContainer,
            StatusNeutralContent,
            game.statusLabel,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("installed_game_${game.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIconBox(iconUrl = game.iconUrl, sizeDp = 48)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = game.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusChip(text = chipText, containerColor = chipBg, contentColor = chipFg)
                    if (game.isCompleted) {
                        StatusChip(
                            text = "Completed",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            if (game.canPlayNow) {
                FilledTonalButton(
                    onClick = onPlayNow,
                    modifier = Modifier.testTag("play_now_${game.id}"),
                ) {
                    Text("Play now")
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun AppIconBox(
    iconUrl: String?,
    sizeDp: Int,
) {
    val shape = RoundedCornerShape(12.dp)
    if (iconUrl.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.SportsEsports,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size((sizeDp / 2).dp),
            )
        }
    } else {
        AsyncImage(
            model = iconUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
