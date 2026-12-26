package com.example.gsm.ui.view.screens.usuario.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.PrioridadSolicitud
import com.example.gsm.ui.theme.AppleGroupedBg
import com.example.gsm.ui.theme.GsmAmberBg
import com.example.gsm.ui.theme.GsmAmberText
import com.example.gsm.ui.theme.GsmBlue
import com.example.gsm.ui.theme.GsmChatBg
import com.example.gsm.ui.theme.GsmGreenBg
import com.example.gsm.ui.theme.GsmGreenText
import com.example.gsm.ui.theme.GsmOrangeBg
import com.example.gsm.ui.theme.GsmOrangeText
import com.example.gsm.ui.theme.GsmPurpleBg
import com.example.gsm.ui.theme.GsmPurpleText
import com.example.gsm.ui.theme.GsmRedBg
import com.example.gsm.ui.theme.GsmRedText

// -------------------------------------------------------------------------
// Alias compatibles que apuntan a la fuente única de verdad en ui/theme/Color.kt
// -------------------------------------------------------------------------
val AppleBackground = AppleGroupedBg
val AppleInputFill = AppleGroupedBg
val ChatBackground = GsmChatBg
val TeamworkBlue = GsmBlue
val InternalNoteBg = GsmAmberBg
val InternalNoteText = GsmAmberText
val SuccessGreenBg = GsmGreenBg
val SuccessGreenText = GsmGreenText
val AlertRedBg = GsmRedBg
val AlertRedText = GsmRedText
val PurpleBadgeBg = GsmPurpleBg
val PurpleBadgeText = GsmPurpleText
val OrangeBadgeBg = GsmOrangeBg
val OrangeBadgeText = GsmOrangeText
val InactiveBadgeBg = GsmRedBg
val InactiveBadgeText = Color(0xFFC62828)

/**
 * Título de sección en mayúsculas estilo iOS Settings.
 */
@Composable
fun SeccionTitulo(texto: String) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

/**
 * Píldora de estado o etiqueta con forma circular y colores semánticos suaves.
 */
@Composable
fun BadgePill(
    texto: String,
    colorFondo: Color,
    colorTexto: Color
) {
    Surface(
        color = colorFondo,
        shape = CircleShape
    ) {
        Text(
            text = texto.replace("_", " "),
            style = MaterialTheme.typography.labelSmall,
            color = colorTexto,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun formatearEstado(estado: EstadoSolicitud): String = when (estado) {
    EstadoSolicitud.RECIBIDA -> "Recibida"
    EstadoSolicitud.EN_REVISION -> "En revisión"
    EstadoSolicitud.ASIGNADA -> "Asignada"
    EstadoSolicitud.EN_PROCESO -> "En proceso"
    EstadoSolicitud.PENDIENTE_INFORMACION -> "Pendiente info"
    EstadoSolicitud.RESUELTA -> "Resuelta"
    EstadoSolicitud.CERRADA -> "Cerrada"
    EstadoSolicitud.CANCELADA -> "Cancelada"
}

fun formatearPrioridad(prioridad: PrioridadSolicitud): String = when (prioridad) {
    PrioridadSolicitud.BAJA -> "Baja"
    PrioridadSolicitud.MEDIA -> "Media"
    PrioridadSolicitud.ALTA -> "Alta"
    PrioridadSolicitud.URGENTE -> "Urgente"
}

/**
 * Tarjeta estándar de estado vacío reutilizada entre bandejas y archivo.
 */
@Composable
fun EstadoVacioCard(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    modifier: Modifier = Modifier,
    accion: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.5.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = AppleBackground,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1C1C1E)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF8E8E93),
                textAlign = TextAlign.Center
            )
            if (accion != null) {
                Spacer(modifier = Modifier.height(14.dp))
                accion()
            }
        }
    }
}
