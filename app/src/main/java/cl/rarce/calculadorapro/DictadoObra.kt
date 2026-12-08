package cl.rarce.calculadorapro

object DictadoObra {
    data class Partida(val nombre:String,val categoria:String,val unidad:String,val cantidad:Double?,val unitario:Int?,val total:Int?,val esServicio:Boolean)
    private val numeros = mapOf("un" to 1,"uno" to 1,"una" to 1,"dos" to 2,"tres" to 3,"cuatro" to 4,"cinco" to 5,"seis" to 6,"siete" to 7,"ocho" to 8,"nueve" to 9,"diez" to 10,"once" to 11,"doce" to 12,"trece" to 13,"catorce" to 14,"quince" to 15,"veinte" to 20,"treinta" to 30,"cuarenta" to 40,"cincuenta" to 50,"sesenta" to 60,"setenta" to 70,"ochenta" to 80,"noventa" to 90,"cien" to 100,"ciento" to 100,"doscientos" to 200,"trescientos" to 300,"cuatrocientos" to 400,"quinientos" to 500,"seiscientos" to 600,"setecientos" to 700,"ochocientos" to 800,"novecientos" to 900)
    private fun normal(s:String)=VozObra.normalizar(s).replace("metros cuadrados","m²").replace("metros cubicos","m³")
    private fun numero(s:String):Double? {
        val t=s.trim().replace(Regex("""(?<=\d)\.(?=\d{3}(?:\D|$))"""),"").replace(',','.')
        t.toDoubleOrNull()?.let{return it.takeIf{n->n.isFinite()&&n>=0}}
        var total=0.0;var parcial=0.0;var encontrado=false
        for(w in t.split(Regex("""\s+"""))){
            when { w=="y" -> Unit; w=="mil" -> {total+=if(parcial==0.0)1000.0 else parcial*1000;parcial=0.0;encontrado=true}
                w in numeros -> {parcial+=numeros.getValue(w);encontrado=true}
                w.toDoubleOrNull()!=null -> {parcial+=w.toDouble();encontrado=true}
                else -> return null }
        }
        return if(encontrado)total+parcial else null
    }
    private val n = """(?:\d+(?:[.,]\d+)?|""" + numeros.keys.joinToString("|") + ")"
    private val montoPat = """(?:\d+(?:[.,]\d+)*|""" + numeros.keys.joinToString("|") + """|mil)(?:\s+(?:""" + numeros.keys.joinToString("|") + """|mil|y|\d+))*"""
    fun partida(s:String):Partida {
        val t=normal(s)
        val servicio=Regex("""\b(instalacion|servicio|reparacion|flete|jornal|mano de obra|mantencion)\b""").containsMatchIn(t)
        val cat=when {
            Regex("flete|transporte").containsMatchIn(t)->"Transporte"
            Regex("jornal|mano de obra").containsMatchIn(t)->"Mano de obra"
            Regex("grifer|lavamanos|sanitario|lavaplatos|\\bwc\\b").containsMatchIn(t)->"Sanitarios y grifería"
            Regex("pintura|esmalte|latex|barniz").containsMatchIn(t)->"Pinturas"
            Regex("cemento|hormigon|arena|grava|radier|ripio").containsMatchIn(t)->"Hormigón y áridos"
            Regex("ceramica|porcelanato|piso|frague").containsMatchIn(t)->"Cerámicas y pisos"
            Regex("osb|madera|terciado").containsMatchIn(t)->"Maderas"
            Regex("metalcon|volcanita|tabique|yeso").containsMatchIn(t)->"Tabiquería"
            Regex("tuberia|gasfiter|filtracion").containsMatchIn(t)->"Instalaciones"
            Regex("enchufe|cable|electric|luminaria").containsMatchIn(t)->"Electricidad"
            Regex("zinc|techumbre|canaleta").containsMatchIn(t)->"Techumbres"
            else->"Otros"
        }
        val q=Regex("""\b($n)\s+(sacos?|bolsas?|tarros?|tinetas?|planchas?|litros?|kilos?|unidades?|cajas?|m²|m³)\s*(?:de\s+)?""").find(t)
        val cantidad=q?.groupValues?.get(1)?.let(::numero) ?: if(servicio)1.0 else null
        val unidad=q?.groupValues?.get(2)?.let{when(it){"unidades"->"unidad";"m²","m³"->it;else->it.removeSuffix("s")}} ?: if(servicio)"servicio" else "unidad"
        val money=Regex("""(?:\ba\s+|\bpor\s+|\btotal\s+(?:de\s+)?|\$)\s*($montoPat)\s*(?:pesos\b|clp\b|(?=\s*(?:cada uno|cada una|unitario|en total|$)))""").find(t)
            ?: Regex("""($montoPat)\s+pesos\b""").find(t)
        val valor=money?.groupValues?.get(1)?.let(::numero)?.takeIf{it>0&&it<=Int.MAX_VALUE&&it%1==0.0}?.toInt()
        val porUnidad=Regex("cada un[oa]|unitario|por unidad").containsMatchIn(t)
        val totalExplicito=Regex("en total|total de|pague|gaste|recibi|abono|anticipo|cobro").containsMatchIn(t) && !porUnidad
        val unitario=when {valor==null->null;porUnidad||cantidad==1.0->valor;totalExplicito&&cantidad!=null&&cantidad>0&&valor/cantidad%1==0.0->(valor/cantidad).toInt();else->null}
        val total=when {valor==null->null;porUnidad&&cantidad!=null->EspecialidadesObra.total(cantidad,valor);totalExplicito||cantidad==1.0->valor;else->null}
        val nombre=t.substring(q?.range?.last?.plus(1)?:0,money?.range?.first?.coerceAtLeast(q?.range?.last?.plus(1)?:0)?:t.length).trim().replace(Regex("""^(compre|pague|gaste|necesito|agrega)\s+"""),"").trim().ifBlank{s}
        return Partida(nombre.replaceFirstChar{it.uppercase()},cat,unidad,cantidad,unitario,total,servicio)
    }
    fun medidas(s:String,f:FichaCubicacion):Map<Int,String>{
        val t=normal(s)
        val res=mutableMapOf<Int,String>()
        for((i,c) in f.campos.withIndex()){
            val label=normal(c.nombre.substringBefore(" ("))
            val alias=when(label){
                "merma"->"merma|perdida|desperdicio"
                "numero de manos"->"manos"
                "superficie","superficie neta"->"superficie|area"
                "volumen","volumen mortero"->"volumen"
                else->Regex.escape(label)
            }
            val u=when {
                c.nombre.endsWith("(cm)")||c.nombre.endsWith("(mm)")||c.nombre.endsWith("(m)")->"metros?|centimetros?|milimetros?|cm|mm|m"
                c.nombre.endsWith("(m²)")->"m²"
                c.nombre.endsWith("(m³)")->"m³"
                c.nombre.endsWith("(%)")->"por ciento|%"
                label=="numero de manos"||label=="cantidad de piezas"||label=="caras a revestir"->""
                else->continue
            }
            val unit=if(u.isEmpty())"" else """\s*($u)"""
            val a=Regex("""\b($n)$unit\s*(?:de\s+)?(?:$alias)\b""").find(t)
            val b=Regex("""\b(?:$alias)\s*(?:de|es|:)?\s*($n)$unit""").find(t)
            val m=a?:b?:continue
            val value=numero(m.groupValues[1])?:continue
            val unidad=m.groupValues.getOrNull(2).orEmpty()
            val meters=when(unidad){"cm","centimetro","centimetros"->value/100;"mm","milimetro","milimetros"->value/1000;else->value}
            val result=when{c.nombre.endsWith("(cm)")->meters*100;c.nombre.endsWith("(mm)")->meters*1000;else->meters}
            if(result.isFinite()&&result>=0)res[i]=java.math.BigDecimal.valueOf(result).stripTrailingZeros().toPlainString()
        }
        return res
    }
}
