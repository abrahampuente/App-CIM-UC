package cl.uc.cimuce.ui.screens.escaner.camara

import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val TAG = "EscanerQr"

/**
 * Vista previa de CameraX + análisis con ML Kit (solo QR_CODE, modelo bundled: funciona sin Play Services).
 * Toda la dependencia de CameraX vive aquí (se excluye de la cobertura). La cámara se libera al salir de la
 * composición y en ON_PAUSE, y se vuelve a vincular en ON_RESUME.
 *
 * @param analizar si es false se descartan los resultados (análisis pausado mientras se resuelve un código).
 */
@Composable
fun VistaCamaraQr(
    analizar: Boolean,
    linternaEncendida: Boolean,
    onCodigo: (String) -> Unit,
    onLinternaDisponible: (Boolean) -> Unit,
    onErrorCamara: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    val vistaPrevia = remember {
        PreviewView(contexto).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val analizarAhora by rememberUpdatedState(analizar)
    val alDetectar by rememberUpdatedState(onCodigo)
    val alTenerLinterna by rememberUpdatedState(onLinternaDisponible)
    val alFallar by rememberUpdatedState(onErrorCamara)
    var camara by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(ciclo) {
        val ejecutor: ExecutorService = Executors.newSingleThreadExecutor()
        val lector: BarcodeScanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        )
        val principal = ContextCompat.getMainExecutor(contexto)
        val futuro = ProcessCameraProvider.getInstance(contexto)
        var proveedor: ProcessCameraProvider? = null
        // El proveedor llega de forma asíncrona: si el diálogo se cerró antes, no se debe vincular la cámara
        // (quedaría abierta sin nadie que la libere).
        var desechado = false

        fun liberar(motivo: String) {
            if (camara != null) Log.i(TAG, "Cámara liberada ($motivo)")
            proveedor?.unbindAll()
            camara = null
        }

        fun vincular() {
            if (desechado) return
            val p = proveedor ?: return
            p.unbindAll()
            try {
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(vistaPrevia.surfaceProvider) }
                val analisis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analisis.setAnalyzer(
                    ejecutor,
                    MlKitAnalyzer(listOf(lector), ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL, principal) { resultado ->
                        if (!analizarAhora) return@MlKitAnalyzer
                        resultado.getValue(lector)?.firstNotNullOfOrNull { it.rawValue }?.let(alDetectar)
                    }
                )
                val selector = if (p.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA
                else CameraSelector.DEFAULT_FRONT_CAMERA
                val vinculada = p.bindToLifecycle(ciclo, selector, preview, analisis)
                camara = vinculada
                alTenerLinterna(vinculada.cameraInfo.hasFlashUnit())
                Log.i(TAG, "Cámara vinculada: vista previa + análisis QR")
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo abrir la cámara", e)
                alFallar("No se pudo abrir la cámara. Puedes ingresar el código manualmente.")
            }
        }

        futuro.addListener({
            if (desechado) return@addListener
            proveedor = try {
                futuro.get()
            } catch (e: Exception) {
                Log.e(TAG, "CameraX no está disponible", e)
                alFallar("No se pudo abrir la cámara. Puedes ingresar el código manualmente.")
                return@addListener
            }
            if (ciclo.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vincular()
        }, principal)

        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> vincular()
                Lifecycle.Event.ON_PAUSE -> liberar("onPause")
                else -> Unit
            }
        }
        ciclo.lifecycle.addObserver(observador)

        onDispose {
            desechado = true
            ciclo.lifecycle.removeObserver(observador)
            liberar("diálogo cerrado")
            lector.close()
            ejecutor.shutdown()
        }
    }

    LaunchedEffect(camara, linternaEncendida) {
        camara?.let { if (it.cameraInfo.hasFlashUnit()) it.cameraControl.enableTorch(linternaEncendida) }
    }

    AndroidView(factory = { vistaPrevia }, modifier = modifier)
}
