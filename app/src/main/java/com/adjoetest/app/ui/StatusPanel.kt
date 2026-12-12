package com.adjoetest.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adjoetest.app.playtime.SdkCallLog
import com.adjoetest.app.playtime.SdkStatusUi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusPanelSheet(
    sdkStatus: SdkStatusUi,
    callLogs: List<SdkCallLog>,
    onDismiss: () -> Unit,
    onRefreshCampaigns: () -> Unit,
    onWithdrawConsent: () -> Unit,
    onRestartOrderSimulation: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("developer_status_sheet"),
    ) {
        StatusPanelContent(
            sdkStatus = sdkStatus,
            callLogs = callLogs,
            onRefreshCampaigns = onRefreshCampaigns,
            onWithdrawConsent = onWithdrawConsent,
            onRestartOrderSimulation = onRestartOrderSimulation,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusPanelContent(
    sdkStatus: SdkStatusUi,
    callLogs: List<SdkCallLog>,
    onRefreshCampaigns: () -> Unit,
    onWithdrawConsent: () -> Unit,
    onRestartOrderSimulation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Developer Status",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "DEBUG ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            StatusSectionCard {
                StatusLine("SDK version", sdkStatus.sdkVersion)
                StatusLine("isInitialized", sdkStatus.isInitialized.toString())
                StatusLine("userId", sdkStatus.userId ?: "null")
                StatusLine("isTosAccepted", sdkStatus.isTosAccepted.toString())
                StatusLine(
                    "isUsagePermissionAccepted",
                    sdkStatus.isUsagePermissionAccepted.toString(),
                )
                StatusLine("isFraud", sdkStatus.isFraud.toString())
                StatusLine("details.campaignsAvailable", sdkStatus.campaignsAvailable.toString())
                StatusLine(
                    "details.campaignsState",
                    sdkStatus.campaignsState.ifEmpty { listOf("none") }.joinToString(", "),
                )
                StatusLine("details.testGroup", sdkStatus.testGroup?.toString() ?: "null")
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRefreshCampaigns,
                    modifier = Modifier.testTag("status_refresh_button"),
                ) {
                    Text("Refresh campaigns")
                }
                OutlinedButton(
                    onClick = onWithdrawConsent,
                    modifier = Modifier.testTag("status_withdraw_button"),
                ) {
                    Text("Withdraw consent")
                }
                OutlinedButton(
                    onClick = onRestartOrderSimulation,
                    modifier = Modifier.testTag("status_restart_order_button"),
                ) {
                    Text("Restart order simulation")
                }
            }

            HorizontalDivider()

            Text(
                text = "Last 20 SDK calls",
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
            )

            val recentCalls = callLogs.takeLast(20).asReversed()
            if (recentCalls.isEmpty()) {
                Text(
                    text = "No SDK calls recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                StatusSectionCard {
                    recentCalls.forEachIndexed { index, log ->
                        CallLogEntry(log = log)
                        if (index < recentCalls.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

@Composable
private fun StatusSectionCard(
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun StatusLine(
    label: String,
    value: String,
) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun CallLogEntry(log: SdkCallLog) {
    val resultLabel = if (log.success) "ok" else "error"
    val timeText = formatTimestamp(log.timestampMs)
    val detailSuffix = log.detail?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "[$timeText] ${log.method}: $resultLabel$detailSuffix",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (log.success) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.error
            },
        )
        log.error?.let { err ->
            Text(
                text = "  code=${err.code}, errorType=${err.errorType}, isRetryable=${err.isRetryable}, message=${err.message ?: "null"}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private fun formatTimestamp(timestampMs: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    return formatter.format(Date(timestampMs))
}
