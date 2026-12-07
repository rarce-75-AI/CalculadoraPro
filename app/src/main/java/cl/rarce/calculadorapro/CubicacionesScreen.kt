package cl.rarce.calculadorapro

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private fun numeroCubicacion(n:Double)=java.text.NumberFormat.getNumberInstance(java.util.Locale("es","CL")).apply { maximumFractionDigits=3 }.format(n)
@Composable
fun TarjetasCubicacion(onElegir:(String)->Unit) {
    val iconos=listOf(Icons.Default.Layers,Icons.Default.ViewAgenda,Icons.Default.Inventory,Icons.Default.GridOn,Icons.Default.ViewModule,Icons.Default.FormatPaint,Icons.Default.Wallpaper,Icons.Default.Home,Icons.Default.Layers,Icons.Default.Construction,Icons.Default.Landscape,Icons.Default.Straighten,Icons.Default.WaterDrop,Icons.Default.CropSquare,Icons.Default.Circle)
    val nombres=listOf("Hormigón","Radier","Mortero","Cerámica","Albañilería","Pintura","Tabiques","Techumbre","Piso flotante","Excavaciones","Áridos","Madera","Impermeab.","Vol. rectangular","Vol. cilíndrico")
    Cubicaciones.fichas.withIndex().toList().chunked(3).forEach { fila ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            fila.forEach { (i,ficha) ->
                Card(onClick={onElegir(ficha.nombre)},modifier=Modifier.weight(1f).heightIn(min=76.dp),colors=CardDefaults.cardColors(containerColor=BgCard)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Icon(iconos[i],ficha.nombre,tint=AccentGreen,modifier=Modifier.size(25.dp))
                        Text(nombres[i],fontWeight=FontWeight.Medium,color=TextMain,fontSize=12.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,maxLines=2)
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
    }
}
@Composable
fun CubicacionesScreen(inicial:String,onSeleccionar:(String)->Unit,onPresupuesto:(List<ResultadoCubicacion>,String)->Unit,onConfigurador:()->Unit,onInicio:()->Unit) {
    val context=LocalContext.current
    val prefs=remember {context.getSharedPreferences("calculadora_pro_v2",android.content.Context.MODE_PRIVATE)}
    var ficha by remember(inicial) {mutableStateOf(Cubicaciones.fichas.find {it.nombre==inicial})}
    var historial by remember(inicial) {mutableStateOf(inicial.isBlank())}
    var restaurar by remember {mutableStateOf<JSONObject?>(null)}
    var aviso by remember {mutableStateOf("")}
    var nombreGuardado by remember {mutableStateOf("")}
    var idGuardado by remember {mutableStateOf("")}
    var dialogoGuardar by remember {mutableStateOf(false)}
    var nombreBorrador by remember {mutableStateOf("")}
    var buscar by remember {mutableStateOf("")}
    var eliminar by remember {mutableStateOf<JSONObject?>(null)}
    var registros by remember {mutableStateOf(runCatching { JSONArray(prefs.getString("cubicaciones_v1","[]")) }.getOrDefault(JSONArray()))}
    val actual=ficha
    val valores=remember(actual){mutableStateListOf<String>().apply {actual?.campos?.forEach {add(it.inicial)}}}
    val guia=remember(actual){EstadoGuiado(actual?.nombre.orEmpty())}
    var avanzado by remember(actual){mutableStateOf(false)}
    LaunchedEffect(actual,restaurar) {
        val j=restaurar
        if(actual!=null&&j!=null&&j.optString("tipo")==actual.nombre){
            val a=j.optJSONArray("valores")
            actual.campos.forEachIndexed{i,c->val v=a?.optString(i)?.takeIf{it.isNotBlank()}?:j.optString("texto").lineSequence().firstOrNull{it.startsWith(c.nombre+": ")}?.substringAfter(": ");if(v!=null)valores[i]=v}
            j.optJSONObject("guia")?.let{guia.cargar(it)}?:run{guia.directo=true}
            nombreGuardado=j.optString("nombre",actual.nombre)
            idGuardado=j.optString("id","legacy-"+j.optLong("fecha"))
            restaurar=null
        }
    }
    val tipo=tipoGuiado(actual?.nombre.orEmpty())
    val calculados=valores.toMutableList().apply {if(isNotEmpty() && tipo in listOf("volumen","superficie") && !guia.directo)this[0]=guia.valor()?.let{numeroGeo(it)}?:""}
    val resultado=actual?.let {Cubicaciones.evaluar(it,calculados)}
    val texto=if(actual!=null && resultado!=null) buildString {appendLine("KIMORA · "+actual.nombre);if(nombreGuardado.isNotBlank())appendLine("Nombre: "+nombreGuardado);if(!guia.directo&&tipo in listOf("volumen","superficie")){guia.superficies.forEachIndexed{i,m->appendLine(m.nombre+" "+(i+1)+": "+m.largo+" "+m.unidadL+" × "+m.ancho+" "+m.unidadA)};guia.vanos.forEach{m->appendLine("Descuento "+m.nombre+": "+m.largo+" "+m.unidadL+" × "+m.ancho+" "+m.unidadA)}};actual.campos.forEachIndexed {i,c->appendLine(c.nombre+": "+calculados[i])};appendLine("RESULTADOS");resultado.forEach {appendLine(it.nombre+": "+numeroCubicacion(it.cantidad)+" "+it.unidad)};appendLine(actual.nota)} else ""
    val exportar=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {uri->
        if(uri!=null && texto.isNotBlank()) aviso=runCatching {
            val pdf=android.graphics.pdf.PdfDocument()
            try {val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{textSize=11f};var pagina=pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,1).create());var y=40f;var num=1
                texto.lines().forEach {line->var resto=line;do {if(y>800){pdf.finishPage(pagina);num++;pagina=pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,num).create());y=40f};val n=paint.breakText(resto,true,515f,null).coerceAtLeast(1).coerceAtMost(resto.length);pagina.canvas.drawText(resto.take(n),40f,y,paint);resto=resto.drop(n);y+=17f}while(resto.isNotEmpty())};pdf.finishPage(pagina);context.contentResolver.openOutputStream(uri)?.use {pdf.writeTo(it)}?:error("No se pudo guardar")
            }finally{pdf.close()};"PDF guardado"
        }.getOrElse{"Error al guardar PDF"}
    }
    fun volver(){ficha=null;historial=true;aviso="";nombreGuardado="";idGuardado="";onInicio()}
    fun verGuardados(){ficha=null;historial=true;nombreGuardado="";idGuardado="";onSeleccionar("")}
    fun guardar(nombre:String,copia:Boolean=false){
        val f=actual?:return
        if(resultado==null||nombre.trim().isBlank())return
        val id=if(copia||idGuardado.isBlank())java.util.UUID.randomUUID().toString() else idGuardado
        val nuevo=JSONArray()
        for(i in 0 until registros.length()){val j=registros.optJSONObject(i)?:continue;if(j.optString("id","legacy-"+j.optLong("fecha"))!=id)nuevo.put(j)}
        nuevo.put(JSONObject().put("id",id).put("nombre",nombre.trim()).put("tipo",f.nombre).put("texto",texto.lineSequence().filterNot{it.startsWith("Nombre: ")}.toMutableList().apply{add(1,"Nombre: "+nombre.trim())}.joinToString("\n")).put("valores",JSONArray(calculados)).put("guia",guia.json()).put("fecha",System.currentTimeMillis()))
        if(prefs.edit().putString("cubicaciones_v1",nuevo.toString()).commit()){registros=nuevo;idGuardado=id;nombreGuardado=nombre.trim();dialogoGuardar=false;aviso="Guardado en Historial: "+nombreGuardado}else aviso="No se pudo guardar. Inténtalo de nuevo."
    }
    if(dialogoGuardar)AlertDialog(onDismissRequest={dialogoGuardar=false},title={Text("Guardar cálculo")},text={Column{Text("Se guarda en Historial, sin agregarlo al presupuesto.");OutlinedTextField(nombreBorrador,{nombreBorrador=it},label={Text("Nombre del cálculo")},placeholder={Text("Ej. Pintura dormitorio Julio")},singleLine=true)}},confirmButton={TextButton(enabled=nombreBorrador.isNotBlank(),onClick={guardar(nombreBorrador)}){Text("Guardar")}},dismissButton={Row{if(idGuardado.isNotBlank())TextButton(enabled=nombreBorrador.isNotBlank(),onClick={guardar(nombreBorrador,true)}){Text("Guardar copia")};TextButton(onClick={dialogoGuardar=false}){Text("Cancelar")}}})
    eliminar?.let{j->AlertDialog(onDismissRequest={eliminar=null},title={Text("Eliminar cálculo guardado")},text={Text(j.optString("nombre",j.optString("tipo")))},confirmButton={TextButton(onClick={val nuevo=JSONArray();for(i in 0 until registros.length()){val r=registros.optJSONObject(i)?:continue;if(r.optString("id","legacy-"+r.optLong("fecha"))!=j.optString("id","legacy-"+j.optLong("fecha")))nuevo.put(r)};if(prefs.edit().putString("cubicaciones_v1",nuevo.toString()).commit())registros=nuevo else aviso="No se pudo eliminar";eliminar=null}){Text("Eliminar")}},dismissButton={TextButton(onClick={eliminar=null}){Text("Cancelar")}})}
    BackHandler(enabled=actual!=null){volver()}
    LazyColumn(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        item {Row(verticalAlignment=Alignment.CenterVertically){if(actual!=null||historial)IconButton(onClick={volver()}){Icon(Icons.Default.ArrowBack,"Volver")};Text(actual?.nombre?:if(historial)"Cálculos guardados" else "Calculadora de materiales",fontWeight=FontWeight.Bold,fontSize=21.sp,color=TextMain)}}
        if(actual==null){
            item {Text("Tus cálculos guardados, independientes de los presupuestos.",color=TextMuted);OutlinedTextField(buscar,{buscar=it},label={Text("Buscar por nombre o tipo")},modifier=Modifier.fillMaxWidth(),singleLine=true)}
            val lista=(0 until registros.length()).mapNotNull{registros.optJSONObject(it)}.reversed().filter{j->VozObra.normalizar(j.optString("nombre")+" "+j.optString("tipo")).contains(VozObra.normalizar(buscar))}
            items(lista){j->Card(onClick={val f=Cubicaciones.fichas.find{it.nombre==j.optString("tipo")};if(f!=null){restaurar=j;ficha=f;historial=false}},modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(j.optString("nombre").ifBlank{j.optString("tipo")+" · "+java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",java.util.Locale("es","CL")).format(java.util.Date(j.optLong("fecha")))},fontWeight=FontWeight.Bold);Text(j.optString("tipo")+" · "+java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",java.util.Locale("es","CL")).format(java.util.Date(j.optLong("fecha"))),fontSize=12.sp,color=TextMuted)};IconButton(onClick={eliminar=j}){Icon(Icons.Default.DeleteOutline,"Eliminar cálculo")};Icon(Icons.Default.ChevronRight,"Abrir cálculo")}}}
            if(lista.isEmpty())item{Text(if(buscar.isBlank())"Aún no hay cálculos guardados." else "No se encontraron cálculos.")}
            item {OutlinedButton(onClick=onInicio,modifier=Modifier.fillMaxWidth()){Text("Nuevo cálculo")}}
        }else if(actual!=null){
            val inicioAvanzado=when(tipo){"volumen","superficie"->1;"medidas"->when(actual.nombre){"Radier","Excavaciones","Volumen rectangular"->3;"Madera"->4;else->2};else->0}
            item {
                if(tipo=="volumen"||tipo=="superficie")EntradaGuiada(guia,valores[0],{valores[0]=it})
                else if(tipo=="medidas")CamposCompactos(actual,valores,{i,v->valores[i]=v},guia)
                if(inicioAvanzado<actual.campos.size)OutlinedButton(onClick={avanzado=!avanzado},modifier=Modifier.fillMaxWidth()){Text(if(avanzado)"Ocultar parámetros técnicos" else "Ajustar rendimientos y materiales")}
            }
            if(avanzado||inicioAvanzado==0)items((actual.campos.size-inicioAvanzado).coerceAtLeast(0)){j->val i=j+inicioAvanzado;OutlinedTextField(valores[i],{valores[i]=it},label={Text(actual.campos[i].nombre)},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))}
            item {if(resultado==null)Text("Revisa los valores ingresados.",color=AccentAmber)else Card(colors=CardDefaults.cardColors(containerColor=BgCard)){Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Materiales y cantidades",fontWeight=FontWeight.Bold);resultado.forEach{r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(r.nombre,Modifier.weight(1f));Text(numeroCubicacion(r.cantidad)+" "+r.unidad,color=AccentGreen,fontWeight=FontWeight.Bold)}}}}}
            item {if(actual.nota.isNotBlank())Text(actual.nota,color=TextMuted,fontSize=12.sp)}
            item {Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=resultado!=null,onClick={nombreBorrador=nombreGuardado.ifBlank{actual.nombre+" "+java.text.SimpleDateFormat("dd/MM/yyyy",java.util.Locale("es","CL")).format(java.util.Date())};dialogoGuardar=true},modifier=Modifier.weight(1f)){Text("Guardar como")};OutlinedButton(enabled=resultado!=null,onClick={context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,texto)},"Compartir cálculo"))},modifier=Modifier.weight(1f)){Text("Compartir")}};OutlinedButton(enabled=resultado!=null,onClick={exportar.launch("Cubicacion_"+actual.nombre+".pdf")},modifier=Modifier.fillMaxWidth()){Text("Exportar PDF")};OutlinedButton(enabled=resultado!=null,onClick={resultado?.let{onPresupuesto(it,actual.nombre)}},modifier=Modifier.fillMaxWidth()){Text("Agregar a presupuesto (opcional)")};OutlinedButton(onClick={verGuardados()},modifier=Modifier.fillMaxWidth()){Text("Ver cálculos guardados (Historial)")}}
        }
        if(aviso.isNotBlank())item{Text(aviso,color=AccentAmber)}
    }
}
