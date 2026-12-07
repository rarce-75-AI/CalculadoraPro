package cl.rarce.calculadorapro

/** Stable identity, independent of the display name. Explicit copies receive a new ID. */
object IdentidadCalculo {
    fun <T> actualizar(registros: List<T>, nuevo:T, id:(T)->String):List<T> =
        registros.filterNot { id(it)==id(nuevo) } + nuevo
    fun idNuevo():String=java.util.UUID.randomUUID().toString()
}
