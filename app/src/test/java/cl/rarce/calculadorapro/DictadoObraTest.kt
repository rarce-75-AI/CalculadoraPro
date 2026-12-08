package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class DictadoObraTest {
 @Test fun precioUnitario(){val d=DictadoObra.partida("Compré cinco sacos de cemento a cinco mil quinientos pesos cada uno");assertEquals(5500,d.unitario);assertEquals(27500,d.total);assertEquals("Hormigón y áridos",d.categoria)}
 @Test fun ambiguo(){val d=DictadoObra.partida("cinco sacos de cemento por 5000 pesos");assertNull(d.unitario);assertNull(d.total)}
 @Test fun radier(){val f=Cubicaciones.fichas.first{it.nombre=="Radier"};val d=DictadoObra.medidas("seis metros de largo cuatro metros de ancho diez centímetros de espesor cinco por ciento de pérdida",f);assertEquals(mapOf(0 to "6",1 to "4",2 to "10",3 to "5"),d)}
 @Test fun sinUnidad(){val f=Cubicaciones.fichas.first{it.nombre=="Radier"};assertTrue(DictadoObra.medidas("largo seis",f).isEmpty())}
}
