package com.example.ui

import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

@Composable
fun QrScannerView(
    isScanningActive: Boolean,
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnQrDetected by rememberUpdatedState(onQrDetected)
    val currentScanningActive by rememberUpdatedState(isScanningActive)

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val lastProcessedMs = remember { AtomicLong(0L) }
    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        var isDisposed = false
        var lastEmittedValue: String? = null
        var lastEmittedTimeMs = 0L

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        val listener = Runnable {
            if (isDisposed) return@Runnable
            try {
                val cameraProvider = cameraProviderFuture.get()
                if (isDisposed) return@Runnable

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    analyzeQrImage(
                        imageProxy = imageProxy,
                        scanner = scanner,
                        shouldProcess = !isDisposed && currentScanningActive,
                        lastProcessedMs = lastProcessedMs,
                        onDetected = { rawValue ->
                            mainExecutor.execute {
                                if (isDisposed) return@execute
                                val now = SystemClock.elapsedRealtime()
                                if (rawValue == lastEmittedValue && now - lastEmittedTimeMs < 2000L) {
                                    return@execute
                                }
                                lastEmittedValue = rawValue
                                lastEmittedTimeMs = now
                                currentOnQrDetected(rawValue)
                            }
                        },
                    )
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis,
                )
            } catch (e: Exception) {
                Log.e("QrScannerView", "CameraX initialization failed", e)
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            isDisposed = true
            try {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            } catch (_: Exception) {
            }
            scanner.close()
            cameraExecutor.shutdownNow()
        }
    }

    val reticleColor = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.testTag("qr_scanner_preview")) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        // Crisp solid corner-bracket viewfinder (non-glassy)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxSize = (size.minDimension * 0.64f).coerceAtMost(260.dp.toPx())
            val left = (size.width - boxSize) / 2f
            val top = (size.height - boxSize) / 2f
            val right = left + boxSize
            val bottom = top + boxSize
            val arm = 30.dp.toPx()
            val stroke = 3.5.dp.toPx()

            // Top-left
            drawLine(reticleColor, Offset(left, top), Offset(left + arm, top), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(left, top), Offset(left, top + arm), stroke, StrokeCap.Round)
            // Top-right
            drawLine(reticleColor, Offset(right, top), Offset(right - arm, top), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(right, top), Offset(right, top + arm), stroke, StrokeCap.Round)
            // Bottom-left
            drawLine(reticleColor, Offset(left, bottom), Offset(left + arm, bottom), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(left, bottom), Offset(left, bottom - arm), stroke, StrokeCap.Round)
            // Bottom-right
            drawLine(reticleColor, Offset(right, bottom), Offset(right - arm, bottom), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(right, bottom), Offset(right, bottom - arm), stroke, StrokeCap.Round)
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "Point camera at the FingerUnlockAgent QR code",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeQrImage(
    imageProxy: androidx.camera.core.ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    shouldProcess: Boolean,
    lastProcessedMs: AtomicLong,
    onDetected: (String) -> Unit,
) {
    if (!shouldProcess) {
        imageProxy.close()
        return
    }
    val now = SystemClock.elapsedRealtime()
    val prev = lastProcessedMs.get()
    if (now - prev < 250L || !lastProcessedMs.compareAndSet(prev, now)) {
        imageProxy.close()
        return
    }

    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val rawValue = barcodes.firstNotNullOfOrNull { it.rawValue }
            if (!rawValue.isNullOrBlank()) {
                onDetected(rawValue)
            }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
