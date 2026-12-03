package id.ac.praktikum.monitoringproduksi.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

val QuietThemeEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
const val THEME_TRANSITION_DURATION_MS = 420

@Stable
class ThemeTransitionController {
    var transitionId by mutableIntStateOf(0)
        private set
    var isTransitioning by mutableStateOf(false)
        internal set

    // Mulai dari 0f agar frame pertama transisi langsung memiliki remainingAlpha = 1f tanpa kedip
    val progress = Animatable(0f)

    fun trigger(applyThemeChange: () -> Unit) {
        // Tandai transisi aktif sebelum state tema berubah agar layer lama tidak tertimpa
        isTransitioning = true
        transitionId++
        applyThemeChange()
    }
}

@Composable
fun rememberThemeTransitionController(): ThemeTransitionController {
    val controller = remember { ThemeTransitionController() }
    LaunchedEffect(controller.transitionId) {
        if (controller.transitionId > 0) {
            controller.progress.snapTo(0f)
            controller.progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = THEME_TRANSITION_DURATION_MS,
                    easing = QuietThemeEase
                )
            )
            controller.isTransitioning = false
            controller.progress.snapTo(0f)
        }
    }
    return controller
}

/**
 * Membungkus konten UI dengan efek cross-dissolve berbasis GPU GraphicsLayer.
 * Selama transisi Light <-> Dark, layar lama dirender dari cache GPU dan memudar
 * di atas layar baru tanpa memicu rekomposisi berulang pada seluruh pohon UI.
 */
@Composable
fun ThemeDissolveContainer(
    controller: ThemeTransitionController,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cachedLayer = rememberGraphicsLayer()

    Box(
        modifier = modifier.drawWithContent {
            if (!controller.isTransitioning) {
                // Pastikan alpha selalu 1f setelah transisi selesai agar tampilan tidak hilang/blank
                cachedLayer.alpha = 1f
                cachedLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(cachedLayer)
            } else {
                drawContent()
                val remainingAlpha = (1f - controller.progress.value).coerceIn(0f, 1f)
                if (remainingAlpha > 0.001f && cachedLayer.size.width > 0 && cachedLayer.size.height > 0) {
                    cachedLayer.alpha = remainingAlpha
                    drawLayer(cachedLayer)
                }
            }
        }
    ) {
        content()
    }
}
