package cl.uc.cimuce

import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.uc.cimuce.domain.qr.QrParser
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Decodificación real con ML Kit (modelo bundled) sin depender de la cámara: se carga el PNG que genera
 * `./gradlew generarQrsFeria` (copiado a los assets de androidTest) y se procesa con InputImage.fromBitmap.
 */
@RunWith(AndroidJUnit4::class)
class DecodificacionQrMlKitTest {

    @Test
    fun decodificaElQrGeneradoDelProyecto1() {
        val contexto = InstrumentationRegistry.getInstrumentation().context // assets del APK de test
        val bitmap = contexto.assets.open("qr/CIMUC-P-001.png").use(BitmapFactory::decodeStream)
        assertNotNull(bitmap)
        val lector = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        )

        val codigos = Tasks.await(lector.process(InputImage.fromBitmap(bitmap, 0)), 20, TimeUnit.SECONDS)
        lector.close()

        assertEquals(1, codigos.size)
        assertEquals(Barcode.FORMAT_QR_CODE, codigos.single().format)
        assertEquals("CIMUC-P-001", codigos.single().rawValue)
        assertEquals("CIMUC-P-001", QrParser.parsear(codigos.single().rawValue))
    }
}
