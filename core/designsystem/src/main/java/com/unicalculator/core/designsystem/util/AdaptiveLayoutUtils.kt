package com.unicalculator.core.designsystem.util

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    COMPACT,   // < 600dp (standard portrait phones)
    MEDIUM,    // 600dp - 839dp (foldables, small tablets, landscape phones)
    EXPANDED   // >= 840dp (large tablets, chromebooks, desktop)
}

data class AdaptiveWindowInfo(
    val widthClass: WindowWidthClass,
    val isLandscape: Boolean,
    val screenWidthDp: Int,
    val screenHeightDp: Int
) {
    val isTwoPaneSupported: Boolean
        get() = widthClass != WindowWidthClass.COMPACT || (isLandscape && screenWidthDp >= 520)

    val defaultElevation: Dp
        get() = when (widthClass) {
            WindowWidthClass.COMPACT -> 4.dp
            WindowWidthClass.MEDIUM -> 6.dp
            WindowWidthClass.EXPANDED -> 8.dp
        }

    val defaultCornerRadius: Dp
        get() = when (widthClass) {
            WindowWidthClass.COMPACT -> 18.dp
            WindowWidthClass.MEDIUM -> 22.dp
            WindowWidthClass.EXPANDED -> 26.dp
        }
}

@Composable
fun rememberAdaptiveWindowInfo(): AdaptiveWindowInfo {
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val screenHeightDp = configuration.screenHeightDp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    return remember(screenWidthDp, screenHeightDp, isLandscape) {
        val widthClass = when {
            screenWidthDp < 600 -> WindowWidthClass.COMPACT
            screenWidthDp < 840 -> WindowWidthClass.MEDIUM
            else -> WindowWidthClass.EXPANDED
        }
        AdaptiveWindowInfo(
            widthClass = widthClass,
            isLandscape = isLandscape,
            screenWidthDp = screenWidthDp,
            screenHeightDp = screenHeightDp
        )
    }
}
