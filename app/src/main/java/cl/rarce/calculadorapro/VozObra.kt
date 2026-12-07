package cl.rarce.calculadorapro

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import java.text.Normalizer

object VozObra {
    fun normalizar(s: String): String = Normalizer.normalize(s.lowercase(java.util.Locale.ROOT), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
    fun monto(s: String): Int? {
        val t = normalizar(s)
        val match = Regex("""(?<!\d)(\d{1,3}(?:[. ]\d{3})+|\d+)(?:\s*(mil))?(?!\d)""").find(t)
        if (match != null) {
            val v = match.groupValues[1].replace(".", "").replace(" ", "").toLongOrNull() ?: return null
            return (v * if (match.groupValues[2].isNotEmpty()) 1000 else 1).takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
        }
        val unidades = mapOf("un" to 1,"uno" to 1,"una" to 1,"dos" to 2,"tres" to 3,"cuatro" to 4,"cinco" to 5,"seis" to 6,"siete" to 7,"ocho" to 8,"nueve" to 9,"diez" to 10,"once" to 11,"doce" to 12,"trece" to 13,"catorce" to 14,"quince" to 15,"veinte" to 20,"treinta" to 30,"cuarenta" to 40,"cincuenta" to 50,"sesenta" to 60,"setenta" to 70,"ochenta" to 80,"noventa" to 90,"cien" to 100,"ciento" to 100,"doscientos" to 200,"trescientos" to 300,"cuatrocientos" to 400,"quinientos" to 500)
        val palabras = t.split(Regex("\\s+"))
        val i = palabras.indexOf("mil")
        if (i < 0) return null
        val tramo = palabras.take(i).takeLastWhile { it == "y" || it in unidades }
        val n = if (tramo.isEmpty()) 1 else tramo.sumOf { unidades[it] ?: 0 }
        return (n * 1000).takeIf { it > 0 }
    }
    fun medida(s: String, etiqueta: String): String? {
        val t = normalizar(s)
        val numeros = mapOf("uno" to "1","un" to "1","dos" to "2","tres" to "3","cuatro" to "4","cinco" to "5","seis" to "6","siete" to "7","ocho" to "8","nueve" to "9","diez" to "10","veinte" to "20")
        val patron = """(\d+(?:[.,]\d+)?|uno|un|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|veinte)"""
        val v = Regex(patron + """\s*(?:metros?|centimetros?|cm|m)?\s*(?:de\s+)?""" + etiqueta).find(t)?.groupValues?.get(1)
            ?: Regex(etiqueta + """\s*(?:de\s+)?""" + patron).find(t)?.groupValues?.get(1)
        return v?.let { numeros[it] ?: it }
    }
}
@Composable
fun BotonVoz(etiqueta: String, onTexto: (String) -> Unit, modifier: Modifier = Modifier) {
    var error by remember { mutableStateOf("") }
    val actual by rememberUpdatedState(onTexto)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val texto = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!texto.isNullOrBlank()) actual(texto) else error = "No se reconoció el dictado."
        }
    }
    OutlinedButton(modifier = modifier, onClick = {
        error = ""
        try {
            launcher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CL")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, etiqueta)
            })
        } catch (_: Exception) { error = "Reconocimiento de voz no disponible. Puedes escribir manualmente." }
    }) { Icon(Icons.Default.Mic, contentDescription = null); Text(" " + etiqueta) }
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
}

@Composable
fun MicrofonoCampo(etiqueta: String, onTexto: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val actual by rememberUpdatedState(onTexto)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { actual(it) }
    }
    IconButton(onClick = {
        try { launcher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CL")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, etiqueta)
        }) } catch (_: Exception) { android.widget.Toast.makeText(context, "Reconocimiento de voz no disponible", android.widget.Toast.LENGTH_LONG).show() }
    }) { Icon(Icons.Default.Mic, contentDescription = etiqueta, tint = AccentGreen) }
}
