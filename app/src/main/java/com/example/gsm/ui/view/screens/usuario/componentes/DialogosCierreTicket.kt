package com.example.gsm.ui.view.screens.usuario.componentes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gsm.ui.theme.AppleGroupedBg
import com.example.gsm.ui.theme.AppleLabelPrimary
import com.example.gsm.ui.theme.GsmRedBg
import com.example.gsm.ui.theme.GsmRedText
import com.example.gsm.ui.view.components.GsmDialog
import com.example.gsm.ui.view.components.GsmHaptics
import com.example.gsm.ui.view.components.pressableScale

/**
 * Tarjeta de conformidad y calificación CSAT (1-5 estrellas) cuando el ticket está RESUELTA.
 */
@Composable
fun TarjetaCierreCalificacionCliente(
    onConfirmarCierre: (calificacion: Int) -> Unit
) {
    var calificacionSeleccionada by remember { mutableIntStateOf(5) }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SuccessGreenBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreenText)
                Text(
                    text = "Ticket Resuelto por Soporte",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SuccessGreenText
                )
            }
            Text(
                text = "El equipo técnico finalizó la atención. Califica el servicio y confirma tu conformidad para cerrar el caso.",
                style = MaterialTheme.typography.bodySmall,
                color = AppleLabelPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (estrella in 1..5) {
                    val activa = estrella <= calificacionSeleccionada
                    val escalaEstrella by animateFloatAsState(
                        targetValue = if (activa) 1.18f else 1f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                        label = "escalaEstrella$estrella"
                    )
                    IconButton(
                        onClick = {
                            calificacionSeleccionada = estrella
                            GsmHaptics.tap(haptic)
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "$estrella estrellas",
                            tint = if (activa) Color(0xFFF59E0B) else Color(0xFFCBD5E1),
                            modifier = Modifier
                                .size(28.dp)
                                .graphicsLayer {
                                    scaleX = escalaEstrella
                                    scaleY = escalaEstrella
                                }
                        )
                    }
                }
            }
            Button(
                onClick = {
                    GsmHaptics.exito(haptic)
                    onConfirmarCierre(calificacionSeleccionada)
                },
                interactionSource = interactionSource,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreenText),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .pressableScale(interactionSource)
            ) {
                Text("Confirmar Conformidad y Cerrar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Diálogo unificado estilo Apple para ingresar motivo de cancelación o solicitud de anulación.
 */
@Composable
fun DialogoMotivoTicket(
    titulo: String,
    descripcion: String,
    placeholder: String,
    textoConfirmar: String,
    colorConfirmar: Color,
    onConfirmar: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var motivo by remember { mutableStateOf("") }
    val esDestructivo = colorConfirmar == AlertRedText || colorConfirmar == GsmRedText

    GsmDialog(
        icono = Icons.Rounded.EditNote,
        colorIcono = colorConfirmar,
        fondoIcono = colorConfirmar.copy(alpha = 0.12f),
        titulo = titulo,
        mensaje = descripcion,
        textoConfirmar = textoConfirmar,
        textoCancelar = "Volver",
        esDestructivo = esDestructivo,
        onConfirmar = { onConfirmar(motivo) },
        onDismiss = onDismiss,
        contenidoExtra = {
            OutlinedTextField(
                value = motivo,
                onValueChange = { motivo = it },
                placeholder = { Text(placeholder) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = AppleGroupedBg,
                    unfocusedBorderColor = Color.Transparent
                )
            )
        }
    )
}

@Composable
fun DialogoDesasignarTecnico(
    nombreTecnico: String,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    GsmDialog(
        icono = Icons.Rounded.PersonRemove,
        colorIcono = GsmRedText,
        fondoIcono = GsmRedBg,
        titulo = "¿Desasignar Técnico?",
        mensaje = "¿Deseas retirar a $nombreTecnico de este ticket? La solicitud volverá a 'En revisión' para ser reasignada.",
        textoConfirmar = "Confirmar Desasignación",
        esDestructivo = true,
        onConfirmar = onConfirmar,
        onDismiss = onDismiss
    )
}
