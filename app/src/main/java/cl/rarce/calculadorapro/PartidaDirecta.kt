package cl.rarce.calculadorapro

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private val categoriasDirectas = EspecialidadesObra.lista + listOf(
    EspecialidadObra("Construcción", "Hormigón y áridos", listOf("Albañilería", "Radier", "Tabique", "Muro", "Otro servicio")),
    EspecialidadObra("Pisos y revestimientos", "Cerámicas y pisos", listOf("Instalación de piso", "Reparación de piso")),
    EspecialidadObra("Techumbre", "Techumbres", listOf("Instalación", "Reparación", "Canaletas")),
    EspecialidadObra("Otro trabajo", "Otros", listOf("Servicio personalizado"))
)

@Composable
fun EditorPartidaDirecta(
    precios: Map<String, Int>, categorias: Map<String, String>, unidades: Map<String, String>,
    totalInicial: Long, onCerrar: () -> Unit, onAgregar: (MaterialItem) -> Unit
) {
    var especialidad by remember { mutableStateOf<EspecialidadObra?>(null) }
    var servicio by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(TipoPartida.MANO) }
    var cantidad by remember { mutableStateOf("1") }
    var unidad by remember { mutableStateOf("servicio") }
    var precio by remember { mutableStateOf("") }
    var buscar by remember { mutableStateOf("") }
    var mostrarCatalogo by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var agregadas by remember { mutableIntStateOf(0) }
    var agregadoTotal by remember { mutableLongStateOf(0L) }
    val q = cantidad.trim().replace(',', '.').toDoubleOrNull()
    val p = precio.trim().replace(".", "").replace("$", "").toIntOrNull()
    val costo = if (q != null && p != null && EspecialidadesObra.cantidadValida(q, unidad)) EspecialidadesObra.total(q, p) else null
    val area = especialidad
    AlertDialog(onDismissRequest = onCerrar, title = { Text(if (area == null) "¿Qué trabajo vas a cotizar?" else area.nombre) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (agregadas > 0) Text("$agregadas partidas agregadas al presupuesto.", color = AccentGreen, fontWeight = FontWeight.Bold)
                BotonVoz("Dictar producto o servicio", { texto ->
                    val d = DictadoObra.partida(texto)
                    especialidad = categoriasDirectas.firstOrNull { it.categoria == d.categoria } ?: categoriasDirectas.last()
                    servicio = if (d.esServicio) "Servicio dictado" else "Producto dictado"
                    descripcion = d.nombre
                    tipo = if (d.esServicio) TipoPartida.MANO else TipoPartida.MATERIAL
                    cantidad = d.cantidad?.toString() ?: ""
                    unidad = d.unidad
                    precio = d.unitario?.toString() ?: ""
                    error = "Revisa los datos reconocidos antes de agregar."
                }, Modifier.fillMaxWidth())
                if (area == null) {
                    categoriasDirectas.forEach { e ->
                        OutlinedButton(onClick = { especialidad = e; servicio = ""; descripcion = ""; cantidad = "1"; unidad = "servicio"; precio = ""; error = "" }, modifier = Modifier.fillMaxWidth()) { Text(e.nombre) }
                    }
                } else {
                    TextButton(onClick = { especialidad = null; mostrarCatalogo = false }) { Text("← Cambiar especialidad") }
                    Text("Selecciona el servicio", fontWeight = FontWeight.Bold)
                    area.opciones.forEach { op ->
                        FilterChip(selected = servicio == op, onClick = { servicio = op; descripcion = op; tipo = TipoPartida.MANO; error = "" }, label = { Text(op) })
                    }
                    if (servicio.isNotBlank()) {
                        Text("¿Qué estás cobrando?", fontWeight = FontWeight.Bold)
                        TipoPartida.opciones.forEach { t -> FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) }) }
                        OutlinedTextField(descripcion, { descripcion = it }, label = { Text("Descripción de la partida") }, trailingIcon = { MicrofonoCampo("Dictar descripción") { descripcion = it } }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(cantidad, { cantidad = it }, label = { Text("Cantidad") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            OutlinedTextField(unidad, { unidad = it }, label = { Text("Unidad") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(precio, { precio = it }, label = { Text("Precio unitario (CLP)") }, trailingIcon = { MicrofonoCampo("Dictar precio") { VozObra.monto(it)?.let { valor -> precio = valor.toString() } } }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedButton(onClick = { mostrarCatalogo = !mostrarCatalogo }, modifier = Modifier.fillMaxWidth()) { Text(if (mostrarCatalogo) "Ocultar catálogo" else "Elegir material del catálogo") }
                        if (mostrarCatalogo) {
                            OutlinedTextField(buscar, { buscar = it }, label = { Text("Buscar material") }, modifier = Modifier.fillMaxWidth())
                            val encontrados = precios.keys.filter { buscar.isBlank() || it.contains(buscar, true) }.sortedWith(compareBy<String> { categorias[it] != area.categoria }.thenBy { it }).take(20)
                            encontrados.forEach { nombre ->
                                TextButton(onClick = { descripcion = nombre; tipo = TipoPartida.MATERIAL; unidad = unidades[nombre] ?: "unidad"; precio = (precios[nombre] ?: 0).toString(); mostrarCatalogo = false }) { Text(nombre + " · " + formatoCLP(precios[nombre] ?: 0)) }
                            }
                        }
                        Text("Subtotal: " + (costo?.let { formatoCLP(it) } ?: "—"), color = AccentGreen, fontWeight = FontWeight.Bold)
                        Text("Si el precio incluye materiales e instalación, selecciona Servicio completo.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            if (area != null && servicio.isNotBlank()) Button(onClick = {
                when {
                    descripcion.isBlank() || unidad.isBlank() -> error = "Completa descripción y unidad."
                    costo == null || q == null -> error = "Revisa cantidad y precio."
                    totalInicial + agregadoTotal + costo > Int.MAX_VALUE -> error = "El total supera el límite admitido."
                    else -> {
                        val cantidadTexto = java.math.BigDecimal.valueOf(q).stripTrailingZeros().toPlainString()
                        val limpio = descripcion.trim().replace(" / ", " - ")
                        onAgregar(MaterialItem(area.nombre + " / " + servicio + " / " + limpio, cantidadTexto + " " + unidad.trim(), p!!, costo, tipo))
                        agregadas++; agregadoTotal += costo.toLong()
                        servicio = ""; descripcion = ""; cantidad = "1"; unidad = "servicio"; precio = ""; error = ""; mostrarCatalogo = false
                    }
                }
            }) { Text("Agregar partida") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text(if (agregadas > 0) "Listo" else "Cerrar") } }
    )
}
