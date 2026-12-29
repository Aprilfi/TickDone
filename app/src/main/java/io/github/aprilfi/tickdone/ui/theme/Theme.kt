package io.github.aprilfi.tickdone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Accent {
    val QingLan = Color(0xFF4772FA)
    val EvaRed = Color(0xFFC8102E)
    val SongShi = Color(0xFF14B8A6)
    val MiQing = Color(0xFF0E7490)
    val XingHuang = Color(0xFFF59E0B)
    val TaoYao = Color(0xFFEC4899)
    val MuShanZi = Color(0xFF8B5CF6)
    val ChenXiang = Color(0xFFB45309)
    val ZangLan = Color(0xFF1D4ED8)

    val all = listOf(QingLan, SongShi, MiQing, XingHuang, TaoYao, MuShanZi, ChenXiang, ZangLan)
    val names = listOf("晴蓝", "松石", "秘青", "杏黄", "桃夭", "暮山紫", "沉香", "藏蓝")
}

object PriorityColor {
    val None = Color(0xFF9AA0A6)
    val Low = Color(0xFF4C8DD8)
    val Medium = Color(0xFFF2A63B)
    val High = Color(0xFFE5484D)

    fun of(priority: Int): Color = when (priority) {
        1 -> Low
        2 -> Medium
        3 -> High
        else -> None
    }
}

fun lightScheme(accent: Color): ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.14f),
    onPrimaryContainer = accent,
    secondaryContainer = Color(0xFFE8EAED),
    onSecondaryContainer = Color(0xFF3C4043),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF1A1A1C),
    surface = Color.White,
    onSurface = Color(0xFF1A1A1C),
    surfaceVariant = Color(0xFFF0F1F3),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0),
    outlineVariant = Color(0xFFECEEF0),
    error = PriorityColor.High,
    secondary = Color(0xFF5F6368)
)

fun darkScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.28f),
    onPrimaryContainer = Color.White,
    secondaryContainer = Color(0xFF2B2B30),
    onSecondaryContainer = Color(0xFFD5D7DB),
    background = Color.Black,
    onBackground = Color(0xFFECECEE),
    surface = Color(0xFF0D0D0F),
    onSurface = Color(0xFFECECEE),
    surfaceVariant = Color(0xFF1B1B1E),
    onSurfaceVariant = Color(0xFF9AA0A6),
    outline = Color(0xFF2C2C30),
    outlineVariant = Color(0xFF222226),
    error = PriorityColor.High,
    secondary = Color(0xFF9AA0A6)
)

@Composable
fun TickDoneTheme(
    accent: Color = Accent.QingLan,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme(accent) else lightScheme(accent),
        shapes = MaterialTheme.shapes.copy(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(32.dp)
        ),
        content = content
    )
}
