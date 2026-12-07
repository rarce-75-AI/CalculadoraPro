package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class EspecialidadesTest {
 @Test fun especialidades() { assertEquals(9, EspecialidadesObra.lista.size); assertTrue(EspecialidadesObra.cantidadDirecta("Electricidad")); assertFalse(EspecialidadesObra.cantidadDirecta("Radier")); assertNotNull(EspecialidadesObra.opciones("Gasfitería")) }
 @Test fun cantidades() { assertEquals(12500, EspecialidadesObra.total(2.5,5000)); assertNull(EspecialidadesObra.total(0.0,5000)); assertNull(EspecialidadesObra.total(Double.POSITIVE_INFINITY,1)); assertFalse(EspecialidadesObra.cantidadValida(1.5,"unidad")); assertTrue(EspecialidadesObra.cantidadValida(1.5,"m")) }
}
