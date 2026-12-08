package cl.rarce.calculadorapro

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ControlObra(
    val presupuestoId: Long,
    val fechaInicio: String,
    val diasPlazo: Int,
    val anticipoPorcentaje: Int,
    val estado: String = "En ejecución",
    val avanceFisico: Int = 0
)

private fun formatoMontoObra(v: Long): String =
    "$" + java.text.NumberFormat.getNumberInstance(Locale("es", "CL")).format(v) + " CLP"

private fun hoyObra(): String =
    SimpleDateFormat("dd/MM/yyyy", Locale("es", "CL")).format(Date())

private fun fechaObraValida(valor: String): Date? = FechasObra.parsear(valor)

private fun fechaTerminoObra(inicio: String, dias: Int): String =
    FechasObra.termino(inicio, dias) ?: "Fecha inválida"

private fun diasRestantesObra(inicio: String, dias: Int): Long? =
    FechasObra.diasRestantes(inicio, dias, hoyObra())

fun cargarControlObras(context: Context): List<ControlObra> = runCatching {
    val raw = context.getSharedPreferences("calculadora_pro_v2", Context.MODE_PRIVATE)
        .getString("control_obras_v1", "[]") ?: "[]"
    val a = JSONArray(raw)
    (0 until a.length()).map { i ->
        val j = a.getJSONObject(i)
        ControlObra(j.getLong("presupuestoId"), j.getString("fechaInicio"),
            j.getInt("diasPlazo"), j.getInt("anticipoPorcentaje"),
            j.optString("estado", "En ejecución"),
            j.optInt("avanceFisico", 0).coerceIn(0, 100))
    }
}.getOrDefault(emptyList())

private fun persistirControlObras(context: Context, obras: List<ControlObra>) {
    val a = JSONArray()
    obras.forEach { obra ->
        a.put(JSONObject().apply {
            put("presupuestoId", obra.presupuestoId)
            put("fechaInicio", obra.fechaInicio)
            put("diasPlazo", obra.diasPlazo)
            put("anticipoPorcentaje", obra.anticipoPorcentaje)
            put("estado", obra.estado)
            put("avanceFisico", obra.avanceFisico)
        })
    }
    context.getSharedPreferences("calculadora_pro_v2", Context.MODE_PRIVATE).edit()
        .putString("control_obras_v1", a.toString()).apply()
}

fun presupuestoConObraIniciada(context: Context, presupuestoId: Long): Boolean =
    cargarControlObras(context).any { it.presupuestoId == presupuestoId }

