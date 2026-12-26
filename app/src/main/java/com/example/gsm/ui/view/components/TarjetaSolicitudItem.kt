package com.example.gsm.ui.view.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.PrioridadSolicitud
import com.example.gsm.data.model.Solicitud
import com.example.gsm.ui.theme.AppleGroupedBg
import com.example.gsm.ui.theme.AppleLabelPrimary
import com.example.gsm.ui.theme.AppleLabelSecondary
import com.example.gsm.ui.theme.AppleLabelTertiary
import com.example.gsm.ui.theme.GsmAmberBg
import com.example.gsm.ui.theme.GsmAmberText
import com.example.gsm.ui.theme.GsmOrangeText
import com.example.gsm.ui.view.screens.usuario.componentes.AlertRedBg
import com.example.gsm.ui.view.screens.usuario.componentes.AlertRedText
import com.example.gsm.ui.view.screens.usuario.componentes.SuccessGreenBg
import com.example.gsm.ui.view.screens.usuario.componentes.SuccessGreenText
import com.example.gsm.ui.view.screens.usuario.componentes.TeamworkBlue
import com.example.gsm.ui.view.screens.usuario.componentes.formatearEstado
import com.example.gsm.ui.view.screens.usuario.componentes.formatearPrioridad
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NeutralPillBg = AppleGroupedBg
private val WarningAmberBg = GsmAmberBg
private val WarningAmberText = GsmAmberText

fun formatearFechaHora(milisegundos: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(milisegundos))
}

private fun formatearSlaRestante(fechaLimite: Long, ahora: Long): String {
    val diffHoras = ((fechaLimite - ahora) / 3_600_000L).coerceAtLeast(1L)
    return if (diffHoras < 24L) "SLA ${diffHoras}h" else "SLA ${diffHoras / 24L}d"
}

/**
 * Componente reutilizable para mostrar una tarjeta de solicitud en la bandeja.
 * Estilo refinado Baseline UI: jerarquía tipográfica limpia, sin sobrecarga visual,
 * código monospace y contraste accesible.
 */
@Composable
fun TarjetaSolicitudItem(
    solicitud: Solicitud,
    ahora: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier,
    alHacerClic: () -> Unit
) {
    // Solo se marca atrasada si sigue abierta; los estados terminales ya no cuentan como vencidos
    val estaCerrada = solicitud.estado == EstadoSolicitud.RESUELTA ||
            solicitud.estado == EstadoSolicitud.CERRADA ||
            solicitud.estado == EstadoSolicitud.CANCELADA
    val estaAtrasada = solicitud.fechaLimite != null &&
            solicitud.fechaLimite < ahora &&
            !estaCerrada

    // Colores semánticos por estado para distinguir rápido tickets resueltos, cancelados o bloqueados
    val (fondoEstado, textoEstado) = when (solicitud.estado) {
        EstadoSolicitud.RESUELTA, EstadoSolicitud.CERRADA -> Pair(SuccessGreenBg, SuccessGreenText)
        EstadoSolicitud.CANCELADA -> Pair(AlertRedBg, AlertRedText)
        EstadoSolicitud.PENDIENTE_INFORMACION -> Pair(WarningAmberBg, WarningAmberText)
        else -> Pair(TeamworkBlue.copy(alpha = 0.10f), TeamworkBlue)
    }

    val colorAcentoLateral = when {
        estaAtrasada -> AlertRedText
        !estaCerrada && solicitud.prioridad == PrioridadSolicitud.URGENTE -> GsmOrangeText
        !estaCerrada && solicitud.prioridad == PrioridadSolicitud.ALTA -> WarningAmberText
        else -> null
    }

    val interactionSource = remember { MutableInteractionSource() }
    val presionada by interactionSource.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionada) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "cardPressScale"
    )

    Surface(
        onClick = alHacerClic,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
    ) {
        Column(
            modifier = Modifier
                .drawBehind {
                    if (colorAcentoLateral != null) {
                        drawRect(color = colorAcentoLateral, size = Size(3.5.dp.toPx(), size.height))
                    }
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. FILA SUPERIOR: Código Monospace + Badges de Estado / SLA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeutralPillBg
                ) {
                    Text(
                        text = solicitud.codigoSeguimiento,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = AppleLabelPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (estaAtrasada) {
                        Surface(color = AlertRedBg, shape = CircleShape) {
                            Text(
                                text = "Atrasada",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlertRedText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else if (!estaCerrada && solicitud.fechaLimite != null) {
                        Surface(color = WarningAmberBg, shape = CircleShape) {
                            Text(
                                text = formatearSlaRestante(solicitud.fechaLimite, ahora),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmberText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        color = fondoEstado,
                        shape = CircleShape
                    ) {
                        Text(
                            text = formatearEstado(solicitud.estado),
                            style = MaterialTheme.typography.labelSmall,
                            color = textoEstado,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 2. TÍTULO DEL TICKET (Text-balance, maxLines 2, ellipsis)
            Text(
                text = solicitud.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppleLabelPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!solicitud.referencia.isNullOrBlank()) {
                Text(
                    text = "Ref: ${solicitud.referencia}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TeamworkBlue,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 3. PIE DE TARJETA: Categoría + Prioridad + Chevron iOS (›)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val textoAsignacion = if (solicitud.tecnicoId != null) "Asignado" else "Sin asignar"
                Text(
                    text = "${solicitud.categoria.descripcion} · $textoAsignacion",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppleLabelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = NeutralPillBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = formatearPrioridad(solicitud.prioridad),
                            style = MaterialTheme.typography.labelSmall,
                            color = AppleLabelSecondary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppleLabelTertiary,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        }
    }
}
