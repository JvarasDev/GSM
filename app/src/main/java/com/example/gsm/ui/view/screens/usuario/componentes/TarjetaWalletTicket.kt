package com.example.gsm.ui.view.screens.usuario.componentes

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.PlanSoporte
import com.example.gsm.data.model.PrioridadSolicitud
import com.example.gsm.data.model.Solicitud
import com.example.gsm.ui.theme.AppleGroupedBg
import com.example.gsm.ui.theme.AppleLabelPrimary
import com.example.gsm.ui.theme.AppleLabelSecondary
import com.example.gsm.ui.theme.AppleSeparator
import com.example.gsm.ui.theme.GsmBlue
import com.example.gsm.ui.theme.GsmBlueTint
import com.example.gsm.ui.view.components.GsmHaptics
import com.example.gsm.ui.view.components.formatearFechaHora
import com.example.gsm.ui.view.components.pressableScale
import com.example.gsm.util.QrCodeUtil
import kotlinx.coroutines.delay

/**
 * Forma geométrica con troquelado semicircular real en los costados (estilo Apple Wallet / boarding pass).
 */
private class TicketPassShape(
    private val cornerRadiusDp: Float = 22f,
    private val notchRadiusDp: Float = 9f,
    private val notchYFraction: Float = 0.5f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val corner = cornerRadiusDp * density.density
        val notch = notchRadiusDp * density.density
        val notchY = size.height * notchYFraction

        val body = Path().apply {
            addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(corner, corner)))
        }
        val cutouts = Path().apply {
            addOval(Rect(center = Offset(0f, notchY), radius = notch))
            addOval(Rect(center = Offset(size.width, notchY), radius = notch))
        }
        val finalPath = Path().apply { op(body, cutouts, PathOperation.Difference) }
        return Outline.Generic(finalPath)
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Pase de Servicio Digital estilo Apple Wallet:
 * - Recorte semicircular real, tipografía limpia y grilla 2x2 con `referencia` visible.
 * - QR redondeado con sello GSM y auto-brillo temporal al 100% mientras se presenta.
 * - Toque en el código para copiarlo al portapapeles con confirmación visual y háptica.
 */
