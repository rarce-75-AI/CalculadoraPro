package cl.rarce.calculadorapro

object TipoPartida {
    const val MATERIAL = "Material"
    const val MANO = "Mano de obra"
    const val SERVICIO = "Servicio completo"
    const val PENDIENTE = "Sin clasificar"
    val opciones = listOf(MATERIAL, MANO, SERVICIO)
    fun leer(tipo: String): String = if (tipo in opciones) tipo else PENDIENTE
}
data class ResumenPartidas(val materiales: Long, val mano: Long, val servicios: Long, val sinClasificar: Long) {
    val total: Long get() = materiales + mano + servicios + sinClasificar
}
fun resumirPartidas(items: List<MaterialItem>, manoGeneral: Int = 0): ResumenPartidas {
    fun suma(tipo: String) = items.filter { TipoPartida.leer(it.tipo) == tipo }.sumOf { it.total.toLong() }
    return ResumenPartidas(suma(TipoPartida.MATERIAL), suma(TipoPartida.MANO) + manoGeneral, suma(TipoPartida.SERVICIO), suma(TipoPartida.PENDIENTE))
}
