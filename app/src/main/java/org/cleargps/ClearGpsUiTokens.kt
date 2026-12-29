package org.cleargps

import androidx.compose.ui.unit.dp

/**
 * Shared layout metrics for the Clear GPS Compose UI.
 *
 * Keep these values semantic: screen gutters, section rhythm and card geometry should
 * be changed here rather than drifting independently between screens.
 */
internal object ClearGpsUiTokens {
    val ScreenHorizontalPadding = 16.dp
    val ScreenVerticalPadding = 12.dp
    val SectionSpacing = 12.dp
    val CardPadding = 16.dp
    val CardCornerRadius = 20.dp
    val ControlCornerRadius = 14.dp
    val CompactCornerRadius = 16.dp
    val RowSpacing = 8.dp
}