@Composable
fun TarjetaWalletTicket(
    solicitud: Solicitud,
    alVerDetalle: () -> Unit,
    inicialAbierto: Boolean = false,
    abiertoExterno: Boolean? = null,
    onToggleAbierto: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var abiertoLocal by remember(solicitud.id) { mutableStateOf(inicialAbierto) }
    val abierto = abiertoExterno ?: abiertoLocal
    var copiadoReciente by remember { mutableStateOf(false) }

    val toggle = {
        GsmHaptics.tap(haptic)
        if (onToggleAbierto != null) onToggleAbierto() else abiertoLocal = !abiertoLocal
    }

    LaunchedEffect(copiadoReciente) {
        if (copiadoReciente) {
            delay(1800L)
            copiadoReciente = false
        }
    }

    // Auto-brillo temporal estilo Apple Wallet al mostrar el QR en pantalla
    DisposableEffect(abierto) {
        val window = context.findActivity()?.window
        val brilloAnterior = window?.attributes?.screenBrightness
        if (abierto && window != null) {
            window.attributes = window.attributes.apply { screenBrightness = 1.0f }
        }
        onDispose {
            if (abierto && window != null && brilloAnterior != null) {
                window.attributes = window.attributes.apply { screenBrightness = brilloAnterior }
            }
        }
    }

    val qrBitmap = remember(solicitud.codigoSeguimiento, abierto) {
        if (abierto) QrCodeUtil.generarQrBitmap(solicitud.codigoSeguimiento, 520, 520) else null
    }

    val ahora = System.currentTimeMillis()
    val estaCerrada = solicitud.estado == EstadoSolicitud.RESUELTA ||
        solicitud.estado == EstadoSolicitud.CERRADA ||
        solicitud.estado == EstadoSolicitud.CANCELADA
    val estaAtrasada = solicitud.fechaLimite != null && solicitud.fechaLimite < ahora && !estaCerrada

    val (tierPlan, tierColor, slaTexto) = when (solicitud.prioridad) {
        PrioridadSolicitud.URGENTE -> Triple(PlanSoporte.MAX, Color(0xFF34C759), "6h SLA")
        PrioridadSolicitud.ALTA -> Triple(PlanSoporte.PRO, Color(0xFFFF9500), "24h SLA")
        PrioridadSolicitud.MEDIA -> Triple(PlanSoporte.PRO, GsmBlue, "72h SLA")
        PrioridadSolicitud.BAJA -> Triple(PlanSoporte.PLUS, AppleLabelSecondary, "7d SLA")
    }

    val (fondoEstado, textoEstado) = when (solicitud.estado) {
        EstadoSolicitud.CERRADA, EstadoSolicitud.RESUELTA -> Pair(SuccessGreenBg, SuccessGreenText)
        EstadoSolicitud.CANCELADA -> Pair(AlertRedBg, AlertRedText)
        EstadoSolicitud.PENDIENTE_INFORMACION -> Pair(InternalNoteBg, InternalNoteText)
        else -> Pair(GsmBlueTint, GsmBlue)
    }

    val shapePase = remember(abierto) {
        TicketPassShape(
            cornerRadiusDp = 22f,
            notchRadiusDp = 9f,
            notchYFraction = if (abierto) 0.43f else 0.66f
        )
    }

    Surface(
        shape = shapePase,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. CABECERA SOBRIA ESTILO APPLE WALLET
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111827))
                    .padding(horizontal = 18.dp, vertical = 13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = GsmBlue,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = "GSM PASS",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = tierColor.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "${tierPlan.nombre} · $slaTexto",
                            style = MaterialTheme.typography.labelSmall,
                            color = tierColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 2. CUERPO LIMPIO CON GRILLA 2x2 ESTILO BOARDING PASS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Código GSM", solicitud.codigoSeguimiento))
                            copiadoReciente = true
                            GsmHaptics.exito(haptic)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (copiadoReciente) SuccessGreenBg else AppleGroupedBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (copiadoReciente) "Copiado" else solicitud.codigoSeguimiento,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (copiadoReciente) SuccessGreenText else AppleLabelPrimary
                            )
                            Icon(
                                imageVector = if (copiadoReciente) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar código",
                                tint = if (copiadoReciente) SuccessGreenText else AppleLabelSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    BadgePill(
                        texto = formatearEstado(solicitud.estado),
                        colorFondo = fondoEstado,
                        colorTexto = textoEstado
                    )
                }

                Text(
                    text = solicitud.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppleLabelPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Grilla 2x2: Referencia, Categoría, Responsable, Emisión/SLA
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CampoPaseWallet(
                        etiqueta = "REFERENCIA",
                        valor = solicitud.referencia?.takeIf { it.isNotBlank() } ?: "Sin referencia",
                        colorValor = if (!solicitud.referencia.isNullOrBlank()) GsmBlue else AppleLabelSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    CampoPaseWallet(
                        etiqueta = "CATEGORÍA",
                        valor = solicitud.categoria.descripcion,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CampoPaseWallet(
                        etiqueta = "RESPONSABLE",
                        valor = if (solicitud.tecnicoId != null) "Técnico #${solicitud.tecnicoId}" else "Por asignar",
                        modifier = Modifier.weight(1f)
                    )
                    CampoPaseWallet(
                        etiqueta = if (estaAtrasada) "ESTADO SLA" else "EMISIÓN",
                        valor = if (estaAtrasada) "Plazo vencido" else formatearFechaHora(solicitud.fechaCreacion),
                        colorValor = if (estaAtrasada) AlertRedText else AppleLabelPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. LÍNEA PERFORADA LIMPIA (dentro de las muescas reales)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(1.dp)
            ) {
                drawLine(
                    color = AppleSeparator,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            // 4. SECCIÓN QR PLEGABLE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!abierto) {
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = toggle,
                        interactionSource = interaction,
                        shape = RoundedCornerShape(14.dp),
                        color = AppleGroupedBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressableScale(interaction)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = GsmBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Mostrar código QR",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppleLabelPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Desplegar QR",
                                tint = AppleLabelSecondary
                            )
                        }
                    }
                } else {
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            shadowElevation = 1.dp,
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, AppleSeparator),
                            modifier = Modifier
                                .clickable(onClick = toggle)
                                .padding(2.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Pase QR ${solicitud.codigoSeguimiento}",
                                modifier = Modifier
                                    .size(204.dp)
                                    .padding(10.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = AppleLabelSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Brillo máximo activo para lectura rápida",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppleLabelSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val mensajeTexto = "Pase de Servicio GSM\n" +
                                    "Código: ${solicitud.codigoSeguimiento}\n" +
                                    "Asunto: ${solicitud.titulo}\n" +
                                    (solicitud.referencia?.takeIf { it.isNotBlank() }?.let { "Referencia: $it\n" } ?: "") +
                                    "Estado: ${formatearEstado(solicitud.estado)}\n" +
                                    "https://gsm-web-delta.vercel.app/tickets/${solicitud.codigoSeguimiento}"

                                QrCodeUtil.compartirQrConTexto(
                                    context = context,
                                    codigo = solicitud.codigoSeguimiento,
                                    texto = mensajeTexto,
                                    tituloChooser = "Compartir Pase GSM",
                                    tituloTicket = solicitud.titulo,
                                    referenciaTicket = solicitud.referencia
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = alVerDetalle,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GsmBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Ver Ticket", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    TextButton(
                        onClick = toggle,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = AppleLabelSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ocultar QR", style = MaterialTheme.typography.labelSmall, color = AppleLabelSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoPaseWallet(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    colorValor: Color = AppleLabelPrimary
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppleLabelSecondary,
            letterSpacing = 0.5.sp
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = colorValor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
