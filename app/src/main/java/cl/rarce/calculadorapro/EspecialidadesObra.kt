package cl.rarce.calculadorapro

import kotlin.math.ceil

data class EspecialidadObra(val nombre: String, val categoria: String, val opciones: List<String>)

object EspecialidadesObra {
    val lista = listOf(
        EspecialidadObra("Electricidad", "Electricidad", listOf("Instalación de luminarias", "Enchufes e interruptores", "Canalización", "Reparación eléctrica", "Otro servicio")),
        EspecialidadObra("Gasfitería", "Instalaciones", listOf("Agua potable", "Desagüe", "Reparación de filtración", "Cambio de tubería", "Otro servicio")),
        EspecialidadObra("Grifería y sanitarios", "Sanitarios y grifería", listOf("Cambio de grifería", "Instalación de lavamanos", "Instalación de WC", "Instalación de lavaplatos", "Reparación")),
        EspecialidadObra("Muebles y carpintería", "Maderas", listOf("Fabricación de muebles", "Instalación de muebles", "Clóset", "Mueble de cocina", "Reparación")),
        EspecialidadObra("Pintura", "Pinturas", listOf("Pintura interior", "Pintura exterior", "Preparación de superficie")),
        EspecialidadObra("Puertas y ventanas", "Carpintería y herrajes", listOf("Instalación", "Cambio de herrajes", "Reparación")),
        EspecialidadObra("Reparaciones varias", "Reparaciones", listOf("Mantención", "Reparación", "Servicio personalizado")),
        EspecialidadObra("Instalaciones de gas", "Instalaciones de gas", listOf("Presupuesto de instalación", "Presupuesto de mantención", "Presupuesto de reparación")),
        EspecialidadObra("Jardinería y exteriores", "Jardinería y exteriores", listOf("Riego", "Cierres", "Mantención exterior"))
    )
    fun opciones(nombre: String): List<String>? = lista.find { it.nombre == nombre }?.opciones
    fun cantidadDirecta(nombre: String): Boolean = opciones(nombre) != null || nombre in listOf("Baño", "Cocina", "Otro trabajo")
    fun total(cantidad: Double, precio: Int): Int? {
        if (!cantidad.isFinite() || cantidad <= 0 || precio < 0) return null
        val costo = ceil(cantidad * precio)
        return if (costo.isFinite() && costo <= Int.MAX_VALUE.toDouble()) costo.toInt() else null
    }
    fun cantidadValida(cantidad: Double, unidad: String): Boolean =
        cantidad.isFinite() && cantidad > 0 && cantidad <= 1000000 && (unidad !in listOf("unidad", "saco", "bolsa", "tira", "servicio") || cantidad % 1.0 == 0.0)
}
