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
    var registros by remember {mutableStateOf(runCatching { JSONArray(prefs.getString("cubicaciones_v1","[]")) }.getOrDefault(JSONArray()))}
    val actual=ficha
    val valores=remember(actual){mutableStateListOf<String>().apply {actual?.campos?.forEach {add(it.inicial)}}}
    val guiaRestaurada=restaurar
    LaunchedEffect(actual,restaurar) { val j=restaurar; if(actual!=null && j!=null && j.optString("tipo")==actual.nombre){val a=j.optJSONArray("valores"); actual.campos.forEachIndexed { i, campo -> val anterior=a?.optString(i)?.takeIf{it.isNotBlank()} ?: j.optString("texto").lineSequence().firstOrNull{it.startsWith(campo.nombre+": ")}?.substringAfter(": "); if(anterior!=null) valores[i]=anterior }; restaurar=null} }
    val guia=remember(actual){EstadoGuiado(actual?.nombre.orEmpty())}
    var avanzado by remember(actual){mutableStateOf(false)}
    LaunchedEffect(actual,guiaRestaurada){if(actual!=null&&guiaRestaurada!=null){val j=guiaRestaurada.optJSONObject("guia");if(j!=null)guia.cargar(j) else guia.directo=true}}
    val tipo=tipoGuiado(actual?.nombre.orEmpty())
    val calculados=valores.toMutableList().apply {if(isNotEmpty() && tipo in listOf("volumen","superficie") && !guia.directo)this[0]=guia.valor()?.let{numeroGeo(it)}?:""}
    val resultado=actual?.let {Cubicaciones.evaluar(it,calculados)}
    val texto=if(actual!=null && resultado!=null) buildString {appendLine("KIMORA · "+actual.nombre);actual.campos.forEachIndexed {i,c->appendLine(c.nombre+": "+calculados[i])};appendLine("RESULTADOS");resultado.forEach {appendLine(it.nombre+": "+numeroCubicacion(it.cantidad)+" "+it.unidad)};appendLine(actual.nota)} else ""
    val exportar=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {uri->
        if(uri!=null && texto.isNotBlank()) aviso=runCatching {
            val pdf=android.graphics.pdf.PdfDocument()
            try {val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{textSize=11f};var pagina=pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,1).create());var y=40f;var num=1
                texto.lines().forEach {line->var resto=line;do {if(y>800){pdf.finishPage(pagina);num++;pagina=pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,num).create());y=40f};val n=paint.breakText(resto,true,515f,null).coerceAtLeast(1).coerceAtMost(resto.length);pagina.canvas.drawText(resto.take(n),40f,y,paint);resto=resto.drop(n);y+=17f}while(resto.isNotEmpty())};pdf.finishPage(pagina);context.contentResolver.openOutputStream(uri)?.use {pdf.writeTo(it)}?:error("No se pudo guardar")
            }finally{pdf.close()};"PDF guardado"
        }.getOrElse{"Error al guardar PDF"}
    }
    fun volver(){ficha=null;historial=true;aviso="";onInicio()}
    BackHandler(enabled=actual!=null){volver()}
    LazyColumn(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        item {Row(verticalAlignment=Alignment.CenterVertically){if(actual!=null||historial)IconButton(onClick={volver()}){Icon(Icons.Default.ArrowBack,"Volver")};Text(actual?.nombre?:if(historial)"Cálculos guardados" else "Calculadora de materiales",fontWeight=FontWeight.Bold,fontSize=21.sp,color=TextMain)}}
        if(actual==null){
            item {Text("Historial de cubicaciones guardadas.",color=TextMuted);BotonVoz("Buscar cálculo por voz",{t->val normal=VozObra.normalizar(t);val elegido=Cubicaciones.fichas.firstOrNull{normal.contains(VozObra.normalizar(it.nombre))};if(elegido!=null){ficha=elegido;historial=false;onSeleccionar(elegido.nombre)}else aviso="No se encontró el tipo de cálculo."},Modifier.fillMaxWidth())}

            val lista=(0 until registros.length()).mapNotNull{registros.optJSONObject(it)}.reversed()
            items(lista){j->Card(onClick={val f=Cubicaciones.fichas.find{it.nombre==j.optString("tipo")};if(f!=null){restaurar=j;ficha=f;historial=false;onSeleccionar(f.nombre)}},modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text(j.optString("tipo"),fontWeight=FontWeight.Bold);Text(j.optString("texto").lineSequence().drop(1).take(3).joinToString("\n"),fontSize=12.sp);Text("Abrir cálculo",color=AccentGreen,fontSize=12.sp)}}}
            if(lista.isEmpty())item{Text("Aún no hay cálculos guardados.")}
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
            item {Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=resultado!=null,onClick={val nuevo=JSONArray(registros.toString());nuevo.put(JSONObject().put("tipo",actual.nombre).put("texto",texto).put("valores",JSONArray(calculados)).put("guia",guia.json()).put("fecha",System.currentTimeMillis()));registros=nuevo;prefs.edit().putString("cubicaciones_v1",nuevo.toString()).apply();aviso="Cálculo guardado"},modifier=Modifier.weight(1f)){Text("Guardar")};OutlinedButton(enabled=resultado!=null,onClick={context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,texto)},"Compartir cálculo"))},modifier=Modifier.weight(1f)){Text("Compartir")}};OutlinedButton(enabled=resultado!=null,onClick={exportar.launch("Cubicacion_"+actual.nombre+".pdf")},modifier=Modifier.fillMaxWidth()){Text("Exportar PDF")};OutlinedButton(enabled=resultado!=null,onClick={resultado?.let{onPresupuesto(it,actual.nombre)}},modifier=Modifier.fillMaxWidth()){Text("Agregar a presupuesto (opcional)")}}
        }
        if(aviso.isNotBlank())item{Text(aviso,color=AccentAmber)}
    }
}
