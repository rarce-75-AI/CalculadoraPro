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
import androidx.compose.ui.unit.dp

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
private fun ControlVoz(etiqueta: String, onTexto: (String) -> Unit, contenido: @Composable (() -> Unit) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val actual by rememberUpdatedState(onTexto)
    var abierto by remember { mutableStateOf(false) }
    var permiso by remember { mutableStateOf(false) }
    val solicitar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permiso = concedido
        abierto = true
    }
    contenido {
        permiso = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (permiso) abierto = true else solicitar.launch(android.Manifest.permission.RECORD_AUDIO)
    }
    if (abierto) {
        DialogoVoz(etiqueta, permiso, { abierto = false }, { texto -> abierto = false; actual(texto) })
    }
}

@Composable
private fun DialogoVoz(etiqueta: String, permiso: Boolean, cerrar: () -> Unit, aceptar: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var texto by remember { mutableStateOf("") }
    var estado by remember { mutableStateOf(if (permiso) "Preparando micrófono…" else "Permite el micrófono en Ajustes o escribe manualmente.") }
    var escuchando by remember { mutableStateOf(false) }
    var intento by remember { mutableIntStateOf(0) }
    var idioma by remember { mutableStateOf("es-CL") }
    var local by remember { mutableStateOf(false) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    DisposableEffect(permiso, intento, idioma, local) {
        var recognizer: android.speech.SpeechRecognizer? = null
        var vigente = true
        val timeout = Runnable {
            if (vigente && escuchando) {
                recognizer?.cancel()
                escuchando = false
                estado = "No se recibió una respuesta. Puedes reintentar o escribir."
            }
        }
        if (permiso) {
            try {
                val disponible = if (local && android.os.Build.VERSION.SDK_INT >= 31)
                    android.speech.SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
                else android.speech.SpeechRecognizer.isRecognitionAvailable(context)
                if (!disponible) {
                    estado = "Servicio de voz no disponible. Revisa los servicios de voz de Android o escribe."
                } else {
                    val motor = if (local && android.os.Build.VERSION.SDK_INT >= 31)
                        android.speech.SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                    else android.speech.SpeechRecognizer.createSpeechRecognizer(context)
                    recognizer = motor
                    motor.setRecognitionListener(object : android.speech.RecognitionListener {
                        override fun onReadyForSpeech(params: android.os.Bundle?) { if (vigente) estado = "Escuchando… habla ahora" }
                        override fun onBeginningOfSpeech() { if (vigente) estado = "Escuchando…" }
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() { if (vigente) estado = "Procesando dictado…" }
                        override fun onPartialResults(partialResults: android.os.Bundle?) {}
                        override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                        override fun onError(error: Int) {
                            if (!vigente) return
                            handler.removeCallbacks(timeout)
                            escuchando = false
                            estado = when (error) {
                                1, 2 -> "Error de conexión del servicio de voz. Prueba con conexión o modo local."
                                6, 7 -> "No se reconoció voz. Intenta nuevamente."
                                9 -> "El servicio no tiene permiso de micrófono."
                                12, 13 -> "Idioma no disponible. Prueba español general."
                                else -> "Servicio de voz no disponible (código " + error + "). Puedes reintentar o escribir."
                            }
                        }
                        override fun onResults(results: android.os.Bundle?) {
                            if (!vigente) return
                            handler.removeCallbacks(timeout)
                            escuchando = false
                            val resultado = results?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                            if (!resultado.isNullOrBlank()) { texto = resultado; estado = "Revisa el texto antes de aplicar." }
                            else estado = "No se reconoció texto. Puedes reintentar."
                        }
                    })
                    escuchando = true
                    estado = "Preparando micrófono…"
                    motor.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                        if (local) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    })
                    handler.postDelayed(timeout, 25000L)
                }
            } catch (_: Exception) { escuchando = false; estado = "No se pudo iniciar el servicio de voz. Puedes escribir." }
        }
        onDispose {
            vigente = false
            handler.removeCallbacks(timeout)
            recognizer?.cancel()
            recognizer?.destroy()
        }
    }
    AlertDialog(onDismissRequest = cerrar, title = { Text(etiqueta) }, text = {
        androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            Text(estado)
            if (escuchando) LinearProgressIndicator()
            OutlinedTextField(texto, { texto = it }, label = { Text("Texto reconocido o manual") }, minLines = 2)
            if (permiso && !escuchando) {
                TextButton(onClick = { intento++ }) { Text("Reintentar micrófono") }
                TextButton(onClick = { idioma = if (idioma == "es-CL") "es" else "es-CL"; intento++ }) { Text(if (idioma == "es-CL") "Probar español general" else "Probar español Chile") }
                if (android.os.Build.VERSION.SDK_INT >= 31 && android.speech.SpeechRecognizer.isOnDeviceRecognitionAvailable(context))
                    TextButton(onClick = { local = !local; intento++ }) { Text(if (local) "Usar servicio normal" else "Probar reconocimiento local") }
            }
            Text("El servicio de voz del teléfono puede necesitar internet. No se usa una API de pago de KIMORA.", style = MaterialTheme.typography.bodySmall)
        }
    }, confirmButton = { Button(enabled = texto.isNotBlank() && !escuchando, onClick = { aceptar(texto.trim()) }) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } })
}
@Composable
fun BotonVoz(etiqueta: String, onTexto: (String) -> Unit, modifier: Modifier = Modifier) {
    ControlVoz(etiqueta, onTexto) { abrir ->
        OutlinedButton(modifier = modifier, onClick = abrir) { Icon(Icons.Default.Mic, contentDescription = null); Text(" " + etiqueta) }
    }
}
@Composable
fun MicrofonoCampo(etiqueta: String, onTexto: (String) -> Unit) {
    ControlVoz(etiqueta, onTexto) { abrir ->
        IconButton(onClick = abrir) { Icon(Icons.Default.Mic, contentDescription = etiqueta, tint = AccentGreen) }
    }
}
