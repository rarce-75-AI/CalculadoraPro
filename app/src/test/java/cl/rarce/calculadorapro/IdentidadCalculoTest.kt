package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class IdentidadCalculoTest {
 data class Registro(val id:String,val nombre:String,val valor:Int)
 @Test fun tresGuardadosMismaIdentidad(){
   val id=IdentidadCalculo.idNuevo()
   var lista=emptyList<Registro>()
   repeat(3){lista=IdentidadCalculo.actualizar(lista,Registro(id,"Pintura",40)){it.id}}
   assertEquals(1,lista.size)
 }
 @Test fun actualizarConservaOtros(){
   val otros=listOf(Registro("a","Pintura",40),Registro("b","Radier",20))
   val nuevo=IdentidadCalculo.actualizar(otros,Registro("a","Pintura editada",35)){it.id}
   assertEquals(2,nuevo.size);assertEquals(35,nuevo.single{it.id=="a"}.valor);assertEquals(20,nuevo.single{it.id=="b"}.valor)
 }
 @Test fun copiaExplicitaConservaOriginal(){
   val a=Registro(IdentidadCalculo.idNuevo(),"Pintura",40)
   val b=a.copy(id=IdentidadCalculo.idNuevo())
   assertNotEquals(a.id,b.id)
   assertEquals(2,IdentidadCalculo.actualizar(listOf(a),b){it.id}.size)
 }
 @Test fun noBorrarRegistrosIgualesConIdentidadDistinta(){
   val a=Registro("a","Pintura",40);val b=a.copy(id="b")
   assertEquals(2,IdentidadCalculo.actualizar(listOf(a,b),a){it.id}.size)
 }
 @Test fun consolidaIdentidadRepetida(){
   val a=Registro("a","Pintura",40)
   assertEquals(listOf(a),IdentidadCalculo.actualizar(listOf(a,a,a),a){it.id})
 }
}
