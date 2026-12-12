package com.adjoetest.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Fires [onVisible] once per [key] while attached, only after the composable is laid out
 * and its clipped window bounds match its full measured size (preventing premature
 * impressions for off-screen or partially clipped items inside a LazyRow).
 */
fun Modifier.onFullyVisible(
    key: Any,
    onVisible: () -> Unit,
): Modifier = composed {
    val currentOnVisible by rememberUpdatedState(onVisible)
    var hasReported by remember(key) { mutableStateOf(false) }

    onGloballyPositioned { coordinates ->
        if (hasReported || !coordinates.isAttached) return@onGloballyPositioned

        val size = coordinates.size
        if (size.width <= 0 || size.height <= 0) return@onGloballyPositioned

        val bounds = coordinates.boundsInWindow()
        val rootBounds = coordinates.findRootCoordinates().boundsInWindow()
        val tolerancePx = 1f

        val isUnclippedByAncestors =
            bounds.width >= size.width - tolerancePx &&
                bounds.height >= size.height - tolerancePx

        val isWithinWindow =
            bounds.left >= rootBounds.left - tolerancePx &&
                bounds.top >= rootBounds.top - tolerancePx &&
                bounds.right <= rootBounds.right + tolerancePx &&
                bounds.bottom <= rootBounds.bottom + tolerancePx

        if (isUnclippedByAncestors && isWithinWindow) {
            hasReported = true
            currentOnVisible()
        }
    }
}
