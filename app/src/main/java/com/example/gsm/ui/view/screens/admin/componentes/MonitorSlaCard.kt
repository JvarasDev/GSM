package com.example.gsm.ui.view.screens.admin.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gsm.ui.view.components.pressableScale
import com.example.gsm.ui.view.screens.usuario.componentes.AlertRedBg
import com.example.gsm.ui.view.screens.usuario.componentes.AlertRedText
import com.example.gsm.ui.view.screens.usuario.componentes.SeccionTitulo
import com.example.gsm.ui.view.screens.usuario.componentes.SuccessGreenBg
import com.example.gsm.ui.view.screens.usuario.componentes.SuccessGreenText

/**
 * Monitor visual de cumplimiento del SLA con transición suave de color y conteo animado.
 */
@Composable
fun MonitorSlaCard(
    atrasadas: Int,
    onClick: () -> Unit = {}
) {
    val hayAtrasadas = atrasadas > 0
    val interactionSource = remember { MutableInteractionSource() }
    val atrasadasAnim by animateIntAsState(
        targetValue = atrasadas,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "slaAtrasadas"
    )
    val colorFondo by animateColorAsState(
        targetValue = if (hayAtrasadas) AlertRedBg else SuccessGreenBg,
        animationSpec = tween(250),
        label = "slaFondo"
    )
    val colorTexto by animateColorAsState(
        targetValue = if (hayAtrasadas) AlertRedText else SuccessGreenText,
        animationSpec = tween(250),
        label = "slaTexto"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        SeccionTitulo("Estado de Cumplimiento SLA")
        Surface(
            onClick = onClick,
            enabled = hayAtrasadas,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(20.dp),
            color = colorFondo,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (hayAtrasadas) Modifier.pressableScale(interactionSource) else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (hayAtrasadas) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colorTexto,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = if (hayAtrasadas) "Tickets Fuera de Plazo" else "SLA al Día",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorTexto
                        )
                        Text(
                            text = if (hayAtrasadas) "Toca para revisar los vencidos" else "Ninguna solicitud con plazo vencido",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorTexto.copy(alpha = 0.85f)
                        )
                    }
                }
                Text(
                    text = "$atrasadasAnim",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = colorTexto
                )
            }
        }
    }
}