/** Elimina solo el vínculo de obra; el presupuesto y sus partidas permanecen intactos. */
fun eliminarObraRegistrada(context: Context, presupuestoId: Long) {
    val otras = cargarControlObras(context).filterNot { it.presupuestoId == presupuestoId }
    persistirControlObras(context, otras)
    val prefs = context.getSharedPreferences("calculadora_pro_v2", Context.MODE_PRIVATE)
    if (prefs.getLong("finanzas_obra_seleccionada", 0L) == presupuestoId) {
        prefs.edit().putLong("finanzas_obra_seleccionada", 0L).apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanzasPorObraScreen(
    filtroInicial: String = "",
    mostrarListadoInicial: Boolean = false,
    presupuestos: List<PresupuestoGuardado>,
    movimientos: MutableList<MovimientoObra>
) {
    val context = LocalContext.current
    val controles = remember {
        mutableStateListOf<ControlObra>().apply { addAll(cargarControlObras(context)) }
    }
    val activas = controles.mapNotNull { control ->
        presupuestos.find { it.id == control.presupuestoId }?.let { it to control }
    }
    val prefsVista = remember(context) {
        context.getSharedPreferences("calculadora_pro_v2", Context.MODE_PRIVATE)
    }
    var obraSeleccionadaId by remember {
        mutableLongStateOf(prefsVista.getLong("finanzas_obra_seleccionada", 0L))
    }
    LaunchedEffect(obraSeleccionadaId) {
        prefsVista.edit().putLong("finanzas_obra_seleccionada", obraSeleccionadaId).apply()
    }
    val activa = activas.find { it.first.id == obraSeleccionadaId }
    var abrirSelector by remember { mutableStateOf(false) }
    var filtroListado by remember { mutableStateOf(filtroInicial) }
    var filtroMenu by remember { mutableStateOf(false) }
    var abiertas by remember { mutableStateOf(setOf<Long>()) }
    var categoriaGasto by remember { mutableStateOf("Gasto") }
    var mostrarConfig by remember { mutableStateOf(false) }
    var mostrarMovimiento by remember { mutableStateOf(false) }
    var mostrarBoleta by remember { mutableStateOf(false) }
    var verBoleta by remember { mutableStateOf<String?>(null) }
    var vozTexto by remember { mutableStateOf("") }
    var mostrarConfirmacionEliminar by remember { mutableStateOf<Long?>(null) }
    var obraAEliminar by remember { mutableStateOf<Long?>(null) }
    var aviso by remember { mutableStateOf("") }
    var presupuestoElegidoId by remember { mutableLongStateOf(0L) }
    var fechaInput by remember { mutableStateOf(hoyObra()) }
    var plazoInput by remember { mutableStateOf("14") }
    var anticipoInput by remember { mutableStateOf("25") }
    var estadoInput by remember { mutableStateOf("En ejecución") }
    var avanceInput by remember { mutableStateOf("0") }
    var descripcionInput by remember { mutableStateOf("") }
    var montoInput by remember { mutableStateOf("") }
    var ingresoInput by remember { mutableStateOf(true) }
    var tipoIngreso by remember { mutableStateOf("Abono cliente") }
    var anticipoRecibido by remember { mutableStateOf(false) }
    var finalizar by remember { mutableStateOf(false) }
    var mostrarCondiciones by remember { mutableStateOf(false) }
    var mostrarMovimientos by remember { mutableStateOf(false) }
    var cobrarAlFinalizar by remember { mutableStateOf(false) }
    var verPresupuesto by remember { mutableStateOf(false) }
    var mostrarLegado by remember { mutableStateOf(false) }
    val seleccionado = presupuestos.find { it.id == obraSeleccionadaId }
    val listaEstado = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(obraSeleccionadaId) { listaEstado.scrollToItem(0) }
    androidx.activity.compose.BackHandler(enabled = seleccionado != null) { obraSeleccionadaId = 0L }

    val movimientosFiltrados = if (obraSeleccionadaId == 0L) movimientos.toList()
        else movimientos.filter { it.obraId == obraSeleccionadaId }
    val ingresos = movimientosFiltrados.filter { it.esIngreso }.sumOf { it.monto.toLong() }
    val gastos = movimientosFiltrados.filter { !it.esIngreso }.sumOf { it.monto.toLong() }
    val saldo = ingresos - gastos
    val presupuestado = if (activa != null) activa.first.total
        else activas.sumOf { it.first.total }
    val cobrado = if (activa != null) ingresos
        else movimientos.filter { it.esIngreso && it.obraId != 0L && controles.any { o -> o.presupuestoId == it.obraId } }
            .sumOf { it.monto.toLong() }
    val pendiente = if (activa != null) (presupuestado - cobrado).coerceAtLeast(0L) else activas.sumOf { (p, _) -> saldoContrato(p.total, movimientos.filter { it.obraId == p.id && it.esIngreso }.sumOf { it.monto.toLong() }) }

    fun guardarControl() {
        val p = presupuestos.find { it.id == presupuestoElegidoId }
        val plazo = plazoInput.toIntOrNull()
        val anticipo = anticipoInput.toIntOrNull()
        val avance = avanceInput.toIntOrNull()
        when {
            p == null -> aviso = "Elige un presupuesto guardado."
            fechaObraValida(fechaInput) == null -> aviso = "Fecha inválida. Usa DD/MM/AAAA."
            plazo == null || plazo <= 0 || plazo > 3650 -> aviso = "Plazo inválido (1 a 3650 días)."
            anticipo == null || anticipo !in 0..100 -> aviso = "Anticipo debe estar entre 0% y 100%."
            avance == null || avance !in 0..100 -> aviso = "Avance físico debe estar entre 0% y 100%."
            else -> {
                val nuevaObra = controles.none { it.presupuestoId == p.id }
                val montoAnticipo = (p.total * anticipo!! / 100L)
                if (nuevaObra && anticipoRecibido && montoAnticipo > Int.MAX_VALUE) {
                    aviso = "Anticipo demasiado alto para registrarlo. Revisa el monto."
                } else {
                    controles.removeAll { it.presupuestoId == p.id }
                    controles.add(ControlObra(p.id, fechaInput, plazo!!, anticipo!!, estadoInput, avance!!))
                    persistirControlObras(context, controles)
                    if (nuevaObra && anticipoRecibido && montoAnticipo > 0) {
                        movimientos.add(0, MovimientoObra(
                            id = siguienteIdMovimiento(movimientos),
                            titulo = "Anticipo inicial ${anticipo}%",
                            categoria = "Anticipo",
                            monto = montoAnticipo.toInt(),
                            esIngreso = true,
                            obraId = p.id
                        ))
                    }
                    obraSeleccionadaId = p.id
                    mostrarConfig = false
                    aviso = when {
                        !nuevaObra -> "Condiciones de obra actualizadas; no se creó un nuevo cobro."
                        anticipoRecibido && montoAnticipo > 0 ->
                            "Obra iniciada. Anticipo recibido y registrado: " + formatoMontoObra(montoAnticipo)
                        else -> "Obra iniciada sin anticipo recibido."
                    }
                }
            }
        }
    }

    LazyColumn(
        state = listaEstado,
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (seleccionado != null) IconButton(onClick = { obraSeleccionadaId = 0L }) { Icon(Icons.Default.ArrowBack, "Volver a trabajos") }
                Column(Modifier.weight(1f)) {
                    Text(if (seleccionado == null) "Mis obras" else seleccionado.partidas.firstOrNull()?.nombre?.split(" / ")?.getOrNull(1) ?: seleccionado.obra.ifBlank { seleccionado.cliente }, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    Text(if (seleccionado == null) "Control de trabajos, cobros y gastos" else seleccionado.cliente + " · " + seleccionado.obra, color = TextMuted, fontSize = 12.sp)
                }
            }
            if (aviso.isNotBlank()) Text(aviso, color = AccentAmber, fontSize = 12.sp)
        }
        if (seleccionado == null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = BgCard)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Saldo de caja: " + formatoMontoObra(saldo), fontWeight = FontWeight.Bold, color = AccentGreen)
                        Text("Cobros: " + formatoMontoObra(ingresos) + " · Gastos: " + formatoMontoObra(gastos), fontSize = 12.sp, color = TextMuted)
                        Text("Contratos por cobrar: " + formatoMontoObra(pendiente), color = AccentAmber, fontSize = 12.sp)
                    }
                }
                Text("Activas: "+controles.count{it.estado!="Terminada"}+" · Terminadas: "+controles.count{it.estado=="Terminada"}+" · Sin iniciar: "+presupuestos.count{p->controles.none{it.presupuestoId==p.id}},fontSize=12.sp,color=TextMuted)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Listado de obras", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { filtroMenu = true }) { Text(filtroListado.ifBlank { "Todos" }); Icon(Icons.Default.ExpandMore, null) }
                        DropdownMenu(expanded = filtroMenu, onDismissRequest = { filtroMenu = false }) {
                            listOf("", "Pendientes", "Activas", "Terminadas", "Por cobrar").forEach { filtro ->
                                DropdownMenuItem(text = { Text(filtro.ifBlank { "Todos" }) }, onClick = { filtroListado = filtro; filtroMenu = false })
                            }
                        }
                    }
                }
            }
            val lista = presupuestos.filter { p ->
                val c = controles.find { it.presupuestoId == p.id }
                val pagado = movimientos.filter { it.obraId == p.id && it.esIngreso }.sumOf { it.monto.toLong() }
                when (filtroListado) {
                    "Pendientes" -> c == null
                    "Activas" -> c != null && c.estado != "Terminada"
                    "Terminadas" -> c?.estado == "Terminada"
                    "Por cobrar" -> c != null && saldoContrato(p.total, pagado) > 0
                    else -> true
                }
            }
            items(lista, key = { it.id }) { p ->
                val c = controles.find { it.presupuestoId == p.id }
                val pagado = movimientos.filter { it.obraId == p.id && it.esIngreso }.sumOf { it.monto.toLong() }
                val titulo = p.partidas.firstOrNull()?.nombre?.split(" / ")?.take(2)?.joinToString(" · ") ?: "Presupuesto"
                val abierta = p.id in abiertas
                val egresos = movimientos.filter { it.obraId == p.id && !it.esIngreso }.sumOf { it.monto.toLong() }
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = BgCard)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth().clickable { abiertas = if (abierta) abiertas - p.id else abiertas + p.id }, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(titulo.substringAfterLast(" · "), fontWeight = FontWeight.Bold, color = TextMain, fontSize = 14.sp)
                                Text(p.cliente, fontSize = 12.sp, color = TextMuted)
                                Text(c?.estado ?: "Sin iniciar", color = if (c == null) AccentAmber else AccentGreen, fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatoMontoObra(p.total), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (c != null) Text("Pendiente: " + formatoMontoObra(saldoContrato(p.total,pagado)), fontSize = 10.sp, color = AccentAmber)
                            }
                            Icon(if (abierta) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (abierta) "Contraer obra" else "Desplegar obra")
                        }
                        if (abierta) {
                            Divider()
                            Text(titulo + " · " + p.obra, color = TextMuted, fontSize = 12.sp)
                            if (c != null) {
                                Text("Cobrado: " + formatoMontoObra(pagado) + " · Gastos: " + formatoMontoObra(egresos), fontSize = 12.sp)
                                Text("Avance físico: " + c.avanceFisico + "%", fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { obraSeleccionadaId = p.id; aviso = "" }, modifier = Modifier.fillMaxWidth()) { Text(if (c == null) "Ver e iniciar trabajo" else "Gestionar obra") }
                        }
                    }
                }
            }
            if (lista.isEmpty()) item { Text("No hay trabajos en esta categoría.", color = TextMuted) }
            if (movimientos.any { it.obraId == 0L }) item { TextButton(onClick = { mostrarLegado = !mostrarLegado }) { Text(if (mostrarLegado) "Ocultar movimientos sin obra" else "Ver movimientos antiguos sin obra") } }
        }
        if (seleccionado != null) item {
            val p = seleccionado
            val c = activa?.second
            Text(p.partidas.firstOrNull()?.nombre?.split(" / ")?.take(2)?.joinToString(" · ") ?: "Presupuesto", color = TextMuted)
            Card(colors = CardDefaults.cardColors(containerColor = BgCard)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(c?.estado ?: "Presupuesto sin iniciar", fontWeight = FontWeight.Bold, color = AccentGreen)
                    Text("Importe: " + formatoMontoObra(p.total), fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    if (c != null) {
                        Text("Cobrado: " + formatoMontoObra(ingresos) + " · Gastos: " + formatoMontoObra(gastos), fontSize = 12.sp)
                        Text("Pendiente: " + formatoMontoObra(saldoContrato(p.total, ingresos)), color = AccentAmber)
                        Text(if (ingresos >= p.total && p.total > 0) "Pagado" else if (ingresos > 0) "Pago parcial" else "Sin pago recibido", fontSize = 12.sp)
                    }
                }
            }
            if (c == null) Button(onClick = {
                presupuestoElegidoId = p.id; fechaInput = hoyObra(); plazoInput = "1"; anticipoInput = "0"; avanceInput = "0"; estadoInput = "En ejecución"; anticipoRecibido = false; aviso = ""; mostrarConfig = true
            }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PlayArrow, null); Text(" Iniciar trabajo") }
            else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { descripcionInput = "Abono del cliente"; montoInput = ""; ingresoInput = true; tipoIngreso = "Abono cliente"; vozTexto = ""; mostrarMovimiento = true }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Cobro") }
                    OutlinedButton(onClick = { descripcionInput = ""; montoInput = ""; ingresoInput = false; vozTexto = ""; categoriaGasto = "Gasto"; mostrarMovimiento = true }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Gasto") }
                }
                OutlinedButton(onClick = { mostrarBoleta = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.CameraAlt, null); Text(" Fotografiar boleta") }
                if (c.estado != "Terminada") {
                    Button(onClick = { cobrarAlFinalizar = false; finalizar = true }, modifier = Modifier.fillMaxWidth()) { Text("Finalizar trabajo") }

                }
            }
            OutlinedButton(onClick = { verPresupuesto = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Description, null); Text(" Ver presupuesto") }
        }
        if (activa != null) item { OutlinedButton(onClick={mostrarCondiciones=!mostrarCondiciones},modifier=Modifier.fillMaxWidth()){Text(if(mostrarCondiciones) "Ocultar plazos y avance" else "Plazos y avance")} }
        if (activa != null && mostrarCondiciones) item {
            val (presupuesto, control) = activa
            val faltanDias = diasRestantesObra(control.fechaInicio, control.diasPlazo)
            val anticipoExigido = presupuesto.total * control.anticipoPorcentaje / 100L
            val pagos = movimientos.filter { it.obraId == presupuesto.id && it.esIngreso }
                .sumOf { it.monto.toLong() }
            Card(colors = CardDefaults.cardColors(containerColor = BgCard)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Contrato y avance de pagos", fontWeight = FontWeight.Bold, color = TextMain)
                    Text("Cliente: " + presupuesto.cliente, color = TextMain)
                    Text("Inicio: " + control.fechaInicio + " · Plazo: " + control.diasPlazo + " días",
                        color = TextMuted, fontSize = 12.sp)
                    Text("Término previsto: " + fechaTerminoObra(control.fechaInicio, control.diasPlazo),
                        color = TextMain)
                    Text(when {
                        faltanDias == null -> "Revisar fecha de inicio"
                        faltanDias < 0 && control.estado != "Terminada" -> "Atraso: " + (-faltanDias) + " días"
                        control.estado == "Terminada" -> "Obra terminada"
                        else -> "Días restantes: $faltanDias"
                    }, color = if (faltanDias != null && faltanDias < 0 && control.estado != "Terminada") AccentRed else AccentGreen)
                    Text("Estado: " + control.estado, color = TextMuted, fontSize = 12.sp)
                    LinearProgressIndicator(progress = { control.avanceFisico / 100f },
                        modifier = Modifier.fillMaxWidth().height(7.dp), color = AccentGreen)
                    Text("Avance físico declarado: " + control.avanceFisico + "%",
                        color = TextMuted, fontSize = 12.sp)
                    HorizontalDivider(color = BorderSubtle)
                    Text("Anticipo pactado: " + control.anticipoPorcentaje + "% = " + formatoMontoObra(anticipoExigido),
                        color = TextMain)
                    Text("Cobros registrados: " + formatoMontoObra(pagos), color = AccentGreen)
                    Text(if (pagos < anticipoExigido) "Falta para cubrir anticipo: " +
                        formatoMontoObra(anticipoExigido - pagos) else "Anticipo cubierto por pagos registrados",
                        color = if (pagos < anticipoExigido) AccentAmber else AccentGreen)
                    Text(if (pagos >= presupuesto.total) "Pago total recibido" else
                        "Saldo pendiente del cliente: " + formatoMontoObra(presupuesto.total - pagos),
                        fontWeight = FontWeight.Bold, color = AccentAmber)
                    TextButton(onClick = {
                        presupuestoElegidoId = presupuesto.id
                        fechaInput = control.fechaInicio
                        plazoInput = control.diasPlazo.toString()
                        anticipoInput = control.anticipoPorcentaje.toString()
                        estadoInput = control.estado
                        avanceInput = control.avanceFisico.toString()
                        anticipoRecibido = false
                        mostrarConfig = true
                    }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = null,
                            modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar condiciones", fontSize = 12.sp)
                    }

                    TextButton(onClick = { obraAEliminar = presupuesto.id },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null,
                            modifier = Modifier.size(15.dp), tint = AccentRed)
                        Spacer(Modifier.width(4.dp))
                        Text("Eliminar obra", color = AccentRed, fontSize = 12.sp)
                    }
                }
            }
        }
        if (activa != null && mostrarCondiciones) item {
            Text("Gasto real acumulado: " + formatoMontoObra(gastos), color = TextMain)
            Text("Precio contratado menos gastos registrados: " + formatoMontoObra(activa.first.total - gastos), color = AccentGreen)
            Text("Resultado provisional; no es utilidad final ni reemplaza los costos presupuestados.", color = TextMuted, fontSize = 11.sp)
        }
        if (activa != null) item { OutlinedButton(onClick={mostrarMovimientos=!mostrarMovimientos},modifier=Modifier.fillMaxWidth()){Text(if(mostrarMovimientos) "Ocultar movimientos" else "Movimientos y comprobantes ("+movimientosFiltrados.size+")")} }
        if ((activa != null && mostrarMovimientos) || (seleccionado == null && mostrarLegado)) item {
            Text("Movimientos" + if (activa == null) " sin obra asignada" else " de esta obra",
                fontWeight = FontWeight.Bold, color = TextMain)
        }
        val visiblesMov = if (activa != null && mostrarMovimientos) movimientosFiltrados else if (seleccionado == null && mostrarLegado) movimientos.filter { it.obraId == 0L } else emptyList()
        if (activa != null && mostrarMovimientos && visiblesMov.isEmpty()) item {
            Text("Sin movimientos reales registrados.", color = TextMuted)
        }
        items(visiblesMov, key = { it.id }) { m ->
            val nombreObra = presupuestos.find { it.id == m.obraId }
                ?.let { it.obra.ifBlank { it.cliente } } ?: "Sin obra asignada"
            Card(colors = CardDefaults.cardColors(containerColor = BgCard)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.titulo, color = TextMain, fontWeight = FontWeight.SemiBold)
                        Text(nombreObra + " · " + m.categoria, color = TextMuted, fontSize = 11.sp)
                        if (m.comprobante.isNotBlank()) TextButton(onClick = { verBoleta = m.comprobante }) { Text("Ver boleta " + m.fechaComprobante) }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text((if (m.esIngreso) "+" else "-") + formatoMontoObra(m.monto.toLong()),
                            color = if (m.esIngreso) AccentGreen else AccentRed)
                        TextButton(onClick = { mostrarConfirmacionEliminar = m.id }) {
                            Text("Eliminar", color = AccentRed, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (abrirSelector) AlertDialog(
        onDismissRequest = { abrirSelector = false },
        title = { Text(if (filtroListado.isBlank()) "Seleccionar obra" else "Obras · " + filtroListado) },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (filtroListado.isBlank()) TextButton(onClick = { obraSeleccionadaId = 0L; abrirSelector = false }) { Text("Todas las obras · Resumen general") }
                val lista = activas.filter { (p, c) ->
                    when (filtroListado) {
                        "Activas" -> c.estado != "Terminada"
                        "Terminadas" -> c.estado == "Terminada"
                        "Por cobrar" -> p.total > movimientos.filter { it.obraId == p.id && it.esIngreso }.sumOf { it.monto.toLong() }
                        else -> true
                    }
                }
                lista.forEach { (p, c) ->
                    val cobros = movimientos.filter { it.obraId == p.id && it.esIngreso }.sumOf { it.monto.toLong() }
                    Card(onClick = { obraSeleccionadaId = p.id; abrirSelector = false }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(p.obra.ifBlank { p.cliente }, fontWeight = FontWeight.Bold)
                            Text(p.cliente + " · " + c.estado, fontSize = 12.sp)
                            Text("Presupuesto: " + formatoMontoObra(p.total), fontSize = 12.sp)
                            Text("Por cobrar: " + formatoMontoObra((p.total - cobros).coerceAtLeast(0L)), color = AccentAmber)
                        }
                    }
                }
                if (lista.isEmpty()) Text("No hay obras en esta categoría.")
            }
        },
        confirmButton = { TextButton(onClick = { abrirSelector = false }) { Text("Cerrar") } }
    )

    if (mostrarConfig) {
        val disponibles = presupuestos.filter { p ->
            controles.none { it.presupuestoId == p.id } || p.id == presupuestoElegidoId
        }
        AlertDialog(onDismissRequest = { mostrarConfig = false },
            title = { Text("Datos de la obra") },
            text = {
                Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val elegido = presupuestos.find { it.id == presupuestoElegidoId }
                    if (elegido != null) {
                        Text(elegido.cliente + " · " + elegido.obra, fontWeight = FontWeight.Bold)
                        Text("Importe: " + formatoMontoObra(elegido.total))
                    }
                    if (aviso.isNotBlank()) Text(aviso, color = AccentRed)
                    OutlinedTextField(fechaInput, { fechaInput = it },
                        label = { Text("Fecha de inicio DD/MM/AAAA") }, singleLine = true)
                    OutlinedTextField(plazoInput, { plazoInput = it },
                        label = { Text("Duración en días calendario") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(anticipoInput, { anticipoInput = it },
                        label = { Text("Anticipo pactado (%)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("0", "25", "50", "100").forEach { porcentaje ->
                            FilterChip(selected = anticipoInput == porcentaje,
                                onClick = { anticipoInput = porcentaje },
                                label = { Text("$porcentaje%") })
                        }
                    }
                    OutlinedTextField(avanceInput, { avanceInput = it },
                        label = { Text("Avance físico estimado (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Text("Estado de la obra:")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("En ejecución", "Terminada").forEach { st ->
                            FilterChip(selected = estadoInput == st,
                                onClick = { estadoInput = st },
                                label = { Text(if (st == "Terminada") "Terminada" else "Activa") })
                        }
                    }
                    if (controles.none { it.presupuestoId == presupuestoElegidoId }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = anticipoRecibido, onCheckedChange = { anticipoRecibido = it })
                            Text("Anticipo ya recibido: registrarlo al iniciar",
                                color = TextMain, fontSize = 12.sp)
                        }
                        val elegido = presupuestos.find { it.id == presupuestoElegidoId }
                        val porcentaje = anticipoInput.toIntOrNull()
                        if (elegido != null && porcentaje != null && porcentaje in 0..100) {
                            Text("Anticipo a registrar: " +
                                formatoMontoObra(elegido.total * porcentaje / 100L),
                                color = AccentGreen, fontSize = 12.sp)
                        }
                    }
                    Text("Marca el anticipo únicamente si el depósito fue recibido. Al editar una obra no se duplica.",
                        color = AccentAmber, fontSize = 11.sp)
                }
            },
            confirmButton = { Button(onClick = { guardarControl() }) { Text("Guardar obra") } },
            dismissButton = { TextButton(onClick = { mostrarConfig = false }) { Text("Cancelar") } }
        )
    }

    if (verPresupuesto && seleccionado != null) AlertDialog(onDismissRequest = { verPresupuesto = false }, title = { Text("Presupuesto · " + seleccionado.cliente) }, text = {
        Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(seleccionado.obra)
            seleccionado.partidas.forEach { item -> Text(item.nombre.substringAfterLast(" / ") + " · " + item.cantidad + " · " + formatoCLP(item.total)) }
            val r = resumirPartidas(seleccionado.partidas, seleccionado.manoDeObra)
            Text("Materiales: " + formatoCLPLargo(r.materiales)); Text("Mano de obra: " + formatoCLPLargo(r.mano)); Text("Servicios: " + formatoCLPLargo(r.servicios)); if (r.sinClasificar > 0) Text("Sin clasificar: " + formatoCLPLargo(r.sinClasificar))
            Text("Total: " + formatoCLPLargo(r.total), fontWeight = FontWeight.Bold)
        }
    }, confirmButton = { TextButton(onClick = { verPresupuesto = false }) { Text("Cerrar") } })
    if (finalizar && activa != null) {
        val (p, c) = activa
        val restante = saldoContrato(p.total, movimientos.filter { it.obraId == p.id && it.esIngreso }.sumOf { it.monto.toLong() })
        AlertDialog(onDismissRequest = { finalizar = false }, title = { Text(if (cobrarAlFinalizar) "Finalizar y cobrar" else "Finalizar trabajo") }, text = { Column { Text(p.cliente + " · " + p.obra); Text("Saldo pendiente: " + formatoMontoObra(restante)); if(restante>0) Row(verticalAlignment=Alignment.CenterVertically){Checkbox(checked=cobrarAlFinalizar,onCheckedChange={cobrarAlFinalizar=it});Text("Recibí efectivamente el saldo total")}; Text(if(cobrarAlFinalizar) "Se registrará el pago y finalizará el trabajo." else "Finalizar sin registrar otro pago.") } }, confirmButton = { Button(onClick = {
            if (cobrarAlFinalizar && restante > Int.MAX_VALUE) { aviso = "Monto fuera de rango"; finalizar = false } else {
                if (cobrarAlFinalizar && restante > 0) movimientos.add(0, MovimientoObra(siguienteIdMovimiento(movimientos), "Pago final", "Pago final", restante.toInt(), true, p.id))
                controles.removeAll { it.presupuestoId == p.id }; controles.add(c.copy(estado = "Terminada", avanceFisico = 100)); persistirControlObras(context, controles)
                finalizar = false; aviso = "Trabajo finalizado."
            }
        }) { Text("Confirmar") } }, dismissButton = { TextButton(onClick = { finalizar = false }) { Text("Cancelar") } })
    }
    if (mostrarBoleta && activa != null) CapturarBoleta(context, movimientos, { mostrarBoleta = false }) { detalle, monto, archivo, fecha ->
        movimientos.add(0, MovimientoObra(siguienteIdMovimiento(movimientos), detalle, "Gasto", monto, false, activa.first.id, archivo, fecha))
        mostrarBoleta = false; aviso = "Boleta asociada a la obra."
    }
    verBoleta?.let { nombre ->
        val bitmap = remember(nombre) { archivoBoleta(context, nombre)?.takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.path) } }
        AlertDialog(onDismissRequest = { verBoleta = null }, title = { Text("Comprobante") }, text = {
            if (bitmap != null) androidx.compose.foundation.Image(bitmap.asImageBitmap(), "Comprobante guardado", Modifier.fillMaxWidth().heightIn(max = 420.dp))
            else Text("Archivo no disponible.")
        }, confirmButton = { TextButton(onClick = { verBoleta = null }) { Text("Cerrar") } })
    }
    if (mostrarMovimiento && activa != null) {
        AlertDialog(onDismissRequest = { mostrarMovimiento = false },
            title = { Text("Movimiento · " + activa.first.cliente) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = ingresoInput,
                            onClick = { ingresoInput = true },
                            label = { Text("Cobro / abono") })
                        FilterChip(selected = !ingresoInput,
                            onClick = { ingresoInput = false },
                            label = { Text("Gasto") })
                    }
                    if (ingresoInput) {
                        Text("Tipo de pago", fontSize = 12.sp, color = TextMuted)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Anticipo", "Abono cliente", "Pago final").forEach { tipo ->
                                val texto = when (tipo) {
                                    "Abono cliente" -> "Abono"
                                    "Pago final" -> "Final"
                                    else -> "Anticipo"
                                }
                                FilterChip(
                                    selected = tipoIngreso == tipo,
                                    onClick = {
                                        tipoIngreso = tipo
                                        val pagado = movimientos.filter {
                                            it.obraId == activa.first.id && it.esIngreso
                                        }.sumOf { it.monto.toLong() }
                                        if (tipo == "Pago final") {
                                            montoInput = (activa.first.total - pagado).coerceAtLeast(0L).toString()
                                            descripcionInput = "Pago final de la obra"
                                        } else if (tipo == "Anticipo") {
                                            descripcionInput = "Anticipo / adelanto de obra"
                                        } else {
                                            descripcionInput = "Abono del cliente"
                                            montoInput = ""
                                        }
                                    },
                                    label = { Text(texto, fontSize = 11.sp, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    BotonVoz("Dictar movimiento", { vozTexto = it })
                    if (vozTexto.isNotBlank()) {
                        Text("Reconocido: " + vozTexto, color = TextMuted)
                        TextButton(onClick = {
                            val t = VozObra.normalizar(vozTexto)
                            if (listOf("gasto", "gaste", "compre", "pague").any { t.contains(it) }) ingresoInput = false
                            else if (listOf("recibi", "abono", "anticipo", "cobro").any { t.contains(it) }) {
                                ingresoInput = true; tipoIngreso = if (t.contains("anticipo")) "Anticipo" else "Abono cliente"
                            }
                            descripcionInput = vozTexto
                            val sugerencia = DictadoObra.partida(vozTexto)
                            if (!ingresoInput) categoriaGasto = sugerencia.categoria
                            montoInput = sugerencia.total?.toString() ?: ""
                            vozTexto = ""
                        }) { Text("Aplicar dictado") }
                    }
                    if (!ingresoInput) OutlinedTextField(categoriaGasto, { categoriaGasto = it }, label = { Text("Categoría del gasto") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(descripcionInput, { descripcionInput = it },
                        label = { Text("Detalle del movimiento") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(montoInput, { montoInput = it },
                        label = { Text(if (ingresoInput) "Monto efectivamente recibido (CLP)"
                            else "Monto efectivamente pagado (CLP)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    if (aviso.isNotBlank()) Text(aviso, color = AccentRed)
                    Text("El movimiento quedará asociado solo a esta obra.", color = TextMuted, fontSize = 11.sp)
                }
            },
            confirmButton = { Button(onClick = {
                val valor = montoInput.replace(".", "").replace("$", "").trim().toIntOrNull()
                if (valor == null || valor <= 0) {
                    aviso = "Ingresa un monto válido mayor que cero."
                } else if (ingresoInput && valor.toLong() > saldoContrato(activa.first.total, movimientos.filter { it.obraId == activa.first.id && it.esIngreso }.sumOf { it.monto.toLong() })) {
                    aviso = "El cobro supera el saldo pendiente. Revisa el monto."
                } else {
                    movimientos.add(0, MovimientoObra(
                        id = siguienteIdMovimiento(movimientos),
                        titulo = descripcionInput.ifBlank { if (ingresoInput) tipoIngreso else "Gasto de obra" },
                        categoria = if (ingresoInput) tipoIngreso else categoriaGasto,
                        monto = valor, esIngreso = ingresoInput, obraId = activa.first.id
                    ))
                    mostrarMovimiento = false
                    aviso = "Movimiento registrado en " + activa.first.obra.ifBlank { activa.first.cliente }
                }
            }) { Text("Guardar movimiento") } },
            dismissButton = { TextButton(onClick = { mostrarMovimiento = false }) { Text("Cancelar") } }
        )
    }
    obraAEliminar?.let { id ->
        val presupuesto = presupuestos.find { it.id == id }
        val movimientosObra = movimientos.filter { it.obraId == id }
        AlertDialog(
            onDismissRequest = { obraAEliminar = null },
            title = { Text("Eliminar obra y sus movimientos") },
            text = {
                Text("Se eliminará el control de la obra " +
                    (presupuesto?.obra?.ifBlank { presupuesto.cliente } ?: "") +
                    " y sus ${movimientosObra.size} movimientos financieros (abonos y gastos). " +
                    "Esta acción no se puede deshacer. El presupuesto original permanecerá guardado.")
            },
            confirmButton = {
                Button(onClick = {
                    movimientos.removeAll { it.obraId == id }
                    eliminarObraRegistrada(context, id)
                    controles.removeAll { it.presupuestoId == id }
                    obraSeleccionadaId = 0L
                    obraAEliminar = null
                    aviso = "Obra y sus movimientos eliminados. El presupuesto continúa disponible."
                }, colors = ButtonDefaults.buttonColors(containerColor = AccentRed)) {
                    Text("Eliminar definitivamente")
                }
            },
            dismissButton = { TextButton(onClick = { obraAEliminar = null }) { Text("Cancelar") } }
        )
    }
    mostrarConfirmacionEliminar?.let { id ->
        AlertDialog(onDismissRequest = { mostrarConfirmacionEliminar = null },
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("Esta acción cambiará el saldo real y el total abonado.") },
            confirmButton = { Button(onClick = {
                movimientos.removeAll { it.id == id }
                mostrarConfirmacionEliminar = null
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { mostrarConfirmacionEliminar = null }) {
                Text("Cancelar")
            } }
        )
    }
}
