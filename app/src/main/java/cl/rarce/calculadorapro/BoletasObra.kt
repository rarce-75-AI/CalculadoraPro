package cl.rarce.calculadorapro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.UUID
import java.security.MessageDigest

object BoletaTexto {
    fun total(s: String): Int? {
        val candidatos = s.lines().mapIndexedNotNull { i, linea ->
            val t = VozObra.normalizar(linea).trim()
            if (!Regex("""^(?:monto\s+)?total(?:\s+a\s+pagar)?\b""").containsMatchIn(t) || t.contains("iva") || t.contains("subtotal")) null
            else {
                val resto = t.replaceFirst(Regex("""^(?:monto\s+)?total(?:\s+a\s+pagar)?\s*[:$ ]*"""), "")
                VozObra.monto(resto).let { it ?: s.lines().getOrNull(i+1)?.trim()?.takeIf { x -> Regex("""[$ ]*[\d.]+""").matches(x) }?.let(VozObra::monto) }
            }
        }.distinct()
        return candidatos.singleOrNull()
    }
}
fun archivoBoleta(context: Context, nombre: String): File? =
    if (Regex("[a-f0-9]{64}\\.jpg").matches(nombre)) File(File(context.filesDir, "boletas"), nombre) else null

@Composable
fun CapturarBoleta(context: Context, existentes: List<MovimientoObra>, onCerrar: () -> Unit, onGuardar: (String, Int, String, String) -> Unit) {
    var foto by remember { mutableStateOf<Bitmap?>(null) }
    var monto by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf(fechaPresupuesto()) }
    var texto by remember { mutableStateOf("") }
    var aviso by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(recognizer) { onDispose { recognizer.close() } }
    fun leer(b: Bitmap) {
        foto = b; monto = ""; texto = ""; ocupado = true; aviso = ""
        recognizer.process(InputImage.fromBitmap(b, 0))
            .addOnSuccessListener { r -> texto = r.text; monto = BoletaTexto.total(r.text)?.toString() ?: ""; detalle = r.text.lines().firstOrNull { it.isNotBlank() }?.take(80) ?: ""; ocupado = false; aviso = "Revisa monto, comercio y fecha antes de guardar." }
            .addOnFailureListener { ocupado = false; aviso = "No se pudo leer. Ingresa el monto manualmente." }
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) leer(b) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                while (maxOf(opts.outWidth, opts.outHeight) / sample > 2400) sample *= 2
                val b = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
                if (b != null) leer(b) else aviso = "Imagen no disponible."
            } catch (_: Exception) { aviso = "No se pudo abrir la imagen." }
        }
    }
    AlertDialog(onDismissRequest = { if (!ocupado) onCerrar() }, title = { Text("Boleta o comprobante") }, text = {
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("OCR local. No modifica el presupuesto original. Confirma los datos.")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(enabled = !ocupado, onClick = { try { camara.launch(null) } catch (_: Exception) { aviso = "Cámara no disponible." } }) { Text("Cámara") }
                OutlinedButton(enabled = !ocupado, onClick = { galeria.launch("image/*") }) { Text("Galería") }
            }
            foto?.let { Image(it.asImageBitmap(), "Boleta capturada", Modifier.fillMaxWidth().heightIn(max = 180.dp)) }
            if (ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedTextField(detalle, { detalle = it }, label = { Text("Comercio / detalle") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(monto, { monto = it }, label = { Text("Total pagado (CLP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(fecha, { fecha = it }, label = { Text("Fecha DD/MM/AAAA") }, modifier = Modifier.fillMaxWidth())
            if (aviso.isNotBlank()) Text(aviso)
            if (texto.isNotBlank()) Text("Texto leído:\n" + texto.take(1500), style = MaterialTheme.typography.bodySmall)
        }
    }, confirmButton = {
        Button(enabled = !ocupado && foto != null, onClick = {
            val v = monto.replace(".", "").trim().toIntOrNull()
            val b = foto
            if (v == null || v <= 0 || b == null || FechasObra.parsear(fecha) == null || detalle.isBlank()) aviso = "Completa detalle, fecha válida y monto positivo."
            else try {
                val bytes = java.io.ByteArrayOutputStream().use { out -> b.compress(Bitmap.CompressFormat.JPEG, 90, out); out.toByteArray() }
                val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
                val nombre = "$hash.jpg"
                if (existentes.any { it.comprobante == nombre }) aviso = "Esta imagen ya está asociada a un gasto. No se duplicará."
                else {
                    val file = archivoBoleta(context, nombre)!!
                    file.parentFile?.mkdirs(); file.writeBytes(bytes)
                    onGuardar(detalle.trim(), v, nombre, fecha)
                }
            } catch (_: Exception) { aviso = "No se pudo guardar la boleta." }
        }) { Text("Confirmar gasto") }
    }, dismissButton = { TextButton(enabled = !ocupado, onClick = onCerrar) { Text("Cancelar") } })
}
