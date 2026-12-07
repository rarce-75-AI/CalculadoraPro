package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class TiposPartidaTest {
 @Test fun griferia() { val r = resumirPartidas(listOf(MaterialItem("Cambio de grifería","4 unidad",15000,60000,TipoPartida.MANO))); assertEquals(60000L,r.mano); assertEquals(0L,r.materiales); assertEquals(60000L,r.total) }
 @Test fun mixto() { val r = resumirPartidas(listOf(MaterialItem("Material","1 unidad",100,100,TipoPartida.MATERIAL),MaterialItem("Servicio","1 servicio",200,200,TipoPartida.SERVICIO),MaterialItem("Anterior","1 unidad",300,300,TipoPartida.leer(""))),50); assertEquals(650L,r.total); assertEquals(300L,r.sinClasificar); assertEquals(50L,r.mano) }
}
