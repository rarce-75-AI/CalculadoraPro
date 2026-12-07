package cl.rarce.calculadorapro
import org.junit.Test
import org.junit.Assert.*
class VozBoletaTest {
    @Test fun montos() { assertEquals(45000, VozObra.monto("gasto de 45 mil pesos")); assertEquals(45000, VozObra.monto("cuarenta y cinco mil pesos")); assertEquals(83000, VozObra.monto("83.000 pesos")) }
    @Test fun medidas() { assertEquals("6", VozObra.medida("seis metros de largo", "largo")); assertEquals("10", VozObra.medida("diez centímetros de espesor", "espesor")) }
    @Test fun boleta() { assertEquals(83000, BoletaTexto.total("SUBTOTAL 70000\nIVA 13000\nTOTAL $83.000")); assertNull(BoletaTexto.total("SUBTOTAL 70000")); assertNull(BoletaTexto.total("TOTAL 100\nTOTAL 200")) }
}
