package com.example.gsm.ui.view.screens.usuario

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gsm.data.local.entity.NotificacionEntity
import com.example.gsm.data.model.EstadoSolicitud
import com.example.gsm.data.model.Solicitud
import com.example.gsm.data.model.Usuario
import com.example.gsm.ui.theme.GsmFill
import com.example.gsm.ui.theme.GsmLabelPrimary
import com.example.gsm.ui.theme.GsmLabelSecondary
import com.example.gsm.ui.theme.GsmLabelTertiary
import com.example.gsm.ui.theme.GsmBlue
import com.example.gsm.ui.theme.GsmBlueTint
import com.example.gsm.ui.theme.GsmOrangeBg
import com.example.gsm.ui.theme.GsmOrangeText
import com.example.gsm.ui.theme.GsmRedBg
import com.example.gsm.ui.theme.GsmRedText
import com.example.gsm.ui.view.components.GsmHaptics
import com.example.gsm.ui.view.components.pressableScale
import com.example.gsm.ui.view.screens.usuario.componentes.AlertRedBg
import com.example.gsm.ui.view.screens.usuario.componentes.AlertRedText
import com.example.gsm.ui.theme.GsmGroupedBg
import com.example.gsm.ui.view.screens.usuario.componentes.EstadoVacioCard
import com.example.gsm.ui.view.screens.usuario.componentes.SuccessGreenBg
import com.example.gsm.ui.view.screens.usuario.componentes.SuccessGreenText
import com.example.gsm.ui.view.screens.usuario.componentes.formatearEstado
import com.example.gsm.ui.viewmodel.SolicitudViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FiltroMensajes { TODAS, NO_LEIDAS, ESPERANDO_RESPUESTA, SIN_ASIGNAR }

private fun formatearTiempoRelativo(ts: Long): String {
    if (ts <= 0L) return ""
    val diffMin = ((System.currentTimeMillis() - ts) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1L -> "Ahora"
        diffMin < 60L -> "Hace ${diffMin} min"
        diffMin < 1440L -> "Hace ${diffMin / 60L} h"
        diffMin < 2880L -> "Ayer"
        else -> SimpleDateFormat("dd MMM", Locale.forLanguageTag("es-ES")).format(Date(ts))
    }
}

