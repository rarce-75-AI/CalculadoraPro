package cl.rarce.calculadorapro
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private fun fmtGeo(n:Double)=java.text.NumberFormat.getNumberInstance(java.util.Locale("es","CL")).apply{maximumFractionDigits=5}.format(n)
fun numeroGeo(n:Double)=java.math.BigDecimal.valueOf(n).stripTrailingZeros().toPlainString()
fun tipoGuiado(nombre:String):String=when(nombre){
    "Hormigón","Mortero"->"volumen"
    "Cerámica","Albañilería","Pintura","Áridos y rellenos","Impermeabilización"->"superficie"
    "Radier","Piso flotante","Tabiques","Techumbre","Excavaciones","Volumen rectangular","Volumen cilíndrico","Madera"->"medidas"
    else->""
}
class MedidaGuiada(a:String="",b:String="",nombre:String="Superficie") {
    var nombre by mutableStateOf(nombre)
    var largo by mutableStateOf(a)
    var ancho by mutableStateOf(b)
    var unidadL by mutableStateOf("m")
    var unidadA by mutableStateOf("m")
    fun area(forma:String="Rectángulo"):Double? {
        val l=GeometriaGuiada.metros(largo,unidadL)?:return null
        val w=if(forma=="Círculo")l else GeometriaGuiada.metros(ancho,unidadA)?:return null
        return GeometriaGuiada.superficie(forma,l,w)
    }
    fun json()=JSONObject().put("l",largo).put("a",ancho).put("ul",unidadL).put("ua",unidadA).put("nombre",nombre)
    companion object{fun leer(j:JSONObject)=MedidaGuiada(j.optString("l"),j.optString("a"),j.optString("nombre","Superficie")).apply{unidadL=j.optString("ul","m");unidadA=j.optString("ua","m")}}
}
class EstadoGuiado(val nombre:String){
    var directo by mutableStateOf(false)
    var forma by mutableStateOf("Rectángulo")
    var espesor by mutableStateOf("")
    var unidadE by mutableStateOf("cm")
    var sentido by mutableStateOf("Largo")
    val superficies=mutableStateListOf(MedidaGuiada(nombre=if(nombre=="Pintura"||nombre=="Albañilería")"Muro" else "Superficie"))
    val vanos=mutableStateListOf<MedidaGuiada>()
    fun valor():Double? {
        val areas=superficies.map{it.area(if(tipoGuiado(nombre)=="volumen")forma else "Rectángulo")?:return null}
        val descuentos=vanos.map{it.area()?:return null}
        val area=GeometriaGuiada.neta(areas,descuentos)?:return null
        return if(tipoGuiado(nombre)=="volumen")area*(GeometriaGuiada.metros(espesor,unidadE)?:return null) else area
    }
    fun json()=JSONObject().put("directo",directo).put("forma",forma).put("espesor",espesor).put("unidadE",unidadE).put("sentido",sentido).put("superficies",JSONArray(superficies.map{it.json()})).put("vanos",JSONArray(vanos.map{it.json()}))
    fun cargar(j:JSONObject){directo=j.optBoolean("directo");forma=j.optString("forma","Rectángulo");espesor=j.optString("espesor");unidadE=j.optString("unidadE","cm");sentido=j.optString("sentido","Largo");superficies.clear();vanos.clear();j.optJSONArray("superficies")?.let{a->for(i in 0 until a.length())superficies.add(MedidaGuiada.leer(a.getJSONObject(i)))};j.optJSONArray("vanos")?.let{a->for(i in 0 until a.length())vanos.add(MedidaGuiada.leer(a.getJSONObject(i)))};if(superficies.isEmpty())superficies.add(MedidaGuiada())}
}
@Composable
fun CampoMedida(label:String,valor:String,onValor:(String)->Unit,unidad:String,onUnidad:(String)->Unit,modifier:Modifier=Modifier){
    var menu by remember{mutableStateOf(false)}
    Column(modifier){
        Text(label,fontSize=12.sp,color=TextMuted)
        Row(verticalAlignment=Alignment.CenterVertically){
            OutlinedTextField(valor,onValor,modifier=Modifier.weight(1f),singleLine=true,placeholder={Text("0",fontSize=13.sp)},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            Box{TextButton(onClick={menu=true},contentPadding=PaddingValues(horizontal=6.dp)){Text(unidad+" ▾")};DropdownMenu(expanded=menu,onDismissRequest={menu=false}){listOf("m","cm","mm").forEach{u->DropdownMenuItem(text={Text(u)},onClick={onUnidad(u);menu=false})}}}
        }
    }
}
@Composable
fun EsquemaMedidas(nombre:String,forma:String="Rectángulo",sentido:String="Largo"){
    val color=AccentGreen
    val volumen=nombre in listOf("Hormigón","Mortero","Radier","Excavaciones","Volumen rectangular","Volumen cilíndrico","Madera")
    val circular=forma=="Círculo"||nombre=="Volumen cilíndrico"
    val muro=nombre in listOf("Pintura","Albañilería","Tabiques")
    Card(colors=CardDefaults.cardColors(containerColor=BgCard),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Canvas(Modifier.fillMaxWidth().height(112.dp)){
                val w=size.width;val h=size.height;val x=w*.18f;val y=h*.20f;val x2=w*.72f;val y2=h*.72f
                fun linea(a:Offset,b:Offset)=drawLine(color,a,b,2.dp.toPx())
                fun flecha(a:Offset,b:Offset){linea(a,b);val d=b-a;val len=d.getDistance();if(len>0){val u=d/len;val p=Offset(-u.y,u.x);val q=7.dp.toPx();linea(b,b-u*q+p*q*.5f);linea(b,b-u*q-p*q*.5f);linea(a,a+u*q+p*q*.5f);linea(a,a+u*q-p*q*.5f)}}
                if(circular){drawOval(color,Offset(x,y),Size(x2-x,y2-y),style=Stroke(2.dp.toPx()));flecha(Offset(x,(y+y2)/2),Offset(x2,(y+y2)/2));if(volumen){linea(Offset(x,(y+y2)/2),Offset(x,h*.86f));linea(Offset(x2,(y+y2)/2),Offset(x2,h*.86f));flecha(Offset(w*.80f,(y+y2)/2),Offset(w*.80f,h*.86f))}}
                else if(forma=="Triángulo"){val p=Path().apply{moveTo(x,y2);lineTo(x2,y2);lineTo((x+x2)/2,y);close()};drawPath(p,color,style=Stroke(2.dp.toPx()));flecha(Offset(x,y2+10),Offset(x2,y2+10));flecha(Offset((x+x2)/2,y),Offset((x+x2)/2,y2))}
                else if(volumen||nombre=="Techumbre"){val p=Path().apply{moveTo(x,y2);lineTo(x2,y2);lineTo(x2+w*.12f,y);lineTo(x+w*.12f,y);close()};drawPath(p,color.copy(alpha=.12f));drawPath(p,color,style=Stroke(2.dp.toPx()));linea(Offset(x,y2),Offset(x,y2+h*.11f));linea(Offset(x,y2+h*.11f),Offset(x2,y2+h*.11f));linea(Offset(x2,y2+h*.11f),Offset(x2+w*.12f,y+h*.11f));linea(Offset(x2+w*.12f,y+h*.11f),Offset(x2+w*.12f,y));flecha(Offset(x,h*.96f),Offset(x2,h*.96f));flecha(Offset(x2+w*.04f,y2),Offset(x2+w*.17f,y));if(volumen)flecha(Offset(w*.91f,y),Offset(w*.91f,y+h*.11f))}
                else{drawRect(color.copy(alpha=.10f),Offset(x,y),Size(x2-x,y2-y));drawRect(color,Offset(x,y),Size(x2-x,y2-y),style=Stroke(2.dp.toPx()));flecha(Offset(x,h*.85f),Offset(x2,h*.85f));flecha(Offset(w*.1f,y),Offset(w*.1f,y2));if(nombre=="Piso flotante"){for(i in 1..4){if(sentido=="Largo")linea(Offset(x+(x2-x)*i/5,y),Offset(x+(x2-x)*i/5,y2))else linea(Offset(x,y+(y2-y)*i/5),Offset(x2,y+(y2-y)*i/5))}}}
            }
            Text(if(circular)"Diámetro"+if(volumen)" · Altura / espesor" else "" else if(forma=="Triángulo")"Base · Altura · Espesor" else if(muro)"Ancho del muro · Altura" else if(volumen)"Largo · Ancho · Espesor / profundidad" else "Largo · Ancho",fontSize=12.sp,color=TextMuted)
        }
    }
}
@Composable
fun EntradaGuiada(estado:EstadoGuiado,valorDirecto:String,onDirecto:(String)->Unit){
    val volumen=tipoGuiado(estado.nombre)=="volumen"
    Text(if(volumen)"¿Qué forma tiene?" else "Ingresa las medidas",fontWeight=FontWeight.Bold,color=TextMain)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(selected=!estado.directo,onClick={estado.directo=false},label={Text("Por medidas")});FilterChip(selected=estado.directo,onClick={estado.directo=true},label={Text(if(volumen)"Ya sé los m³" else "Ya sé los m²")})}
    if(estado.directo){OutlinedTextField(valorDirecto,onDirecto,label={Text(if(volumen)"Volumen (m³)" else "Superficie neta (m²)")},singleLine=true,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));return}
    if(volumen) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Rectángulo","Círculo","Triángulo").forEach{f->FilterChip(selected=estado.forma==f,onClick={estado.forma=f},label={Text(f,fontSize=11.sp)})}}
    EsquemaMedidas(estado.nombre,estado.forma)
    estado.superficies.forEachIndexed{i,m->
        Card(colors=CardDefaults.cardColors(containerColor=BgCard)){Column(Modifier.padding(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){Text(m.nombre+" "+(i+1),modifier=Modifier.weight(1f),fontWeight=FontWeight.Medium);if(estado.superficies.size>1)TextButton(onClick={estado.superficies.remove(m)}){Text("Quitar")}}
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                CampoMedida(if(estado.forma=="Círculo")"Diámetro" else if(estado.forma=="Triángulo")"Base" else if(m.nombre=="Muro")"Ancho" else "Largo",m.largo,{m.largo=it},m.unidadL,{m.unidadL=it},Modifier.weight(1f))
                if(estado.forma!="Círculo")CampoMedida(if(m.nombre=="Muro"||estado.forma=="Triángulo")"Altura" else "Ancho",m.ancho,{m.ancho=it},m.unidadA,{m.unidadA=it},Modifier.weight(1f))
            }
            m.area(estado.forma)?.let{Text(fmtGeo(it)+" m²",color=AccentGreen,fontSize=12.sp)}
        }}
    }
    if(!volumen){
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){TextButton(onClick={estado.superficies.add(MedidaGuiada(nombre=if(estado.nombre=="Pintura"||estado.nombre=="Albañilería")"Muro" else "Superficie"))}){Text(if(estado.nombre=="Pintura"||estado.nombre=="Albañilería")"+ Muro" else "+ Superficie")};if(estado.nombre=="Pintura")TextButton(onClick={estado.superficies.add(MedidaGuiada(nombre="Cielo"))}){Text("+ Cielo")}}
        if(estado.nombre in listOf("Pintura","Cerámica","Albañilería","Impermeabilización")){
            Text("Descontar superficies",fontWeight=FontWeight.Bold,color=TextMain)
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Puerta","Ventana","Otro").forEach{n->OutlinedButton(onClick={estado.vanos.add(MedidaGuiada(nombre=n))},modifier=Modifier.weight(1f),contentPadding=PaddingValues(4.dp)){Text("− "+n,fontSize=12.sp)}}}
            estado.vanos.forEach{m->Column{Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(m.nombre,{m.nombre=it},label={Text("Nombre del descuento")},modifier=Modifier.weight(1f),singleLine=true);TextButton(onClick={estado.vanos.remove(m)}){Text("Quitar")}};Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){CampoMedida("Ancho",m.largo,{m.largo=it},m.unidadL,{m.unidadL=it},Modifier.weight(1f));CampoMedida("Alto",m.ancho,{m.ancho=it},m.unidadA,{m.unidadA=it},Modifier.weight(1f))}}}
        }
    }else CampoMedida("Espesor / altura",estado.espesor,{estado.espesor=it},estado.unidadE,{estado.unidadE=it},Modifier.fillMaxWidth())
    if(!volumen){val bruta=estado.superficies.map{it.area()};val descuentos=estado.vanos.map{it.area()};if(bruta.all{it!=null}&&descuentos.all{it!=null}){Text("Superficie bruta: "+fmtGeo(bruta.filterNotNull().sum())+" m²",color=TextMuted);Text("Descuentos: − "+fmtGeo(descuentos.filterNotNull().sum())+" m²",color=AccentAmber)}}
    val v=estado.valor()
    Text(if(v==null)"Completa las medidas; los descuentos no pueden superar la superficie." else (if(volumen)"Volumen calculado: " else "Superficie neta: ")+fmtGeo(v)+(if(volumen)" m³" else " m²"),fontWeight=FontWeight.Bold,color=if(v==null)AccentAmber else AccentGreen)
}
@Composable
fun CamposCompactos(ficha:FichaCubicacion,valores:List<String>,onValor:(Int,String)->Unit,estado:EstadoGuiado){
    val n=when(ficha.nombre){"Radier","Excavaciones","Volumen rectangular"->3;"Madera"->4;else->2}
    EsquemaMedidas(ficha.nombre,sentido=estado.sentido)
    if(ficha.nombre=="Piso flotante"){Row{listOf("Largo","Ancho").forEach{s->FilterChip(selected=estado.sentido==s,onClick={estado.sentido=s},label={Text("Sentido: "+s,fontSize=11.sp)})}};Text("Orientación ilustrativa; no es un plano de corte.",fontSize=11.sp,color=TextMuted)}
    (0 until n.coerceAtMost(ficha.campos.size)).chunked(2).forEach{fila->Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){fila.forEach{i->val c=ficha.campos[i];val unidad=when{c.nombre.endsWith("(cm)")->"cm";c.nombre.endsWith("(mm)")->"mm";else->"m"};if(c.nombre.startsWith("Cantidad"))OutlinedTextField(valores[i],{onValor(i,it)},label={Text(c.nombre,fontSize=11.sp)},modifier=Modifier.weight(1f),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))else{var u by remember(ficha,i){mutableStateOf(unidad)};var texto by remember(ficha,i){mutableStateOf(valores[i])};LaunchedEffect(valores[i]){val convertido=GeometriaGuiada.metros(valores[i],unidad)?.let{it*when(u){"cm"->100;"mm"->1000;else->1}};if(convertido!=null&&GeometriaGuiada.metros(texto,u)!=GeometriaGuiada.metros(valores[i],unidad))texto=numeroGeo(convertido)};CampoMedida(c.nombre.substringBefore(" ("),texto,{v->texto=v;val metros=GeometriaGuiada.metros(v,u);onValor(i,metros?.let{numeroGeo(it*when(unidad){"cm"->100;"mm"->1000;else->1})}?:"")},u,{nuevo->val metros=GeometriaGuiada.metros(texto,u);u=nuevo;if(metros!=null)texto=numeroGeo(metros*when(u){"cm"->100;"mm"->1000;else->1})},Modifier.weight(1f))}};if(fila.size==1)Spacer(Modifier.weight(1f))}}
}
