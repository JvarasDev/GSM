package com.example.gsm.ui.view.screens.usuario

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.gsm.data.model.CategoriaSolicitud
import com.example.gsm.data.model.PlanSoporte
import com.example.gsm.data.model.RolUsuario
import com.example.gsm.data.model.Usuario
import com.example.gsm.ui.theme.GsmGroupedBg
import com.example.gsm.ui.theme.GsmLabelPrimary
import com.example.gsm.ui.theme.GsmLabelSecondary
import com.example.gsm.ui.theme.GsmSeparator
import com.example.gsm.ui.theme.GsmSurface
import com.example.gsm.ui.theme.GsmAmberBg
import com.example.gsm.ui.theme.GsmAmberText
import com.example.gsm.ui.theme.GsmBlue
import com.example.gsm.ui.theme.GsmBlueTint
import com.example.gsm.ui.theme.GsmRedText
import com.example.gsm.ui.view.components.DatosEvidenciaVisualizar
import com.example.gsm.ui.view.components.EncabezadoPantalla
import com.example.gsm.ui.view.components.GsmDialog
import com.example.gsm.ui.view.components.GsmHaptics
import com.example.gsm.ui.view.components.GsmMenu
import com.example.gsm.ui.view.components.GsmMenuItem
import com.example.gsm.ui.view.components.GsmToastHost
import com.example.gsm.ui.view.components.GsmToastMensaje
import com.example.gsm.ui.view.components.GsmToastTipo
import com.example.gsm.ui.view.components.PantallaExitoCompleta
import com.example.gsm.ui.view.components.VisorEvidenciaModal
import com.example.gsm.ui.view.components.pressableScale
import com.example.gsm.ui.view.components.shakeOnError
import com.example.gsm.ui.view.screens.usuario.componentes.SeccionTitulo
import com.example.gsm.ui.viewmodel.SolicitudViewModel
import com.example.gsm.util.ArchivoAdjunto
import com.example.gsm.util.FileUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private const val MAX_EVIDENCIAS_TICKET = 5
private const val MAX_TITULO_CHARS = 80
private const val MAX_DESCRIPCION_CHARS = 1000
private const val MAX_REFERENCIA_CHARS = 120
private const val PREFS_BORRADOR_TICKET = "gsm_ticket_draft"

private data class PlantillaTicket(
    val etiqueta: String,
    val icono: ImageVector,
    val categoria: CategoriaSolicitud,
    val tituloSugerido: String,
    val descripcionGuia: String
)

private val PLANTILLAS_RAPIDAS = listOf(
    PlantillaTicket(
        etiqueta = "Error web",
        icono = Icons.Rounded.Language,
        categoria = CategoriaSolicitud.INCIDENTE_TECNICO,
        tituloSugerido = "Error al acceder al sitio web",
        descripcionGuia = "URL afectada:\nMensaje de error:\nDesde cuándo ocurre:"
    ),
    PlantillaTicket(
        etiqueta = "Correo",
        icono = Icons.Rounded.MailOutline,
        categoria = CategoriaSolicitud.SOPORTE_CORREO,
        tituloSugerido = "Problema con correo corporativo",
        descripcionGuia = "Casilla afectada:\nQué ocurre (envío/recepción/acceso):\nMensaje de rebote (si existe):"
    ),
    PlantillaTicket(
        etiqueta = "Acceso",
        icono = Icons.Rounded.Key,
        categoria = CategoriaSolicitud.ACCESO_CONFIGURACION,
        tituloSugerido = "Solicitud de acceso o permisos",
        descripcionGuia = "Sistema o plataforma:\nUsuario / correo:\nPermiso requerido:"
    )
)

