# Inventario: cambios y puesta en marcha

## Qué cambió
Toda modificación de `AlmacenProducto.existencia` pasa ahora por `services/InventarioService`
(EJB transaccional). Antes, ventas, transferencias, pedidos y entradas usaban `java.util.Timer`
(`TaskRestarInventario`, `TaskEnviarAlmacen`, `TaskCancelarVenta`, `TaskActualizarAlmacen`), que
se eliminaron.

| Flujo | Antes | Ahora |
|---|---|---|
| Cobro de venta / apartado | Timer 1 s después del commit; si fallaba solo se registraba en el log | Dentro de la misma transacción del cobro |
| Cancelar venta | Timer que hacía venta + caja + existencia por separado | `CancelacionVentaService`, una sola transacción |
| Transferencia (envío) | Timer | Misma transacción que la transferencia |
| Pedido en línea | Timer; **al cancelar volvía a restar** | Descuenta al pasar a estatus 2; al cancelar regresa lo descontado |
| Entrada al almacén | Timer; **reiniciaba mínimo/máximo a 0** | Una transacción; conserva mínimo/máximo y el código de barras existente |
| Ajuste manual | Valor absoluto con la cantidad "anterior" que se veía al abrir el diálogo | Cantidad anterior leída de la base con bloqueo |
| Conteo físico | Timer | Una transacción |

Además: cada renglón se bloquea (`SELECT ... FOR UPDATE`) y se procesa en orden de id; dos cajas
vendiendo el mismo producto ya no se pisan. Recibir un renglón de una transferencia ya no vuelve
a dar entrada a los demás renglones (antes se leían todos los de la transferencia en cada clic).

## Variables opcionales (Payara)
- `AMX_INVENTARIO_BITACORA=true` registra cada movimiento en la tabla `Bitacora` (tipo
  `INV_VENTA#123`, existencia anterior y nueva). Por omisión está apagada.
- `AMX_PERMITIR_STOCK_NEGATIVO=false` rechaza ventas que dejarían existencia negativa. Por
  omisión se permite (como antes) y se escribe un aviso en el log.

## Pendientes conocidos
- `TaskEntradaDevolucion` y `TaskEntradaTransferencia` aún generan la entrada con un Timer
  (el ingreso de existencia sí es transaccional).
- Estatus de pedidos: se asume que los estatus con id >= 2 (menos CANCELADO) ya descontaron.
- `AlmacenProducto` no tiene `@Version` ni restricción única (almacén, producto, talla).
