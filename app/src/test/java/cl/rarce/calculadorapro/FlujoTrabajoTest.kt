package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class FlujoTrabajoTest {
 @Test fun saldo() { assertEquals(60000L,saldoContrato(60000,0)); assertEquals(45000L,saldoContrato(60000,15000)); assertEquals(0L,saldoContrato(60000,60000)); assertEquals(0L,saldoContrato(60000,70000)) }
}
