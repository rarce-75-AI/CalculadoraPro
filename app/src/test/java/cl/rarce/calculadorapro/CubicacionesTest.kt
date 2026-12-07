package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class CubicacionesTest {
 @Test fun fichas(){assertEquals(15,Cubicaciones.fichas.size); Cubicaciones.fichas.forEach{assertNotNull(it.nombre,Cubicaciones.evaluar(it,it.campos.map{c->c.inicial}))}}
 @Test fun radier(){val f=Cubicaciones.fichas.first{it.nombre=="Radier"};val r=Cubicaciones.evaluar(f,f.campos.map{it.inicial})!!;assertEquals(2.0,r.first{it.nombre=="Volumen geométrico"}.cantidad,0.00001);assertEquals(26.0,r.first{it.nombre=="Sacos de cemento"}.cantidad,0.00001)}
 @Test fun invalido(){val f=Cubicaciones.fichas.first{it.nombre=="Hormigón"};assertNull(Cubicaciones.evaluar(f,f.campos.map{if(it.nombre=="Peso saco (kg)")"0" else it.inicial}))}
}