private fun iconoCategoria(categoria: CategoriaSolicitud): ImageVector = when (categoria) {
    CategoriaSolicitud.DESARROLLO_WEB -> Icons.Rounded.Code
    CategoriaSolicitud.MANTENIMIENTO_WEB -> Icons.Rounded.Build
    CategoriaSolicitud.INCIDENTE_TECNICO -> Icons.Rounded.ReportProblem
    CategoriaSolicitud.HOSTING -> Icons.Rounded.Dns
    CategoriaSolicitud.SOPORTE_CORREO -> Icons.Rounded.MailOutline
    CategoriaSolicitud.MARKETING_DIGITAL -> Icons.Rounded.Campaign
    CategoriaSolicitud.SOLICITUD_CAMBIO -> Icons.Rounded.Tune
    CategoriaSolicitud.CONSULTA -> Icons.AutoMirrored.Rounded.HelpOutline
    CategoriaSolicitud.ACCESO_CONFIGURACION -> Icons.Rounded.Key
    CategoriaSolicitud.OTRO -> Icons.Rounded.Category
}

@Composable
private fun campoTextoColores() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = GsmSurface,
    unfocusedContainerColor = GsmGroupedBg.copy(alpha = 0.55f),
    focusedBorderColor = GsmBlue,
    unfocusedBorderColor = GsmSeparator,
    focusedLabelColor = GsmBlue,
    unfocusedLabelColor = GsmLabelSecondary,
    errorBorderColor = GsmRedText,
    errorLabelColor = GsmRedText
)

private fun claveBorrador(usuarioId: Int, campo: String) = "u${usuarioId}_$campo"

