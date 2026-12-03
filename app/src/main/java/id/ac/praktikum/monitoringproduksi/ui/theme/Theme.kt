package id.ac.praktikum.monitoringproduksi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val QuietSlateLightColorScheme = lightColorScheme(
    primary = SlateLightPrimary,
    onPrimary = SlateLightOnPrimary,
    primaryContainer = SlateLightPrimaryContainer,
    onPrimaryContainer = SlateLightOnPrimaryContainer,
    secondary = SlateLightSecondary,
    onSecondary = SlateLightOnSecondary,
    secondaryContainer = SlateLightSecondaryContainer,
    onSecondaryContainer = SlateLightOnSecondaryContainer,
    tertiary = SlateLightTertiary,
    onTertiary = SlateLightOnTertiary,
    tertiaryContainer = SlateLightTertiaryContainer,
    onTertiaryContainer = SlateLightOnTertiaryContainer,
    background = SlateLightBackground,
    onBackground = SlateLightOnBackground,
    surface = SlateLightSurface,
    onSurface = SlateLightOnSurface,
    surfaceVariant = SlateLightSurfaceVariant,
    onSurfaceVariant = SlateLightOnSurfaceVariant,
    surfaceContainerLowest = SlateLightSurfaceContainerLowest,
    surfaceContainerLow = SlateLightSurfaceContainerLow,
    surfaceContainer = SlateLightSurfaceContainer,
    surfaceContainerHigh = SlateLightSurfaceContainerHigh,
    surfaceContainerHighest = SlateLightSurfaceContainerHighest,
    outline = SlateLightOutline,
    outlineVariant = SlateLightOutlineVariant,
    error = StatusDangerLight,
    onError = Color.White,
    errorContainer = StatusDangerBgLight,
    onErrorContainer = StatusDangerLight,
    inverseSurface = SlateLightInverseSurface,
    inverseOnSurface = SlateLightInverseOnSurface,
    inversePrimary = SlateLightInversePrimary
)

private val QuietSlateDarkColorScheme = darkColorScheme(
    primary = SlateDarkPrimary,
    onPrimary = SlateDarkOnPrimary,
    primaryContainer = SlateDarkPrimaryContainer,
    onPrimaryContainer = SlateDarkOnPrimaryContainer,
    secondary = SlateDarkSecondary,
    onSecondary = SlateDarkOnSecondary,
    secondaryContainer = SlateDarkSecondaryContainer,
    onSecondaryContainer = SlateDarkOnSecondaryContainer,
    tertiary = SlateDarkTertiary,
    onTertiary = SlateDarkOnTertiary,
    tertiaryContainer = SlateDarkTertiaryContainer,
    onTertiaryContainer = SlateDarkOnTertiaryContainer,
    background = SlateDarkBackground,
    onBackground = SlateDarkOnBackground,
    surface = SlateDarkSurface,
    onSurface = SlateDarkOnSurface,
    surfaceVariant = SlateDarkSurfaceVariant,
    onSurfaceVariant = SlateDarkOnSurfaceVariant,
    surfaceContainerLowest = SlateDarkSurfaceContainerLowest,
    surfaceContainerLow = SlateDarkSurfaceContainerLow,
    surfaceContainer = SlateDarkSurfaceContainer,
    surfaceContainerHigh = SlateDarkSurfaceContainerHigh,
    surfaceContainerHighest = SlateDarkSurfaceContainerHighest,
    outline = SlateDarkOutline,
    outlineVariant = SlateDarkOutlineVariant,
    error = StatusDangerDark,
    onError = Color(0xFF2B0D12),
    errorContainer = StatusDangerBgDark,
    onErrorContainer = StatusDangerDark,
    inverseSurface = SlateDarkInverseSurface,
    inverseOnSurface = SlateDarkInverseOnSurface,
    inversePrimary = SlateDarkInversePrimary
)

@Immutable
data class StatusStyle(
    val fg: Color,
    val bg: Color
)

@Immutable
data class QuietSemanticColors(
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val info: Color,
    val infoBg: Color,
    val neutral: Color,
    val neutralBg: Color
) {
    fun forLineStatus(status: String): StatusStyle = when (status) {
        "ACHIEVED" -> StatusStyle(success, successBg)
        "ON PROGRESS" -> StatusStyle(warning, warningBg)
        "BEHIND TARGET" -> StatusStyle(danger, dangerBg)
        else -> StatusStyle(neutral, neutralBg)
    }

    fun forMachineStatus(status: String): StatusStyle = when (status) {
        "RUNNING" -> StatusStyle(success, successBg)
        "STOP" -> StatusStyle(danger, dangerBg)
        "PROBLEM" -> StatusStyle(warning, warningBg)
        "MAINTENANCE" -> StatusStyle(info, infoBg)
        else -> StatusStyle(neutral, neutralBg)
    }

    fun forProblemStatus(status: String): StatusStyle = when (status) {
        "OPEN" -> StatusStyle(danger, dangerBg)
        "IN PROGRESS" -> StatusStyle(warning, warningBg)
        "RESOLVED" -> StatusStyle(success, successBg)
        else -> StatusStyle(neutral, neutralBg)
    }

    fun forProblemImpact(impact: String): StatusStyle = when (impact) {
        "Stop Produksi" -> StatusStyle(danger, dangerBg)
        "Reduced Speed" -> StatusStyle(warning, warningBg)
        else -> StatusStyle(neutral, neutralBg)
    }
}

private val LightQuietSemanticColors = QuietSemanticColors(
    success = StatusSuccessLight,
    successBg = StatusSuccessBgLight,
    warning = StatusWarningLight,
    warningBg = StatusWarningBgLight,
    danger = StatusDangerLight,
    dangerBg = StatusDangerBgLight,
    info = StatusInfoLight,
    infoBg = StatusInfoBgLight,
    neutral = StatusNeutralLight,
    neutralBg = StatusNeutralBgLight
)

private val DarkQuietSemanticColors = QuietSemanticColors(
    success = StatusSuccessDark,
    successBg = StatusSuccessBgDark,
    warning = StatusWarningDark,
    warningBg = StatusWarningBgDark,
    danger = StatusDangerDark,
    dangerBg = StatusDangerBgDark,
    info = StatusInfoDark,
    infoBg = StatusInfoBgDark,
    neutral = StatusNeutralDark,
    neutralBg = StatusNeutralBgDark
)

val LocalQuietColors = staticCompositionLocalOf { LightQuietSemanticColors }

@Composable
fun QuietMonitoringTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) QuietSlateDarkColorScheme else QuietSlateLightColorScheme
    val semanticColors = if (darkTheme) DarkQuietSemanticColors else LightQuietSemanticColors

    CompositionLocalProvider(LocalQuietColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuietTypography,
            shapes = QuietShapes,
            content = content
        )
    }
}

@Composable
fun FreshFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    QuietMonitoringTheme(darkTheme = darkTheme, content = content)
}
