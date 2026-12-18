package mx.amxshop.movil.ui

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Abre el escáner de códigos de Google Play Services (pantalla propia de Google; la app no necesita permiso de cámara).
 * [alLeer] recibe el valor leído; [alFallar] un mensaje si el escáner no está disponible (p. ej. sin Google Play Services).
 * Cancelar el escaneo no es un error y no llama a ninguno.
 */
fun escanearCodigo(context: Context, alLeer: (String) -> Unit, alFallar: (String) -> Unit) {
    val opciones = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E,
            Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39, Barcode.FORMAT_CODE_93, Barcode.FORMAT_ITF, Barcode.FORMAT_QR_CODE,
        )
        .build()
    GmsBarcodeScanning.getClient(context, opciones).startScan()
        .addOnSuccessListener { b ->
            val v = b.rawValue?.trim()
            if (!v.isNullOrEmpty()) alLeer(v.take(60)) else alFallar("No se pudo leer el código.")
        }
        .addOnFailureListener { e ->
            // MlKitException.CODE_SCANNER_CANCELLED = 13
            val cancelado = (e as? com.google.mlkit.common.MlKitException)?.errorCode == 13
            if (!cancelado) alFallar("El escáner no está disponible en este dispositivo (requiere Google Play Services).")
        }
}
