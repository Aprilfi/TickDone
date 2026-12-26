package io.github.aprilfi.tickdone.util

import androidx.compose.ui.graphics.Color

object Quadrants {
    const val UNCLASSIFIED = -1
    const val IMPORTANT_URGENT = 0
    const val IMPORTANT_NOT_URGENT = 1
    const val NOT_IMPORTANT_URGENT = 2
    const val NOT_IMPORTANT_NOT_URGENT = 3

    fun label(quadrant: Int): String = when (quadrant) {
        IMPORTANT_URGENT -> "重要且紧急"
        IMPORTANT_NOT_URGENT -> "重要不紧急"
        NOT_IMPORTANT_URGENT -> "不重要但紧急"
        NOT_IMPORTANT_NOT_URGENT -> "不重要不紧急"
        else -> "未分类"
    }

    fun color(quadrant: Int): Color = when (quadrant) {
        IMPORTANT_URGENT -> Color(0xFFE5484D)
        IMPORTANT_NOT_URGENT -> Color(0xFF4C8DD8)
        NOT_IMPORTANT_URGENT -> Color(0xFFF2A63B)
        NOT_IMPORTANT_NOT_URGENT -> Color(0xFF3BA55D)
        else -> Color.Transparent
    }

    fun shortLabel(quadrant: Int): String = when (quadrant) {
        IMPORTANT_URGENT -> "重·急"
        IMPORTANT_NOT_URGENT -> "重·缓"
        NOT_IMPORTANT_URGENT -> "轻·急"
        NOT_IMPORTANT_NOT_URGENT -> "轻·缓"
        else -> ""
    }
}