/**
 * Centro unificado de Mensajes y Alertas estilo limpio GSM:
 * - Pestaña `Chats`: conversaciones activas con badges reales de no leídos y vista previa.
 * - Pestaña `Alertas`: historial de notificaciones con "Leer todo" y deep link al ticket/chat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BandejaMensajesScreen(
    usuario: Usuario,
    solicitudVm: SolicitudViewModel,
    alIrAChat: (Int) -> Unit,
    alIrACrear: () -> Unit,
    alIrADetalle: ((Int) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var pestanaActiva by rememberSaveable { mutableIntStateOf(0) } // 0 = Chats, 1 = Alertas
    var textoFiltro by remember { mutableStateOf("") }
    var filtroRapido by remember { mutableStateOf(FiltroMensajes.TODAS) }

    val notificaciones = solicitudVm.notificaciones
    val totalNoLeidas = remember(notificaciones) { notificaciones.count { !it.leida } }
    val noLeidasPorTicket = remember(notificaciones) {
        notificaciones.filter { !it.leida && it.solicitudId > 0 }
            .groupingBy { it.solicitudId }
            .eachCount()
    }
    val ultimoAvisoPorTicket = remember(notificaciones) {
        notificaciones.filter { it.solicitudId > 0 }
            .groupBy { it.solicitudId }
            .mapValues { (_, list) -> list.maxByOrNull { it.fechaCreacion } }
    }

    val ticketsConversacion = remember(solicitudVm.listaSolicitudes, textoFiltro, filtroRapido, noLeidasPorTicket) {
        solicitudVm.solicitudesActivas
            .asSequence()
            .filter { sol ->
                when (filtroRapido) {
                    FiltroMensajes.TODAS -> true
                    FiltroMensajes.NO_LEIDAS -> (noLeidasPorTicket[sol.id] ?: 0) > 0
                    FiltroMensajes.ESPERANDO_RESPUESTA -> sol.estado == EstadoSolicitud.PENDIENTE_INFORMACION
                    FiltroMensajes.SIN_ASIGNAR -> sol.tecnicoId == null
                }
            }
            .filter { sol ->
                textoFiltro.isBlank() ||
                    sol.codigoSeguimiento.contains(textoFiltro, ignoreCase = true) ||
                    sol.titulo.contains(textoFiltro, ignoreCase = true)
            }
            .sortedByDescending { maxOf(it.fechaActualizacion, it.fechaCreacion) }
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GsmGroupedBg)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // 1. Cabecera Large Title limpio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Mensajes",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = GsmLabelPrimary
                )
                Text(
                    text = if (pestanaActiva == 0) "Conversaciones activas" else "Alertas y actividad",
                    style = MaterialTheme.typography.bodySmall,
                    color = GsmLabelSecondary
                )
            }

            AnimatedVisibility(visible = pestanaActiva == 1 && totalNoLeidas > 0, enter = fadeIn(), exit = fadeOut()) {
                TextButton(
                    onClick = {
                        GsmHaptics.exito(haptic)
                        solicitudVm.marcarTodasNotificacionesLeidas(usuario.id)
                    }
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = GsmBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Leer todo", color = GsmBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Control segmentado: Chats | Alertas
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = GsmFill,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(
                    Triple(0, "Chats", ticketsConversacion.size),
                    Triple(1, "Alertas", totalNoLeidas)
                ).forEach { (idx, titulo, conteo) ->
                    val seleccionado = pestanaActiva == idx
                    Surface(
                        onClick = {
                            pestanaActiva = idx
                            GsmHaptics.tap(haptic)
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (seleccionado) Color.White else Color.Transparent,
                        shadowElevation = if (seleccionado) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = titulo,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (seleccionado) GsmBlue else GsmLabelSecondary
                            )
                            if (conteo > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (idx == 1) GsmBlue else GsmBlueTint
                                ) {
                                    Text(
                                        text = if (conteo > 99) "99+" else "$conteo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (idx == 1) Color.White else GsmBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pestanaActiva == 0) {
            // Buscador cápsula de búsqueda
            TextField(
                value = textoFiltro,
                onValueChange = { textoFiltro = it },
                placeholder = {
                    Text("Buscar conversación o código...", style = MaterialTheme.typography.bodyMedium, color = GsmLabelSecondary)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = GsmLabelSecondary, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (textoFiltro.isNotEmpty()) {
                        IconButton(onClick = { textoFiltro = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = GsmLabelSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = GsmFill,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Chips rápidos
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    FiltroMensajes.TODAS to "Todas",
                    FiltroMensajes.NO_LEIDAS to "No leídas",
                    FiltroMensajes.ESPERANDO_RESPUESTA to "Esperando respuesta",
                    FiltroMensajes.SIN_ASIGNAR to "Sin asignar"
                ).forEach { (tipo, etiqueta) ->
                    val activo = filtroRapido == tipo
                    Surface(
                        onClick = {
                            filtroRapido = if (activo && tipo != FiltroMensajes.TODAS) FiltroMensajes.TODAS else tipo
                            GsmHaptics.tap(haptic)
                        },
                        shape = CircleShape,
                        color = if (activo) GsmBlue else Color.White
                    ) {
                        Text(
                            text = etiqueta,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activo) Color.White else GsmLabelPrimary,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (ticketsConversacion.isEmpty()) {
                EstadoVacioCard(
                    icono = Icons.Rounded.Forum,
                    titulo = "Sin conversaciones",
                    subtitulo = if (textoFiltro.isNotEmpty() || filtroRapido != FiltroMensajes.TODAS) {
                        "No hay chats que coincidan con el filtro seleccionado."
                    } else {
                        "Cuando abras un ticket o soporte te responda, aparecerá aquí."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Button(
                        onClick = alIrACrear,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GsmBlue)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Crear ticket", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = solicitudVm.cargando,
                    onRefresh = { solicitudVm.cargarSolicitudes(usuario) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = ticketsConversacion, key = { it.id }) { ticket ->
                            TarjetaConversacionItem(
                                ticket = ticket,
                                noLeidas = noLeidasPorTicket[ticket.id] ?: 0,
                                previewTexto = ultimoAvisoPorTicket[ticket.id]?.mensaje?.takeIf { it.isNotBlank() }
                                    ?: ticket.descripcion,
                                alHacerClic = { alIrAChat(ticket.id) }
                            )
                        }
                    }
                }
            }
        } else {
            // PESTAÑA 1: CENTRO DE NOTIFICACIONES REAL
            if (notificaciones.isEmpty()) {
                EstadoVacioCard(
                    icono = Icons.Rounded.NotificationsNone,
                    titulo = "Todo al día",
                    subtitulo = "No tienes alertas ni notificaciones pendientes por revisar.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(items = notificaciones, key = { it.id }) { notif ->
                        TarjetaNotificacionItem(
                            notificacion = notif,
                            onClick = {
                                if (!notif.leida) solicitudVm.marcarNotificacionLeida(notif.id)
                                if (notif.solicitudId > 0) {
                                    val esChat = notif.tipoEvento.contains("CHAT", ignoreCase = true) ||
                                        notif.tipoEvento.contains("MENSAJE", ignoreCase = true)
                                    if (esChat || alIrADetalle == null) {
                                        alIrAChat(notif.solicitudId)
                                    } else {
                                        alIrADetalle(notif.solicitudId)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaConversacionItem(
    ticket: Solicitud,
    noLeidas: Int,
    previewTexto: String,
    alHacerClic: () -> Unit
) {
    val estadoTexto = formatearEstado(ticket.estado)
    val (colorEstado, fondoEstado) = when (ticket.estado) {
        EstadoSolicitud.RECIBIDA -> Pair(GsmBlue, GsmBlueTint)
        EstadoSolicitud.EN_REVISION, EstadoSolicitud.PENDIENTE_INFORMACION -> Pair(GsmOrangeText, GsmOrangeBg)
        EstadoSolicitud.ASIGNADA -> Pair(Color(0xFF7A5AF8), Color(0xFFF4F3FF))
        EstadoSolicitud.EN_PROCESO, EstadoSolicitud.RESUELTA -> Pair(SuccessGreenText, SuccessGreenBg)
        EstadoSolicitud.CERRADA -> Pair(GsmLabelSecondary, GsmFill)
        EstadoSolicitud.CANCELADA -> Pair(AlertRedText, AlertRedBg)
    }
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = alHacerClic,
        interactionSource = interaction,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 0.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(interaction)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                Surface(
                    shape = CircleShape,
                    color = GsmBlueTint,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = GsmBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colorEstado,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier
                        .size(13.dp)
                        .align(Alignment.BottomEnd)
                ) {}
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ticket.codigoSeguimiento,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = GsmBlue
                    )
                    Text(
                        text = formatearTiempoRelativo(maxOf(ticket.fechaActualizacion, ticket.fechaCreacion)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (noLeidas > 0) GsmBlue else GsmLabelSecondary,
                        fontWeight = if (noLeidas > 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Text(
                    text = ticket.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (noLeidas > 0) FontWeight.Bold else FontWeight.SemiBold,
                    color = GsmLabelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = previewTexto,
                        style = MaterialTheme.typography.bodySmall,
                        color = GsmLabelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (noLeidas > 0) {
                        Surface(color = GsmBlue, shape = CircleShape) {
                            Text(
                                text = if (noLeidas > 99) "99+" else "$noLeidas",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Surface(color = fondoEstado, shape = CircleShape) {
                            Text(
                                text = estadoTexto,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorEstado,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Abrir chat",
                tint = GsmLabelTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TarjetaNotificacionItem(
    notificacion: NotificacionEntity,
    onClick: () -> Unit
) {
    val tipo = notificacion.tipoEvento.uppercase()
    val (icono, colorIcono, fondoIcono) = when {
        tipo.contains("CHAT") || tipo.contains("MENSAJE") -> Triple(Icons.Rounded.ChatBubble, GsmBlue, GsmBlueTint)
        tipo.contains("SLA") || tipo.contains("ATRAS") -> Triple(Icons.Rounded.Schedule, GsmRedText, GsmRedBg)
        tipo.contains("ASIGN") -> Triple(Icons.Rounded.PersonAdd, GsmOrangeText, GsmOrangeBg)
        else -> Triple(Icons.Rounded.NotificationsActive, SuccessGreenText, SuccessGreenBg)
    }
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        color = if (notificacion.leida) Color.White else GsmBlueTint.copy(alpha = 0.45f),
        shadowElevation = 0.4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(interaction)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = fondoIcono, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(20.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notificacion.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (notificacion.leida) FontWeight.Medium else FontWeight.Bold,
                        color = GsmLabelPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatearTiempoRelativo(notificacion.fechaCreacion),
                        style = MaterialTheme.typography.labelSmall,
                        color = GsmLabelSecondary
                    )
                }
                Text(
                    text = notificacion.mensaje,
                    style = MaterialTheme.typography.bodySmall,
                    color = GsmLabelSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!notificacion.leida) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .background(GsmBlue, CircleShape)
                )
            }
        }
    }
}
