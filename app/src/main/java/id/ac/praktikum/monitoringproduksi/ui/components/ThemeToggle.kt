package id.ac.praktikum.monitoringproduksi.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.praktikum.monitoringproduksi.ui.theme.SlateDarkOnSurfaceVariant
import id.ac.praktikum.monitoringproduksi.ui.theme.SlateDarkSurfaceContainerHighest
import id.ac.praktikum.monitoringproduksi.ui.theme.SlateDarkSurfaceContainerLowest
import id.ac.praktikum.monitoringproduksi.ui.theme.SlateLightOnSurfaceVariant
import id.ac.praktikum.monitoringproduksi.ui.theme.SlateLightSurfaceContainerHigh
import id.ac.praktikum.monitoringproduksi.ui.theme.SlateLightSurfaceContainerLowest
import kotlin.math.PI
import kotlin.math.sin

private val ToggleWidth = 110.dp
private val ToggleHeight = 38.dp
private val KnobSize = 30.dp
private val TrackPadding = 4.dp

/**
 * Toggle neumorphic compact LIGHT MODE / DARK MODE:
 * - Ukuran ringkas (110 x 38 dp)
 * - Kurva gerak sinkron (420ms QuietThemeEase) dengan efek morphing elastis halus
 *   pada knob saat meluncur dan pergeseran label mikro
 * - Seluruh animasi dieksekusi pada graphicsLayer & drawBehind (60/120fps tanpa lag).
 */
@Composable
fun NeumorphicThemeToggle(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val travelPx = remember(density) {
        with(density) { (ToggleWidth - KnobSize - TrackPadding * 2).toPx() }
    }
    val driftPx = remember(density) {
        with(density) { 5.dp.toPx() }
    }

    val progressState = animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = tween(
            durationMillis = THEME_TRANSITION_DURATION_MS,
            easing = QuietThemeEase
        ),
        label = "themeToggleProgress"
    )

    val trackShape = RoundedCornerShape(100.dp)
    val insetBrush = remember(isDark) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color.Black.copy(alpha = 0.5f), Color.White.copy(alpha = 0.08f))
            } else {
                listOf(Color.Black.copy(alpha = 0.14f), Color.White.copy(alpha = 0.85f))
            }
        )
    }
    val knobEdgeBrush = remember(isDark) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.24f))
            } else {
                listOf(Color.White, Color.Black.copy(alpha = 0.06f))
            }
        )
    }

    val colorScheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 9.5.sp,
        lineHeight = 11.sp,
        letterSpacing = 0.5.sp
    )

    Box(
        modifier = modifier
            .size(width = ToggleWidth, height = ToggleHeight)
            .clip(trackShape)
            .drawBehind {
                drawRect(
                    lerp(
                        SlateLightSurfaceContainerHigh,
                        SlateDarkSurfaceContainerLowest,
                        progressState.value
                    )
                )
            }
            .border(1.5.dp, insetBrush, trackShape)
            .toggleable(
                value = isDark,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { onToggle() }
            )
            .padding(TrackPadding),
        contentAlignment = Alignment.CenterStart
    ) {
        // Label LIGHT MODE (kanan saat terang, bergeser halus saat menghilang)
        Text(
            text = "LIGHT\nMODE",
            style = labelStyle,
            color = SlateLightOnSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .graphicsLayer {
                    val p = progressState.value
                    alpha = (1f - p * 1.45f).coerceIn(0f, 1f)
                    translationX = -p * driftPx
                }
        )

        // Label DARK MODE (kiri saat gelap, masuk halus dari arah kanan)
        Text(
            text = "DARK\nMODE",
            style = labelStyle,
            color = SlateDarkOnSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .graphicsLayer {
                    val p = progressState.value
                    alpha = ((p - 0.25f) * 1.45f).coerceIn(0f, 1f)
                    translationX = (1f - p) * driftPx
                }
        )

        // Knob timbul dengan morphing elastis halus di tengah luncuran
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val p = progressState.value
                    val stretch = sin(p * PI).toFloat()
                    translationX = p * travelPx
                    scaleX = 1f + stretch * 0.14f
                    scaleY = 1f - stretch * 0.04f
                }
                .size(KnobSize)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.28f)
                )
                .clip(CircleShape)
                .drawBehind {
                    drawRect(
                        lerp(
                            SlateLightSurfaceContainerLowest,
                            SlateDarkSurfaceContainerHighest,
                            progressState.value
                        )
                    )
                }
                .border(1.2.dp, knobEdgeBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val iconTint = colorScheme.onSurfaceVariant
            Icon(
                imageVector = Icons.Outlined.LightMode,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(17.dp)
                    .graphicsLayer {
                        val p = progressState.value
                        val a = (1f - p * 1.45f).coerceIn(0f, 1f)
                        rotationZ = p * 90f
                        scaleX = 0.72f + 0.28f * a
                        scaleY = 0.72f + 0.28f * a
                        alpha = a
                    }
            )
            Icon(
                imageVector = Icons.Outlined.DarkMode,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        val p = progressState.value
                        val a = ((p - 0.3f) * 1.45f).coerceIn(0f, 1f)
                        rotationZ = (p - 1f) * 90f
                        scaleX = 0.72f + 0.28f * a
                        scaleY = 0.72f + 0.28f * a
                        alpha = a
                    }
            )
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.5.dp, end = 4.5.dp)
                    .size(6.5.dp)
                    .graphicsLayer {
                        val p = progressState.value
                        val a = ((p - 0.38f) * 1.6f).coerceIn(0f, 1f)
                        scaleX = 0.6f + 0.4f * a
                        scaleY = 0.6f + 0.4f * a
                        alpha = a
                    }
            )
        }
    }
}
