package com.example.gsm.ui.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gsm.ui.theme.AppleGroupedBg
import com.example.gsm.ui.theme.AppleLabelPrimary
import com.example.gsm.ui.theme.AppleLabelSecondary
import com.example.gsm.ui.theme.GsmRedBg
import com.example.gsm.ui.theme.GsmRedText

/**
 * Diálogo modal unificado estilo Apple cuando un código QR no coincide con ningún ticket.
 */
@Composable
fun QrNoEncontradoDialog(
    codigoEscaneado: String,
    onReintentar: () -> Unit,
    onCerrar: () -> Unit
) {
    GsmDialog(
        icono = Icons.Rounded.SearchOff,
        colorIcono = GsmRedText,
        fondoIcono = GsmRedBg,
        titulo = "Ticket No Encontrado",
        mensaje = "El código QR leído no coincide con ninguna solicitud registrada en el sistema.",
        textoConfirmar = "Reintentar Escaneo",
        textoCancelar = "Cerrar",
        sacudirIcono = true,
        onConfirmar = onReintentar,
        onDismiss = onCerrar,
        contenidoExtra = {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AppleGroupedBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Código:",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppleLabelSecondary
                    )
                    Text(
                        text = codigoEscaneado.ifBlank { "Vacío / No legible" },
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = AppleLabelPrimary
                    )
                }
            }
        }
    )
}
