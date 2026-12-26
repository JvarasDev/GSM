package com.example.gsm.ui.view.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gsm.ui.theme.AppleLabelPrimary
import com.example.gsm.ui.theme.AppleLabelSecondary
import com.example.gsm.ui.theme.GsmGreenBg
import com.example.gsm.ui.theme.GsmGreenText
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sacudida horizontal breve en compositor (sin relayout) + háptico cuando [trigger] > 0.
 */
fun Modifier.shakeOnError(trigger: Int): Modifier = composed {
    val offsetPx = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    val distanciaPx = with(LocalDensity.current) { 10.dp.toPx() }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val pasos = listOf(-distanciaPx, distanciaPx, -distanciaPx * 0.6f, distanciaPx * 0.6f, 0f)
            pasos.forEach { destino ->
                offsetPx.animateTo(destino, animationSpec = tween(durationMillis = 48))
            }
        }
    }

    this.graphicsLayer { translationX = offsetPx.value }
}

/**
 * Confirmación de éxito sobria estilo Apple: velo translúcido blanco, halo esmeralda sutil,
 * check dibujado trazo a trazo con resorte y partículas radiales discretas.
 */
@Composable
fun PantallaExitoCompleta(
    titulo: String,
    subtitulo: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val progresoFondo = remember { Animatable(0f) }
    val escalaCirculo = remember { Animatable(0.55f) }
    val progresoCheck = remember { Animatable(0f) }
    val progresoParticulas = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        GsmHaptics.exito(haptic)
        launch { progresoFondo.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing)) }
        launch {
            escalaCirculo.animateTo(1f, animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium))
        }
        launch { progresoCheck.animateTo(1f, animationSpec = tween(320, delayMillis = 80, easing = FastOutSlowInEasing)) }
        progresoParticulas.animateTo(1f, animationSpec = tween(520, delayMillis = 120, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progresoFondo.value }
            .background(Color.White.copy(alpha = 0.94f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(164.dp)) {
                // Halo y partículas discretas estilo iOS
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centro = Offset(size.width / 2f, size.height / 2f)
                    val p = progresoParticulas.value
                    val radioHalo = 54.dp.toPx() + (18.dp.toPx() * p)
                    drawCircle(
                        color = GsmGreenText.copy(alpha = 0.14f * (1f - p * 0.7f)),
                        radius = radioHalo,
                        center = centro
                    )
                    if (p > 0f && p < 1f) {
                        val radioPts = 46.dp.toPx() + (30.dp.toPx() * p)
                        for (i in 0 until 8) {
                            val ang = (Math.PI * 2.0 * i) / 8.0
                            val dx = (cos(ang) * radioPts).toFloat()
                            val dy = (sin(ang) * radioPts).toFloat()
                            drawCircle(
                                color = GsmGreenText.copy(alpha = (1f - p) * 0.65f),
                                radius = (3.5.dp.toPx() * (1f - p * 0.4f)),
                                center = Offset(centro.x + dx, centro.y + dy)
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = GsmGreenBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = escalaCirculo.value
                            scaleY = escalaCirculo.value
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val checkPath = Path().apply {
                            moveTo(w * 0.28f, h * 0.52f)
                            lineTo(w * 0.43f, h * 0.67f)
                            lineTo(w * 0.73f, h * 0.35f)
                        }
                        val trazoParcial = Path()
                        val measure = PathMeasure().apply { setPath(checkPath, false) }
                        measure.getSegment(0f, measure.length * progresoCheck.value, trazoParcial, true)
                        drawPath(
                            path = trazoParcial,
                            color = GsmGreenText,
                            style = Stroke(
                                width = 6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = AppleLabelPrimary,
                textAlign = TextAlign.Center
            )

            if (!subtitulo.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppleLabelSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
