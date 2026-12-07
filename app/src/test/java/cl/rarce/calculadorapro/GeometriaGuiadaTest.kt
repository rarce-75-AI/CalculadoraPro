package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class GeometriaGuiadaTest{
 @Test fun unidades(){assertEquals(1.3,GeometriaGuiada.metros("130","cm")!!,1e-8);assertEquals(1.2,GeometriaGuiada.metros("1200","mm")!!,1e-8);assertEquals(0.1,GeometriaGuiada.metros("0,1","m")!!,1e-8);assertNull(GeometriaGuiada.metros("-1","m"))}
 @Test fun formas(){assertEquals(6.0,GeometriaGuiada.superficie("Rectángulo",3.0,2.0),1e-8);assertEquals(3.0,GeometriaGuiada.superficie("Triángulo",3.0,2.0),1e-8);assertEquals(Math.PI,GeometriaGuiada.superficie("Círculo",2.0,0.0),1e-8)}
 @Test fun descuentos(){assertEquals(18.0,GeometriaGuiada.neta(listOf(10.0,10.0),listOf(2.0))!!,1e-8);assertNull(GeometriaGuiada.neta(listOf(2.0),listOf(3.0)))}
}
