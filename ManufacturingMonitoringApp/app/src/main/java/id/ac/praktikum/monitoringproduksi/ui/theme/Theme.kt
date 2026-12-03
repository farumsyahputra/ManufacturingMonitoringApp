package id.ac.praktikum.monitoringproduksi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palet Modern Minimalis: Elegan, Lembut di Mata, dan Bebas Tampilan Norak / AI Slop
private val ModernIndustrialColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),               // Modern Tech Blue
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFF6FF),      // Soft Blue 50
    onPrimaryContainer = Color(0xFF1D4ED8),
    secondary = Color(0xFF475569),             // Slate 600
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1F5F9),    // Slate 100
    onSecondaryContainer = Color(0xFF0F172A),
    background = Color(0xFFF8FAFC),            // Slate 50 (Soft, calming background)
    onBackground = Color(0xFF0F172A),          // Slate 900 (High-readability text)
    surface = Color(0xFFFFFFFF),               // Pure White Card Surface
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),        // Slate 100
    onSurfaceVariant = Color(0xFF64748B),      // Slate 500 (Subtle secondary labels)
    outline = Color(0xFFE2E8F0),               // Slate 200 (Clean, thin micro-borders)
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48),                 // Rose 600
    onError = Color.White
)

data class StatusStyle(
    val fg: Color,
    val bg: Color,
    val border: Color
)

object StatusColors {
    // Semantic Soft Tints (tidak silau dan tidak membuat mata lelah)
    val Green = Color(0xFF059669)       // Emerald 600
    val GreenBg = Color(0xFFECFDF5)     // Emerald 50
    val GreenBorder = Color(0xFFA7F3D0) // Emerald 200

    val Orange = Color(0xFFD97706)      // Amber 600
    val OrangeBg = Color(0xFFFFFBEB)    // Amber 50
    val OrangeBorder = Color(0xFFFDE68A)// Amber 200

    val Red = Color(0xFFE11D48)         // Rose 600
    val RedBg = Color(0xFFFFF1F2)       // Rose 50
    val RedBorder = Color(0xFFFECDD3)   // Rose 200

    val Blue = Color(0xFF2563EB)        // Blue 600
    val BlueBg = Color(0xFFEFF6FF)      // Blue 50
    val BlueBorder = Color(0xFFBFDBFE)  // Blue 200

    val Gray = Color(0xFF475569)        // Slate 600
    val GrayBg = Color(0xFFF1F5F9)      // Slate 100
    val GrayBorder = Color(0xFFE2E8F0)  // Slate 200

    fun forLineStatus(status: String): StatusStyle = when (status) {
        "ACHIEVED" -> StatusStyle(Green, GreenBg, GreenBorder)
        "ON PROGRESS" -> StatusStyle(Orange, OrangeBg, OrangeBorder)
        "BEHIND TARGET" -> StatusStyle(Red, RedBg, RedBorder)
        else -> StatusStyle(Gray, GrayBg, GrayBorder)
    }

    fun forMachineStatus(status: String): StatusStyle = when (status) {
        "RUNNING" -> StatusStyle(Green, GreenBg, GreenBorder)
        "STOP" -> StatusStyle(Red, RedBg, RedBorder)
        "PROBLEM" -> StatusStyle(Orange, OrangeBg, OrangeBorder)
        "MAINTENANCE" -> StatusStyle(Blue, BlueBg, BlueBorder)
        else -> StatusStyle(Gray, GrayBg, GrayBorder)
    }

    fun forProblemStatus(status: String): StatusStyle = when (status) {
        "OPEN" -> StatusStyle(Red, RedBg, RedBorder)
        "IN PROGRESS" -> StatusStyle(Orange, OrangeBg, OrangeBorder)
        "RESOLVED" -> StatusStyle(Green, GreenBg, GreenBorder)
        else -> StatusStyle(Gray, GrayBg, GrayBorder)
    }
}

@Composable
fun StockAndroidMonitoringTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ModernIndustrialColorScheme,
        content = content
    )
}
