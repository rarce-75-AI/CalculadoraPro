package cl.rarce.calculadorapro

import kotlin.math.PI
object GeometriaGuiada {
    fun metros(valor:String,unidad:String):Double? {
        val n=valor.trim().replace(',','.').toDoubleOrNull() ?: return null
        if(!n.isFinite()||n<=0||n>1e7)return null
        return n / when(unidad){"mm"->1000.0;"cm"->100.0;else->1.0}
    }
    fun superficie(forma:String,a:Double,b:Double):Double = when(forma){"Círculo"->PI*a*a/4;"Triángulo"->a*b/2;else->a*b}
    fun neta(positivas:List<Double>,vanos:List<Double>):Double? {
        val n=positivas.sum()-vanos.sum()
        return n.takeIf{it.isFinite()&&it>0&&positivas.isNotEmpty()&&vanos.all{v->v>0}}
    }
}
