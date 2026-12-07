package cl.rarce.calculadorapro

import kotlin.math.ceil
import kotlin.math.PI

data class CampoCubicacion(val nombre: String, val inicial: String)
data class ResultadoCubicacion(val nombre: String, val cantidad: Double, val unidad: String)
data class FichaCubicacion(val nombre: String, val descripcion: String, val campos: List<CampoCubicacion>, val nota: String, val calcular: (List<Double>) -> List<ResultadoCubicacion>)
object Cubicaciones {
    private fun c(n: String, v: Number) = CampoCubicacion(n, v.toString())
    private fun r(n: String, v: Double, u: String) = ResultadoCubicacion(n,v,u)
    private fun ficha(n:String,d:String,campos:List<CampoCubicacion>,nota:String="",f:(List<Double>)->List<ResultadoCubicacion>)=FichaCubicacion(n,d,campos,nota,f)
    private fun hormigon(v:Double, cemento:Double, arena:Double, grava:Double, agua:Double, saco:Double)=listOf(r("Hormigón a preparar",v,"m³"),r("Cemento",v*cemento,"kg"),r("Sacos de cemento",ceil(v*cemento/saco),"sacos"),r("Arena",v*arena,"m³"),r("Grava",v*grava,"m³"),r("Agua teórica",v*agua,"L"))
    val fichas = listOf(
        ficha("Hormigón","Cemento, arena, grava y agua",listOf(c("Volumen (m³)",1),c("Merma (%)",5),c("Cemento (kg/m³)",300),c("Arena (m³/m³)",0.55),c("Grava (m³/m³)",0.8),c("Agua (L/m³)",150),c("Peso saco (kg)",25)),"Dosificación ilustrativa, no garantiza resistencia. Ajusta según diseño de mezcla y humedad de áridos.") { a -> hormigon(a[0]*(1+a[1]/100),a[2],a[3],a[4],a[5],a[6]) },
        ficha("Radier","Volumen, cemento, áridos y malla",listOf(c("Largo (m)",5),c("Ancho (m)",4),c("Espesor (cm)",10),c("Merma (%)",5),c("Cemento (kg/m³)",300),c("Arena (m³/m³)",0.55),c("Grava (m³/m³)",0.8),c("Agua (L/m³)",150),c("Peso saco (kg)",25),c("Extra malla (%)",10)),"No dimensiona espesor ni refuerzo estructural. Dosificación y traslapes referenciales.") { a -> val area=a[0]*a[1]; listOf(r("Superficie",area,"m²"),r("Volumen geométrico",area*a[2]/100,"m³"))+hormigon(area*a[2]/100*(1+a[3]/100),a[4],a[5],a[6],a[7],a[8])+r("Malla estimada",area*(1+a[9]/100),"m²") },
        ficha("Mortero","Cemento, arena y agua",listOf(c("Volumen mortero (m³)",0.1),c("Merma (%)",5),c("Cemento (kg/m³)",350),c("Arena (m³/m³)",1.1),c("Agua (L/m³)",180),c("Peso saco (kg)",25)),"Factores de ejemplo editables; verifica dosificación para el uso previsto.") { a -> val v=a[0]*(1+a[1]/100);listOf(r("Mortero",v,"m³"),r("Cemento",v*a[2],"kg"),r("Sacos",ceil(v*a[2]/a[5]),"sacos"),r("Arena",v*a[3],"m³"),r("Agua teórica",v*a[4],"L")) },
        ficha("Cerámica","Palmetas, cajas, adhesivo y fragüe",listOf(c("Superficie (m²)",20),c("Largo palmeta (cm)",45),c("Ancho palmeta (cm)",45),c("Merma (%)",10),c("Palmetas por caja",8),c("Adhesivo (kg/m²)",4),c("Peso saco adhesivo (kg)",25),c("Fragüe (kg/m²)",0.3),c("Peso bolsa fragüe (kg)",1)),"Rendimientos ilustrativos. Consulta ficha de adhesivo (Bekrón u otro) y fragüe; depende de soporte, llana y juntas.") { a -> val s=a[0]*(1+a[3]/100);val n=ceil(s/(a[1]*a[2]/10000));listOf(r("Superficie de compra",s,"m²"),r("Palmetas",n,"unidades"),r("Cajas",ceil(n/a[4]),"cajas"),r("Adhesivo",s*a[5],"kg"),r("Sacos adhesivo",ceil(s*a[5]/a[6]),"sacos"),r("Fragüe",s*a[7],"kg"),r("Bolsas fragüe",ceil(s*a[7]/a[8]),"bolsas")) },
        ficha("Albañilería","Ladrillos o bloques y mortero",listOf(c("Superficie neta (m²)",10),c("Largo módulo con junta (cm)",30),c("Alto módulo con junta (cm)",15),c("Merma (%)",5),c("Mortero por m² (L)",20)),"Descuenta vanos antes de calcular; consumo de mortero editable.") { a -> val s=a[0]*(1+a[3]/100);listOf(r("Ladrillos o bloques",ceil(s/(a[1]*a[2]/10000)),"unidades"),r("Mortero",s*a[4]/1000,"m³")) },
        ficha("Pintura","Litros y envases",listOf(c("Superficie (m²)",40),c("Número de manos",2),c("Rendimiento (m²/L por mano)",10),c("Merma (%)",5),c("Envase (L)",4)),"Rendimiento editable según producto y absorción del soporte.") { a -> val l=a[0]*a[1]/a[2]*(1+a[3]/100);listOf(r("Pintura",l,"L"),r("Envases",ceil(l/a[4]),"unidades")) },
        ficha("Tabiques","Planchas y perfiles",listOf(c("Largo tabique (m)",5),c("Altura (m)",2.4),c("Caras a revestir",2),c("Largo plancha (m)",2.4),c("Ancho plancha (m)",1.2),c("Separación montantes (cm)",40),c("Merma placas (%)",10)),"Estimación geométrica sin vanos, encuentros ni refuerzos. Verifica modulación y sistema constructivo.") { a -> listOf(r("Superficie revestida",a[0]*a[1]*a[2],"m²"),r("Planchas",ceil(a[0]*a[1]*a[2]*(1+a[6]/100)/(a[3]*a[4])),"unidades"),r("Montantes",ceil(a[0]/(a[5]/100))+1,"unidades"),r("Canales superior e inferior",2*a[0],"m")) },
        ficha("Techumbre","Planchas y costaneras",listOf(c("Largo faldón inclinado (m)",5),c("Ancho faldón (m)",4),c("Largo útil plancha (m)",2.5),c("Ancho útil plancha (m)",0.8),c("Separación costaneras (m)",0.6)),"Medidas útiles descontando traslapos. No calcula capacidad estructural ni fijaciones.") { a -> listOf(r("Superficie",a[0]*a[1],"m²"),r("Planchas",ceil(a[0]/a[2])*ceil(a[1]/a[3]),"unidades"),r("Líneas costaneras",ceil(a[0]/a[4])+1,"unidades"),r("Costaneras lineales",(ceil(a[0]/a[4])+1)*a[1],"m")) },
        ficha("Piso flotante","Cajas, manta y guardapolvos",listOf(c("Largo (m)",5),c("Ancho (m)",4),c("Cobertura caja (m²)",2.2),c("Merma (%)",10),c("Vanos sin guardapolvo (m)",0)),"Verifica distribución y recortes.") { a -> val s=a[0]*a[1]*(1+a[3]/100);listOf(r("Piso a comprar",s,"m²"),r("Cajas",ceil(s/a[2]),"cajas"),r("Manta",s,"m²"),r("Guardapolvo",(2*(a[0]+a[1])-a[4]).coerceAtLeast(0.0),"m")) },
        ficha("Excavaciones","Volumen en banco y suelto",listOf(c("Largo (m)",5),c("Ancho (m)",1),c("Profundidad (m)",0.5),c("Esponjamiento (%)",20)),"Sección rectangular; no incluye taludes. Esponjamiento editable.") { a -> val v=a[0]*a[1]*a[2];listOf(r("Volumen en banco",v,"m³"),r("Volumen suelto estimado",v*(1+a[3]/100),"m³")) },
        ficha("Áridos y rellenos","Volumen de compra",listOf(c("Superficie (m²)",20),c("Espesor compactado (cm)",10),c("Factor compra/compactado",1.2),c("Merma (%)",5)),"Factor de compra ilustrativo, verifica densidad y compactación.") { a -> val v=a[0]*a[1]/100;listOf(r("Volumen compactado",v,"m³"),r("Volumen de compra",v*a[2]*(1+a[3]/100),"m³")) },
        ficha("Madera","Piezas, metros lineales y volumen",listOf(c("Cantidad de piezas",10),c("Largo pieza (m)",3),c("Ancho pieza (mm)",90),c("Espesor pieza (mm)",45),c("Merma (%)",10)),"Usa dimensiones reales de la madera.") { a -> val n=ceil(a[0]*(1+a[4]/100));listOf(r("Piezas a comprar",n,"unidades"),r("Largo total",n*a[1],"m"),r("Volumen",n*a[1]*a[2]*a[3]/1000000,"m³")) },
        ficha("Impermeabilización","Consumo y envases",listOf(c("Superficie (m²)",20),c("Número de manos",2),c("Consumo (kg/m²/mano)",0.5),c("Merma (%)",5),c("Peso envase (kg)",5)),"Verifica si el fabricante indica consumo total o por mano.") { a -> val kg=a[0]*a[1]*a[2]*(1+a[3]/100);listOf(r("Producto",kg,"kg"),r("Envases",ceil(kg/a[4]),"unidades")) },
        ficha("Volumen rectangular","Área y volumen",listOf(c("Largo (m)",5),c("Ancho (m)",4),c("Altura (m)",0.2))) { a -> listOf(r("Área base",a[0]*a[1],"m²"),r("Volumen",a[0]*a[1]*a[2],"m³")) },
        ficha("Volumen cilíndrico","Área circular y volumen",listOf(c("Diámetro (m)",1),c("Altura (m)",2))) { a -> val s=PI*a[0]*a[0]/4;listOf(r("Área base",s,"m²"),r("Volumen",s*a[1],"m³")) }
    )
    fun evaluar(f: FichaCubicacion, valores: List<String>): List<ResultadoCubicacion>? {
        if(valores.size!=f.campos.size)return null
        val a=valores.map { it.trim().replace(',','.').toDoubleOrNull() ?: return null }
        if(a.any { !it.isFinite() || it<0 || it>1e7 })return null
        f.campos.forEachIndexed { i,c ->
            val permiteCero=c.nombre.contains("(%)") || c.nombre.startsWith("Vanos") || c.nombre.startsWith("Agua")
            if(!permiteCero && a[i]<=0)return null
            if(c.nombre.contains("(%)") && a[i]>100)return null
            if((c.nombre.contains("Número de manos") || c.nombre.contains("Caras a") || c.nombre.contains("Cantidad de piezas") || c.nombre.contains("Palmetas por caja")) && a[i]%1!=0.0)return null
        }
        return f.calcular(a).takeIf { rs -> rs.all { it.cantidad.isFinite() && it.cantidad>=0 && it.cantidad<=1e12 } }
    }
}