private fun guardarBorradorLocal(
    context: Context,
    usuarioId: Int,
    titulo: String,
    descripcion: String,
    referencia: String,
    categoria: CategoriaSolicitud,
    servicio: String,
    activo: String
) {
    context.getSharedPreferences(PREFS_BORRADOR_TICKET, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(claveBorrador(usuarioId, "activo_flag"), true)
        .putString(claveBorrador(usuarioId, "titulo"), titulo)
        .putString(claveBorrador(usuarioId, "descripcion"), descripcion)
        .putString(claveBorrador(usuarioId, "referencia"), referencia)
        .putString(claveBorrador(usuarioId, "categoria"), categoria.name)
        .putString(claveBorrador(usuarioId, "servicio"), servicio)
        .putString(claveBorrador(usuarioId, "activo"), activo)
        .apply()
}

private fun limpiarBorradorLocal(context: Context, usuarioId: Int) {
    context.getSharedPreferences(PREFS_BORRADOR_TICKET, Context.MODE_PRIVATE)
        .edit()
        .remove(claveBorrador(usuarioId, "activo_flag"))
        .remove(claveBorrador(usuarioId, "titulo"))
        .remove(claveBorrador(usuarioId, "descripcion"))
        .remove(claveBorrador(usuarioId, "referencia"))
        .remove(claveBorrador(usuarioId, "categoria"))
        .remove(claveBorrador(usuarioId, "servicio"))
        .remove(claveBorrador(usuarioId, "activo"))
        .apply()
}

/**
 * Pantalla para Crear Nueva Solicitud con estética GSM:
 * - Persistencia ante rotación (`rememberSaveable`) y borrador local recuperable.
 * - Plantillas rápidas, selector de categoría unificado (`GsmMenu`) y SLA estimado.
 * - Validación animada por campo, miniaturas asíncronas fuera del hilo principal y toast flotante.
 */
@Composable
fun CrearSolicitudScreen(
    cliente: Usuario,
    solicitudVm: SolicitudViewModel,
    alVolver: () -> Unit,
    alIrAPlanes: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    val descripcionFocus = remember { FocusRequester() }
    val referenciaFocus = remember { FocusRequester() }

    val planActual = remember(cliente.plan) { PlanSoporte.obtenerPorId(cliente.plan) }
    val sinCuota = cliente.rol == RolUsuario.CLIENTE && cliente.ticketsDisponibles <= 0

    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var referencia by rememberSaveable { mutableStateOf("") }
    var categoriaName by rememberSaveable { mutableStateOf(CategoriaSolicitud.INCIDENTE_TECNICO.name) }
    var servicio by rememberSaveable { mutableStateOf("") }
    var activo by rememberSaveable { mutableStateOf("") }
    var contextoExpandido by rememberSaveable { mutableStateOf(false) }
    var borradorRestaurado by rememberSaveable { mutableStateOf(false) }
    var intentoEnvio by rememberSaveable { mutableStateOf(false) }

    val categoriaSeleccionada = remember(categoriaName) {
        CategoriaSolicitud.entries.firstOrNull { it.name == categoriaName }
            ?: CategoriaSolicitud.INCIDENTE_TECNICO
    }

    var menuCategoriaAbierto by remember { mutableStateOf(false) }
    var shakeTitulo by remember { mutableIntStateOf(0) }
    var shakeDescripcion by remember { mutableIntStateOf(0) }
    var shakeReferencia by remember { mutableIntStateOf(0) }
    var yCard by remember { mutableIntStateOf(0) }
    var yTitulo by remember { mutableIntStateOf(0) }
    var yDescripcion by remember { mutableIntStateOf(0) }
    var yReferencia by remember { mutableIntStateOf(0) }

    var mostrarExitoCreacion by remember { mutableStateOf(false) }
    var codigoCreado by remember { mutableStateOf<String?>(null) }
    var mostrarConfirmarSalida by remember { mutableStateOf(false) }
    var toastLocal by remember { mutableStateOf<GsmToastMensaje?>(null) }
    var procesandoArchivos by remember { mutableStateOf(false) }

    // Lista de múltiples evidencias; se evita duplicar por uriString
    var archivosSeleccionados by remember { mutableStateOf<List<ArchivoAdjunto>>(emptyList()) }
    var evidenciaAVisualizar by remember { mutableStateOf<ArchivoAdjunto?>(null) }

    // Se persiste la ruta con rememberSaveable por si Android destruye la Activity al volver de la cámara
    var rutaFotoCamara by rememberSaveable { mutableStateOf<String?>(null) }

    fun mostrarToast(texto: String, tipo: GsmToastTipo = GsmToastTipo.INFO) {
        toastLocal = GsmToastMensaje(texto = texto, tipo = tipo)
    }

    // Restaura el borrador local una sola vez al abrir la pantalla con campos vacíos
    LaunchedEffect(cliente.id) {
        val prefs = context.getSharedPreferences(PREFS_BORRADOR_TICKET, Context.MODE_PRIVATE)
        val hayBorrador = prefs.getBoolean(claveBorrador(cliente.id, "activo_flag"), false)
        if (hayBorrador && titulo.isBlank() && descripcion.isBlank() && referencia.isBlank()) {
            titulo = prefs.getString(claveBorrador(cliente.id, "titulo"), "").orEmpty()
            descripcion = prefs.getString(claveBorrador(cliente.id, "descripcion"), "").orEmpty()
            referencia = prefs.getString(claveBorrador(cliente.id, "referencia"), "").orEmpty()
            categoriaName = prefs.getString(claveBorrador(cliente.id, "categoria"), CategoriaSolicitud.INCIDENTE_TECNICO.name)
                ?: CategoriaSolicitud.INCIDENTE_TECNICO.name
            servicio = prefs.getString(claveBorrador(cliente.id, "servicio"), "").orEmpty()
            activo = prefs.getString(claveBorrador(cliente.id, "activo"), "").orEmpty()
            if (servicio.isNotBlank() || activo.isNotBlank()) contextoExpandido = true
            borradorRestaurado = true
        }
    }

    // Reenvía errores del ViewModel al toast flotante unificado en lugar del banner azul al final
    val mensajeVm = solicitudVm.mensaje
    LaunchedEffect(mensajeVm) {
        if (!mensajeVm.isNullOrBlank() && !mostrarExitoCreacion) {
            val esError = !mensajeVm.startsWith("Creada con código", ignoreCase = true)
            if (esError) {
                mostrarToast(mensajeVm, GsmToastTipo.ERROR)
                solicitudVm.limpiarMensaje()
            }
        }
    }

    LaunchedEffect(mostrarExitoCreacion) {
        if (mostrarExitoCreacion) {
            delay(1150)
            solicitudVm.limpiarMensaje()
            alVolver()
        }
    }

    val tieneCambiosSinGuardar =
        titulo.isNotBlank() ||
            descripcion.isNotBlank() ||
            referencia.isNotBlank() ||
            servicio.isNotBlank() ||
            activo.isNotBlank() ||
            archivosSeleccionados.isNotEmpty()

    fun solicitarSalida() {
        if (tieneCambiosSinGuardar && !mostrarExitoCreacion) {
            mostrarConfirmarSalida = true
        } else {
            solicitudVm.limpiarMensaje()
            alVolver()
        }
    }

    BackHandler(enabled = tieneCambiosSinGuardar && !mostrarExitoCreacion) {
        mostrarConfirmarSalida = true
    }

    fun agregarAdjuntos(nuevos: List<ArchivoAdjunto>) {
        if (nuevos.isEmpty()) return
        val combinados = (archivosSeleccionados + nuevos)
            .distinctBy { it.uriString }
            .take(MAX_EVIDENCIAS_TICKET)
        if (archivosSeleccionados.size + nuevos.size > MAX_EVIDENCIAS_TICKET) {
            mostrarToast("Máximo $MAX_EVIDENCIAS_TICKET evidencias por ticket", GsmToastTipo.INFO)
        }
        archivosSeleccionados = combinados
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        val ruta = rutaFotoCamara
        if (exito && ruta != null) {
            val file = File(ruta)
            if (file.exists() && file.length() > 0L) {
                agregarAdjuntos(
                    listOf(
                        ArchivoAdjunto(
                            nombre = file.name,
                            tipoMime = "image/jpeg",
                            tamanoBytes = file.length(),
                            uriString = Uri.fromFile(file).toString()
                        )
                    )
                )
            }
        }
        rutaFotoCamara = null
    }

    fun ejecutarCapturaCamara() {
        try {
            val (photoFile, uri) = FileUtil.crearArchivoFotoTemporal(context, "EVIDENCIA")
            rutaFotoCamara = photoFile.absolutePath
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Log.e("CrearSolicitudScreen", "Error abriendo cámara: ${e.message}", e)
            mostrarToast("No se pudo abrir la cámara", GsmToastTipo.ERROR)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) ejecutarCapturaCamara()
        else mostrarToast("Se requiere permiso de cámara para capturar fotos", GsmToastTipo.ERROR)
    }

    fun tomarFotoConCamara() {
        val permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permiso == PackageManager.PERMISSION_GRANTED) ejecutarCapturaCamara()
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Procesamiento fuera del hilo principal para evitar bloqueos con varias imágenes pesadas
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                procesandoArchivos = true
                val adjuntos = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        runCatching { FileUtil.obtenerDatosDeUri(context, uri) }.getOrNull()
                    }
                }
                procesandoArchivos = false
                if (adjuntos.isNotEmpty()) {
                    agregarAdjuntos(adjuntos)
                } else {
                    mostrarToast("No se pudieron cargar los archivos seleccionados", GsmToastTipo.ERROR)
                }
            }
        }
    }

    val tituloInvalido = intentoEnvio && titulo.isBlank()
    val descripcionInvalida = intentoEnvio && descripcion.isBlank()
    val referenciaInvalida = intentoEnvio && referencia.isBlank()
    val camposValidos = titulo.isNotBlank() && descripcion.isNotBlank() && referencia.isNotBlank()

    fun guardarBorradorYSalir() {
        if (!tieneCambiosSinGuardar) {
            mostrarToast("Escribe algo antes de guardar un borrador", GsmToastTipo.INFO)
            return
        }
        guardarBorradorLocal(
            context = context,
            usuarioId = cliente.id,
            titulo = titulo,
            descripcion = descripcion,
            referencia = referencia,
            categoria = categoriaSeleccionada,
            servicio = servicio,
            activo = activo
        )
        GsmHaptics.exito(haptic)
        solicitudVm.limpiarMensaje()
        alVolver()
    }

    fun procesarEnvio() {
        val primera = archivosSeleccionados.firstOrNull()
        solicitudVm.crearSolicitud(
            titulo = titulo,
            descripcion = descripcion,
            categoria = categoriaSeleccionada,
            cliente = cliente,
            servicio = servicio.ifBlank { null },
            activo = activo.ifBlank { null },
            referencia = referencia.ifBlank { null },
            nombreEvidencia = primera?.nombre,
            tipoEvidencia = primera?.tipoMime,
            tamanoEvidencia = primera?.tamanoBytes,
            uriEvidencia = primera?.uriString,
            evidencias = archivosSeleccionados,
            esBorrador = false,
            alCrearConCodigo = { codigo ->
                codigoCreado = codigo
                limpiarBorradorLocal(context, cliente.id)
                mostrarExitoCreacion = true
            }
        )
    }

    fun validarYEnviar() {
        focusManager.clearFocus()
        if (sinCuota) {
            mostrarToast("Sin tickets disponibles en tu plan actual", GsmToastTipo.ERROR)
            return
        }
        if (camposValidos) {
            procesarEnvio()
            return
        }
        intentoEnvio = true
        when {
            titulo.isBlank() -> {
                shakeTitulo++
                coroutineScope.launch { scrollState.animateScrollTo((yCard + yTitulo).coerceAtLeast(0)) }
            }
            descripcion.isBlank() -> {
                shakeDescripcion++
                coroutineScope.launch { scrollState.animateScrollTo((yCard + yDescripcion).coerceAtLeast(0)) }
            }
            else -> {
                shakeReferencia++
                coroutineScope.launch { scrollState.animateScrollTo((yCard + yReferencia).coerceAtLeast(0)) }
            }
        }
    }

    val rotacionChevron by animateFloatAsState(
        targetValue = if (contextoExpandido) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "chevronContexto"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(GsmGroupedBg)
        ) {
            // Contenido desplazable; el footer de acciones queda fijo abajo
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                EncabezadoPantalla(
                    titulo = "Nuevo Ticket",
                    textoBotonDerecho = "Cancelar",
                    alHacerClicDerecho = ::solicitarSalida
                )

                // Subtítulo compacto con organización, SLA estimado y cuota
                val resumenSolicitante = buildString {
                    append(cliente.nombre)
                    if (!cliente.empresa.isNullOrBlank()) append(" · ${cliente.empresa}")
                    if (cliente.rol == RolUsuario.CLIENTE) {
                        append(" · Plan ${planActual.nombre} (SLA ${planActual.slaRespuesta})")
                    } else {
                        append(" · SLA según prioridad (6h–168h)")
                    }
                }
                Text(
                    text = resumenSolicitante,
                    style = MaterialTheme.typography.bodySmall,
                    color = GsmLabelSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 10.dp)
                )

                // Aviso proactivo cuando la cuota del cliente llegó a 0
                if (sinCuota) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GsmAmberBg,
                        border = BorderStroke(0.5.dp, GsmAmberText.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = GsmAmberText,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sin tickets disponibles",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = GsmAmberText
                                )
                                Text(
                                    text = "Renueva o mejora tu plan para enviar nuevas solicitudes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GsmLabelPrimary
                                )
                            }
                            TextButton(onClick = alIrAPlanes) {
                                Text("Ver planes", color = GsmBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (cliente.rol == RolUsuario.CLIENTE) {
                    Surface(
                        shape = CircleShape,
                        color = GsmBlueTint,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = GsmBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${cliente.ticketsDisponibles} disponibles · Respuesta estimada ${planActual.slaRespuesta}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = GsmBlue
                            )
                        }
                    }
                }

                // Aviso discreto cuando se restauró un borrador guardado localmente
                AnimatedVisibility(visible = borradorRestaurado) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GsmSurface,
                        border = BorderStroke(0.5.dp, GsmSeparator),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = null,
                                    tint = GsmBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Borrador restaurado",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GsmLabelPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = {
                                    titulo = ""
                                    descripcion = ""
                                    referencia = ""
                                    servicio = ""
                                    activo = ""
                                    categoriaName = CategoriaSolicitud.INCIDENTE_TECNICO.name
                                    contextoExpandido = false
                                    borradorRestaurado = false
                                    intentoEnvio = false
                                    limpiarBorradorLocal(context, cliente.id)
                                    mostrarToast("Borrador descartado", GsmToastTipo.INFO)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Descartar", color = GsmRedText, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Plantillas de inicio rápido
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PLANTILLAS_RAPIDAS.forEach { plantilla ->
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = GsmSurface,
                            border = BorderStroke(0.5.dp, GsmSeparator),
                            modifier = Modifier
                                .pressableScale(interaction)
                                .clickable(interactionSource = interaction, indication = null) {
                                    GsmHaptics.tap(haptic)
                                    categoriaName = plantilla.categoria.name
                                    if (titulo.isBlank()) titulo = plantilla.tituloSugerido
                                    if (descripcion.isBlank()) descripcion = plantilla.descripcionGuia
                                    mostrarToast("Plantilla \"${plantilla.etiqueta}\" aplicada", GsmToastTipo.INFO)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = plantilla.icono,
                                    contentDescription = null,
                                    tint = GsmBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = plantilla.etiqueta,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GsmLabelPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // 1. DETALLE PRINCIPAL
                SeccionTitulo("Detalle del requerimiento")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GsmSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { yCard = it.positionInParent().y.roundToInt() }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .onGloballyPositioned { yTitulo = it.positionInParent().y.roundToInt() }
                                .shakeOnError(shakeTitulo)
                        ) {
                            OutlinedTextField(
                                value = titulo,
                                onValueChange = { if (it.length <= MAX_TITULO_CHARS) titulo = it },
                                label = { Text("Asunto o título corto *") },
                                placeholder = { Text("Ej: Error 500 al ingresar al sistema") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Title, contentDescription = null, tint = GsmBlue, modifier = Modifier.size(20.dp))
                                },
                                isError = tituloInvalido,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { descripcionFocus.requestFocus() }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = campoTextoColores(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            MensajeCampoAnimado(
                                error = if (tituloInvalido) "El asunto o título es obligatorio" else null,
                                contador = if (titulo.length >= MAX_TITULO_CHARS - 20) "${titulo.length}/$MAX_TITULO_CHARS" else null
                            )
                        }

                        // Selector de categoría compacto limpio GSM (GsmMenu con las 10 categorías)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Categoría",
                                style = MaterialTheme.typography.labelMedium,
                                color = GsmLabelSecondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = GsmGroupedBg.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, GsmSeparator),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            GsmHaptics.tap(haptic)
                                            menuCategoriaAbierto = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = iconoCategoria(categoriaSeleccionada),
                                                contentDescription = null,
                                                tint = GsmBlue,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Text(
                                                text = categoriaSeleccionada.descripcion,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = GsmLabelPrimary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Cambiar categoría",
                                            tint = GsmLabelSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                GsmMenu(
                                    expanded = menuCategoriaAbierto,
                                    onDismissRequest = { menuCategoriaAbierto = false }
                                ) {
                                    CategoriaSolicitud.entries.forEach { cat ->
                                        GsmMenuItem(
                                            texto = cat.descripcion,
                                            icono = iconoCategoria(cat),
                                            seleccionado = categoriaSeleccionada == cat,
                                            onClick = {
                                                GsmHaptics.tap(haptic)
                                                categoriaName = cat.name
                                                menuCategoriaAbierto = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .onGloballyPositioned { yDescripcion = it.positionInParent().y.roundToInt() }
                                .shakeOnError(shakeDescripcion)
                        ) {
                            OutlinedTextField(
                                value = descripcion,
                                onValueChange = { if (it.length <= MAX_DESCRIPCION_CHARS) descripcion = it },
                                label = { Text("Descripción del problema *") },
                                placeholder = { Text("Indica qué ocurre, mensajes observados o qué necesitas resolver...") },
                                isError = descripcionInvalida,
                                minLines = 4,
                                maxLines = 8,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = campoTextoColores(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(descripcionFocus)
                            )
                            MensajeCampoAnimado(
                                error = if (descripcionInvalida) "Describe detalladamente el problema o requerimiento" else null,
                                contador = if (descripcion.isNotEmpty()) "${descripcion.length}/$MAX_DESCRIPCION_CHARS" else null
                            )
                        }

                        Column(
                            modifier = Modifier
                                .onGloballyPositioned { yReferencia = it.positionInParent().y.roundToInt() }
                                .shakeOnError(shakeReferencia)
                        ) {
                            OutlinedTextField(
                                value = referencia,
                                onValueChange = { if (it.length <= MAX_REFERENCIA_CHARS) referencia = it },
                                label = { Text("Referencia *") },
                                placeholder = { Text("Ej: Orden de compra, área o sucursal") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = GsmLabelSecondary, modifier = Modifier.size(20.dp))
                                },
                                isError = referenciaInvalida,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = campoTextoColores(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(referenciaFocus)
                            )
                            MensajeCampoAnimado(
                                error = if (referenciaInvalida) "La referencia es obligatoria" else null,
                                contador = null
                            )
                        }

                        // Contexto técnico opcional colapsado por defecto con chevron animado
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    GsmHaptics.tap(haptic)
                                    contextoExpandido = !contextoExpandido
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = GsmBlue,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(rotacionChevron)
                            )
                            Text(
                                text = if (contextoExpandido) "Ocultar servicio / activo" else "Agregar servicio o activo (opcional)",
                                color = GsmBlue,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        AnimatedVisibility(
                            visible = contextoExpandido,
                            enter = expandVertically() + fadeIn(tween(180)),
                            exit = shrinkVertically() + fadeOut(tween(140))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = servicio,
                                    onValueChange = { servicio = it },
                                    label = { Text("Servicio afectado") },
                                    placeholder = { Text("Ej: Hosting Pyme, Correo Corporativo") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Build, contentDescription = null, tint = GsmLabelSecondary, modifier = Modifier.size(20.dp))
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = campoTextoColores(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = activo,
                                    onValueChange = { activo = it },
                                    label = { Text("Activo o sitio web") },
                                    placeholder = { Text("Ej: www.miempresa.cl o Servidor VPS") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Language, contentDescription = null, tint = GsmLabelSecondary, modifier = Modifier.size(20.dp))
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = campoTextoColores(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. EVIDENCIAS MÚLTIPLES
                SeccionTitulo("Evidencias (${archivosSeleccionados.size}/$MAX_EVIDENCIAS_TICKET)")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GsmSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (archivosSeleccionados.size < MAX_EVIDENCIAS_TICKET) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val camInteraction = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = { tomarFotoConCamara() },
                                    enabled = !procesandoArchivos,
                                    interactionSource = camInteraction,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .pressableScale(camInteraction),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = GsmBlueTint,
                                        contentColor = GsmBlue
                                    )
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cámara", fontWeight = FontWeight.SemiBold)
                                }

                                val fileInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = { filePickerLauncher.launch("*/*") },
                                    enabled = !procesandoArchivos,
                                    interactionSource = fileInteraction,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .pressableScale(fileInteraction),
                                    border = BorderStroke(1.dp, GsmSeparator)
                                ) {
                                    if (procesandoArchivos) {
                                        CircularProgressIndicator(
                                            color = GsmBlue,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cargando...", fontWeight = FontWeight.SemiBold, color = GsmLabelPrimary)
                                    } else {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = GsmLabelPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Archivos", fontWeight = FontWeight.SemiBold, color = GsmLabelPrimary)
                                    }
                                }
                            }
                        }

                        if (archivosSeleccionados.isEmpty()) {
                            Text(
                                text = "Opcional: adjunta fotos o documentos para acelerar la resolución.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GsmLabelSecondary
                            )
                        } else {
                            archivosSeleccionados.forEach { archivo ->
                                FilaAdjuntoTicket(
                                    archivo = archivo,
                                    onVer = { evidenciaAVisualizar = archivo },
                                    onQuitar = {
                                        GsmHaptics.tap(haptic)
                                        archivosSeleccionados = archivosSeleccionados.filterNot { it.uriString == archivo.uriString }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // 3. BARRA FIJA INFERIOR (Borrador + Enviar Ticket)
            val enviando = solicitudVm.cargando
            Surface(
                color = GsmSurface.copy(alpha = 0.98f),
                shadowElevation = 6.dp,
                border = BorderStroke(0.5.dp, GsmSeparator),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val borradorInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = ::guardarBorradorYSalir,
                        enabled = !enviando && !mostrarExitoCreacion && tieneCambiosSinGuardar,
                        interactionSource = borradorInteraction,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GsmSeparator),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .pressableScale(borradorInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = "Guardar borrador",
                            tint = if (tieneCambiosSinGuardar) GsmLabelPrimary else GsmLabelSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Borrador",
                            color = if (tieneCambiosSinGuardar) GsmLabelPrimary else GsmLabelSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    val enviarInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = ::validarYEnviar,
                        enabled = !enviando && !mostrarExitoCreacion && !sinCuota && !procesandoArchivos,
                        interactionSource = enviarInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (camposValidos && !sinCuota) GsmBlue else Color(0xFF64748B)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pressableScale(enviarInteraction)
                    ) {
                        if (enviando) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enviando...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enviar Ticket", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        GsmToastHost(
            toast = toastLocal,
            onDismiss = { toastLocal = null },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (mostrarExitoCreacion) {
            PantallaExitoCompleta(
                titulo = "¡Ticket enviado!",
                subtitulo = codigoCreado?.let { "Código #$it" } ?: "Registrado en mesa de ayuda"
            )
        }
    }

    if (mostrarConfirmarSalida) {
        GsmDialog(
            icono = Icons.Rounded.DeleteOutline,
            colorIcono = GsmRedText,
            fondoIcono = GsmRedText.copy(alpha = 0.12f),
            titulo = "¿Descartar este ticket?",
            mensaje = "Tienes cambios sin enviar. Si sales ahora perderás lo escrito, a menos que lo guardes como borrador.",
            textoConfirmar = "Descartar",
            textoCancelar = "Seguir editando",
            esDestructivo = true,
            onConfirmar = {
                mostrarConfirmarSalida = false
                solicitudVm.limpiarMensaje()
                alVolver()
            },
            onDismiss = { mostrarConfirmarSalida = false }
        )
    }

    if (evidenciaAVisualizar != null) {
        val arch = evidenciaAVisualizar!!
        VisorEvidenciaModal(
            evidencia = DatosEvidenciaVisualizar(
                nombreArchivo = arch.nombre,
                tipoArchivo = arch.tipoMime,
                tamanoBytes = arch.tamanoBytes,
                uriString = arch.uriString
            ),
            onDismiss = { evidenciaAVisualizar = null }
        )
    }
}

@Composable
private fun MensajeCampoAnimado(
    error: String?,
    contador: String?
) {
    AnimatedVisibility(
        visible = error != null || contador != null,
        enter = expandVertically() + fadeIn(tween(150)),
        exit = shrinkVertically() + fadeOut(tween(120))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = error.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = GsmRedText,
                modifier = Modifier.weight(1f)
            )
            if (contador != null) {
                Text(
                    text = contador,
                    style = MaterialTheme.typography.labelSmall,
                    color = GsmLabelSecondary
                )
            }
        }
    }
}

@Composable
private fun FilaAdjuntoTicket(
    archivo: ArchivoAdjunto,
    onVer: () -> Unit,
    onQuitar: () -> Unit
) {
    val context = LocalContext.current
    val esImagen = archivo.tipoMime.startsWith("image/")
    var miniatura by remember(archivo.uriString) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(archivo.uriString, esImagen) {
        if (esImagen) {
            miniatura = FileUtil.cargarBitmapAsync(context, archivo.uriString)
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GsmBlueTint.copy(alpha = 0.55f),
        border = BorderStroke(0.5.dp, GsmBlue.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onVer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bmp = miniatura
                if (esImagen && bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = archivo.nombre,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GsmSurface,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = FileUtil.obtenerIconoVectorSegunMime(archivo.tipoMime),
                                contentDescription = null,
                                tint = GsmBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Column {
                    Text(
                        text = archivo.nombre,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = GsmLabelPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = FileUtil.formatearTamano(archivo.tamanoBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = GsmLabelSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVer, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "Ver",
                        tint = GsmBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onQuitar, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar",
                        tint = GsmRedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
