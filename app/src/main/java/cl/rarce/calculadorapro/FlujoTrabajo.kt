package cl.rarce.calculadorapro
fun saldoContrato(total: Long, cobrado: Long): Long = (total - cobrado).coerceAtLeast(0L)
fun siguienteIdMovimiento(movimientos: List<MovimientoObra>): Long = maxOf(System.currentTimeMillis(), (movimientos.maxOfOrNull { it.id } ?: 0L) + 1)
