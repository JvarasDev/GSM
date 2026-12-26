package com.example.gsm.ui.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.gsm.ui.theme.AppleLabelPrimary
import com.example.gsm.ui.theme.AppleLabelSecondary
import com.example.gsm.ui.theme.AppleSeparator
import com.example.gsm.ui.theme.GsmBlue
import com.example.gsm.ui.theme.GsmBlueTint
import com.example.gsm.ui.theme.GsmGreenBg
import com.example.gsm.ui.theme.GsmGreenText
import com.example.gsm.ui.theme.GsmRedBg
import com.example.gsm.ui.theme.GsmRedText
import kotlinx.coroutines.delay

/**
 * Háptica centralizada para mantener consistencia táctil estilo iOS en toda la app.
 */
object GsmHaptics {
    fun tap(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun exito(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun error(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    fun destructivo(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.LongPress)
}

/**
 * Microinteracción de escala táctil en compositor (GPU) sin alterar el layout.
 */
@Composable
fun Modifier.pressableScale(
    interactionSource: MutableInteractionSource,
    targetScale: Float = 0.97f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "pressableScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Traduce mensajes técnicos a español claro para el usuario final.
 */
fun mapearMensajeClaro(mensaje: String): String {
    val limpio = mensaje.trim()
    return when {
        limpio.contains("UnknownHost", ignoreCase = true) ||
            limpio.contains("Unable to resolve host", ignoreCase = true) ->
            "Sin conexión a internet. Tu cambio quedó guardado localmente."
        limpio.contains("PERMISSION_DENIED", ignoreCase = true) ->
            "No tienes permiso para realizar esta acción."
        limpio.contains("timeout", ignoreCase = true) ->
            "La conexión tardó demasiado. Intenta nuevamente."
        else -> limpio
    }
}

enum class GsmToastTipo { EXITO, ERROR, INFO }

data class GsmToastMensaje(
    val texto: String,
    val tipo: GsmToastTipo = GsmToastTipo.INFO,
    val accionEtiqueta: String? = null,
    val onAccion: (() -> Unit)? = null,
    val id: Long = System.currentTimeMillis()
)

/**
 * Pastilla flotante superior estilo Dynamic Island (animada en transform + opacity).
 */
@Composable
fun GsmToastHost(
    toast: GsmToastMensaje?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var ultimoToast by remember { mutableStateOf<GsmToastMensaje?>(null) }
    if (toast != null) ultimoToast = toast

    LaunchedEffect(toast?.id) {
        if (toast != null) {
            if (toast.tipo == GsmToastTipo.ERROR) GsmHaptics.error(haptic) else GsmHaptics.exito(haptic)
            delay(3200L)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(160)
            ) + fadeOut(tween(140))
        ) {
            val actual = ultimoToast ?: return@AnimatedVisibility
            val (icono, colorIcono, fondoIcono) = when (actual.tipo) {
                GsmToastTipo.EXITO -> Triple(Icons.Rounded.CheckCircle, GsmGreenText, GsmGreenBg)
                GsmToastTipo.ERROR -> Triple(Icons.Rounded.ErrorOutline, GsmRedText, GsmRedBg)
                GsmToastTipo.INFO -> Triple(Icons.Rounded.Info, GsmBlue, GsmBlueTint)
            }

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.98f),
                shadowElevation = 6.dp,
                border = BorderStroke(0.5.dp, AppleSeparator),
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .clickable(onClick = onDismiss)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = fondoIcono, modifier = Modifier.size(28.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icono,
                                contentDescription = null,
                                tint = colorIcono,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = mapearMensajeClaro(actual.texto),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AppleLabelPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!actual.accionEtiqueta.isNullOrBlank() && actual.onAccion != null) {
                        TextButton(
                            onClick = {
                                actual.onAccion.invoke()
                                onDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = actual.accionEtiqueta,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (actual.tipo == GsmToastTipo.ERROR) GsmRedText else GsmBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Diálogo modal unificado estilo Apple HIG (esquinas 22dp, icono superior y acciones apiladas).
 */
@Composable
fun GsmDialog(
    icono: ImageVector,
    colorIcono: Color,
    fondoIcono: Color,
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    textoCancelar: String = "Cancelar",
    esDestructivo: Boolean = false,
    sacudirIcono: Boolean = false,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit,
    contenidoExtra: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colorBoton = if (esDestructivo) GsmRedText else GsmBlue
    val haptic = LocalHapticFeedback.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = fondoIcono,
                    modifier = Modifier
                        .size(62.dp)
                        .shakeOnError(if (sacudirIcono) 1 else 0)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icono,
                            contentDescription = null,
                            tint = colorIcono,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppleLabelPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleLabelSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                contenidoExtra?.invoke(this)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (esDestructivo) GsmHaptics.destructivo(haptic) else GsmHaptics.exito(haptic)
                            onConfirmar()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colorBoton, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(textoConfirmar, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            text = textoCancelar,
                            style = MaterialTheme.typography.labelLarge,
                            color = AppleLabelSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Menú contextual unificado estilo Apple (14dp, filas con icono, check de selección y separadores finos).
 */
@Composable
fun GsmMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(14.dp),
        containerColor = Color.White,
        shadowElevation = 6.dp,
        border = BorderStroke(0.5.dp, AppleSeparator),
        content = content
    )
}

@Composable
fun GsmMenuItem(
    texto: String,
    icono: ImageVector,
    seleccionado: Boolean = false,
    esDestructivo: Boolean = false,
    colorIcono: Color = if (esDestructivo) GsmRedText else GsmBlue,
    onClick: () -> Unit
) {
    val colorTexto = if (esDestructivo) GsmRedText else AppleLabelPrimary
    DropdownMenuItem(
        text = {
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
                color = colorTexto
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colorIcono,
                modifier = Modifier.size(19.dp)
            )
        },
        trailingIcon = if (seleccionado) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = GsmBlue,
                    modifier = Modifier.size(17.dp)
                )
            }
        } else null,
        onClick = onClick
    )
}

/**
 * Botón con estado integrado (normal -> cargando) para evitar pantallas intermedias en acciones rápidas.
 */
@Composable
fun EstadoAccionBoton(
    texto: String,
    cargando: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colorFondo: Color = GsmBlue,
    icono: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = !cargando,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colorFondo, contentColor = Color.White),
        modifier = modifier
            .height(50.dp)
            .pressableScale(interactionSource)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            if (icono != null) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}
