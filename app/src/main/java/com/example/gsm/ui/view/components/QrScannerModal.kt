package com.example.gsm.ui.view.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.gsm.BuildConfig
import com.example.gsm.ui.theme.GsmBlue
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private val GsmScanGreen = Color(0xFF34C759)

/**
 * Escáner QR de alta precisión:
 * - Visor edge-to-edge con máscara translúcida y ventana recortada real (`BlendMode.Clear`).
 * - 4 esquinas animadas que respiran y se contraen en verde de confirmación al bloquear el QR.
 * - Controles circulares flotantes: Cerrar, Leer desde Galería (ML Kit) y Linterna.
 */
@Composable
fun QrScannerModal(
    onDismiss: () -> Unit,
    onQrDetectado: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var linternaActiva by remember { mutableStateOf(false) }
    var camaraDisponible by remember { mutableStateOf(true) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var codigoDetectadoPendiente by remember { mutableStateOf<String?>(null) }
    var avisoGaleria by remember { mutableStateOf<String?>(null) }

    val detectado = codigoDetectadoPendiente != null
    val colorMarco by animateColorAsState(
        targetValue = if (detectado) GsmScanGreen else Color.White,
        animationSpec = tween(180),
        label = "colorMarcoQr"
    )
    val respiro by rememberInfiniteTransition(label = "respiroQr").animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "escalaRespiro"
    )
    val escalaMarco by animateFloatAsState(
        targetValue = if (detectado) 0.93f else respiro,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "escalaBloqueo"
    )

    LaunchedEffect(codigoDetectadoPendiente) {
        val codigo = codigoDetectadoPendiente ?: return@LaunchedEffect
        delay(320L)
        onQrDetectado(codigo)
    }

    LaunchedEffect(avisoGaleria) {
        if (avisoGaleria != null) {
            delay(2200L)
            avisoGaleria = null
        }
    }

    // Lectura de QR desde una imagen de la galería (ej. captura enviada por mensajería)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val scanner = BarcodeScanning.getClient(
                    BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build()
                )
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val valor = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                        if (valor != null) {
                            GsmHaptics.exito(haptic)
                            codigoDetectadoPendiente = valor
                        } else {
                            GsmHaptics.error(haptic)
                            avisoGaleria = "No se encontró ningún código QR en la imagen."
                        }
                    }
                    .addOnFailureListener {
                        avisoGaleria = "No se pudo analizar la imagen seleccionada."
                    }
                    .addOnCompleteListener { scanner.close() }
            } catch (_: Exception) {
                avisoGaleria = "No se pudo abrir la imagen seleccionada."
            }
        }
    }

    var tienePermisoCamara by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcherPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        tienePermisoCamara = concedido
    }

    LaunchedEffect(Unit) {
        if (!tienePermisoCamara) {
            launcherPermiso.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (tienePermisoCamara && camaraDisponible) {
                CameraXPreview(
                    onCamaraLista = { camera -> cameraRef = camera },
                    onCamaraNoDisponible = { camaraDisponible = false },
                    onQrDetectado = { codigo ->
                        if (codigoDetectadoPendiente == null) {
                            GsmHaptics.exito(haptic)
                            codigoDetectadoPendiente = codigo
                        }
                    }
                )

                // Máscara translúcida con ventana transparente recortada (BlendMode.Clear)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                ) {
                    val windowSize = 248.dp.toPx()
                    val left = (size.width - windowSize) / 2f
                    val top = (size.height - windowSize) / 2f
                    drawRect(color = Color.Black.copy(alpha = 0.56f))
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = Size(windowSize, windowSize),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        blendMode = BlendMode.Clear
                    )
                }

                // 4 esquinas redondeadas independientes que respiran y se bloquean en verde de confirmación
                Canvas(
                    modifier = Modifier
                        .size(252.dp)
                        .align(Alignment.Center)
                        .graphicsLayer {
                            scaleX = escalaMarco
                            scaleY = escalaMarco
                        }
                ) {
                    val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    val arm = 36.dp.toPx()
                    val r = 20.dp.toPx()
                    val w = size.width
                    val h = size.height

                    val corners = Path().apply {
                        // Superior izquierda
                        moveTo(0f, arm)
                        lineTo(0f, r)
                        quadraticTo(0f, 0f, r, 0f)
                        lineTo(arm, 0f)
                        // Superior derecha
                        moveTo(w - arm, 0f)
                        lineTo(w - r, 0f)
                        quadraticTo(w, 0f, w, r)
                        lineTo(w, arm)
                        // Inferior izquierda
                        moveTo(0f, h - arm)
                        lineTo(0f, h - r)
                        quadraticTo(0f, h, r, h)
                        lineTo(arm, h)
                        // Inferior derecha
                        moveTo(w - arm, h)
                        lineTo(w - r, h)
                        quadraticTo(w, h, w, h - r)
                        lineTo(w, h - arm)
                    }
                    drawPath(path = corners, color = colorMarco, style = stroke)
                }

                // Píldora guía / confirmación de código detectado debajo del marco
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 166.dp)
                ) {
                    AnimatedVisibility(
                        visible = detectado,
                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f),
                        exit = fadeOut(tween(100))
                    ) {
                        Surface(shape = CircleShape, color = GsmScanGreen) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = codigoDetectadoPendiente.orEmpty().take(18),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = !detectado, enter = fadeIn(), exit = fadeOut()) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.58f)) {
                            Text(
                                text = avisoGaleria ?: "Apunta al Pase QR de la solicitud",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            } else if (tienePermisoCamara) {
                Text(
                    text = "Cámara trasera no disponible en este dispositivo.\nUsa el botón de galería para leer una imagen QR.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Permite el acceso a la cámara para escanear Pases QR.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { launcherPermiso.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GsmBlue)
                    ) {
                        Text("Permitir Cámara", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Controles circulares flotantes flotantes (Cerrar | Título | Galería + Linterna)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar escáner", tint = Color.White)
                    }
                }

                Text(
                    text = "Escanear Pase",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = {
                            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Leer QR desde galería",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (tienePermisoCamara && camaraDisponible) {
                        Surface(
                            onClick = {
                                val nuevo = !linternaActiva
                                linternaActiva = nuevo
                                cameraRef?.cameraControl?.enableTorch(nuevo)
                                GsmHaptics.tap(haptic)
                            },
                            shape = CircleShape,
                            color = if (linternaActiva) Color(0xFFFACC15).copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (linternaActiva) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = if (linternaActiva) "Apagar linterna" else "Encender linterna",
                                    tint = if (linternaActiva) Color.Black else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Botones de prueba rápida visibles solo en builds DEBUG
            if (BuildConfig.DEBUG) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Prueba rápida en emulador",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { codigoDetectadoPendiente = "SOL-2026-1001" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("1001", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { codigoDetectadoPendiente = "SOL-2026-1002" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("1002", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { codigoDetectadoPendiente = "SOL-2026-9999" },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5)),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1.3f)
                            ) { Text("No existe", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraXPreview(
    onCamaraLista: (Camera) -> Unit,
    onCamaraNoDisponible: () -> Unit,
    onQrDetectado: (String) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val yaDetectado = remember { AtomicBoolean(false) }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            cameraProviderRef?.unbindAll()
            scanner.close()
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                cameraProviderRef = cameraProvider

                if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    onCamaraNoDisponible()
                    return@addListener
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null && !yaDetectado.get()) {
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                for (barcode in barcodes) {
                                    val valor = barcode.rawValue
                                    if (!valor.isNullOrBlank() && yaDetectado.compareAndSet(false, true)) {
                                        onQrDetectado(valor)
                                        break
                                    }
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    } else {
                        imageProxy.close()
                    }
                }

                try {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCamaraLista(camera)
                } catch (_: Exception) {
                    onCamaraNoDisponible()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}
