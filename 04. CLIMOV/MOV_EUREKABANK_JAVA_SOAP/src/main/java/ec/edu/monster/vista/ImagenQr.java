package ec.edu.monster.vista;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.core.content.FileProvider;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/** RF12: imagen PNG del QR con ZXing (corrección M y margen 4, como la web) y su envío por otra app. */
final class ImagenQr {

    static final int LADO = 512;
    // revisado y aprobado por Marcos Escobar: igual que android:authorities del manifiesto (${applicationId}.archivos)
    private static final String SUFIJO_AUTORIDAD = ".archivos";

    private ImagenQr() { }

    static Bitmap generar(String contenido) throws WriterException {
        Map<EncodeHintType, Object> opciones = new EnumMap<>(EncodeHintType.class);
        opciones.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        opciones.put(EncodeHintType.MARGIN, 4);
        return new BarcodeEncoder().encodeBitmap(contenido.trim(), BarcodeFormat.QR_CODE, LADO, LADO, opciones);
    }

    /** Guarda el PNG en la caché privada y lo comparte con un permiso de lectura temporal. */
    static void compartir(Context contexto, Bitmap imagen, String nombre) throws IOException {
        File carpeta = new File(contexto.getCacheDir(), "qr");
        if (!carpeta.isDirectory() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta temporal");
        }
        File archivo = new File(carpeta, "qr-" + nombre.replaceAll("[^A-Za-z0-9]", "_") + ".png");
        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, salida);
        }
        Uri uri = FileProvider.getUriForFile(contexto, contexto.getPackageName() + SUFIJO_AUTORIDAD, archivo);
        Intent envio = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        contexto.startActivity(Intent.createChooser(envio, null));
    }
}
