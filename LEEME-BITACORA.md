# Bitácora del sistema (tabla `Bitacora`)

Dos mecanismos que escriben en la misma tabla:

## 1. Eventos de negocio (este repo, siempre activo)
`services/BitacoraService` registra *qué pasó* con usuario, empresa e IP de la sesión.
Se escribe **después** del commit del negocio y en su propia transacción: si la bitácora falla,
la venta o el corte no se afectan (solo queda un aviso en el log).

| Área | Eventos (`tipoMovimiento`) |
|---|---|
| Ventas | `VENTA_COBRADA`, `VENTA_CANCELADA`, `VENTA_BORRADA`, `APARTADO_CREADO`, `APARTADO_CANCELADO`, `DEVOLUCION_CUPON` |
| Caja | `CORTE_GUARDADO`, `CORTE_CERRADO`, `RETIRO_EFECTIVO`, `GASTO`, `CAJA_MOVIMIENTO` |
| Inventario | `INV_VENTA#id`, `INV_CANC_VENTA#id`, `INV_TRANSFER#id`, `INV_ENTRADA#id`, `INV_AJUSTE#id`, `INV_CONTEO_FISICO`, `INV_PEDIDO#id`, `INV_CANC_PEDIDO#id` (solo con `AMX_INVENTARIO_BITACORA=true`; van en la misma transacción del movimiento) |
| Catálogos | `PRODUCTO_ALTA/MODIFICADO/BAJA`, `PRECIO_ALTA/MODIFICADO`, `PROMOCION_ALTA/MODIFICADA/BAJA`, `EMPRESA_ALTA/MODIFICADA`, `TIENDA_ALTA/MODIFICADA/BAJA`, `TERMINAL_PAGO_BAJA`, `CONFIGURACION_MODIFICADA` |

En las modificaciones se guardan solo los campos que cambiaron (`valorAnterior` / `valorNuevo`,
p. ej. `precio=465` → `precio=500.5`). Nunca se guardan contraseñas, tokens, llaves ni imágenes.
La IP sale de `X-Real-IP`/`X-Forwarded-For` **solo** cuando la petición llega desde Nginx en el
mismo servidor (127.0.0.1); si alguien llega directo a Payara esas cabeceras se ignoran.

Variable: `AMX_BITACORA=false` apaga este mecanismo (por omisión está encendido).

**Antes de desplegar**, revisa los tamaños de columna (`SHOW COLUMNS FROM Bitacora;`). El código
asume `tipoMovimiento`/`tabla` ≤ 45, `valorAnterior`/`valorNuevo` ≤ 100 e `ip` ≤ 45 (verificado contra tu esquema: `valorAnterior`/`valorNuevo` son `varchar(100)`) y recorta a
esos tamaños (constantes al inicio de `BitacoraService`). Si tu tabla tiene columnas más cortas,
ajústalas ahí o amplía las columnas.

## 2. Automática por campo (repo `misistemavendemas-core`, apagada)
`BitacoraListener` + `BitacoraSessionCustomizer` registran cada UPDATE de ciertas entidades
(por omisión Usuario, Perfil, Empleado, Proveedor, Comision, FormaPago, Almacen, Marca, Linea)
como `AUTO_CAMBIO`. El filtro `AuditoriaContextoFilter` (este repo) le pasa usuario e IP.

- `AMX_BITACORA_AUTO=true` la enciende; `AMX_BITACORA_AUTO_ENTIDADES=A,B,C` cambia la lista.
- **No pude probarla** (no hay EclipseLink en mi entorno). Actívala primero en desarrollo y revisa
  `server.log`: si falla 5 veces seguidas se apaga sola y no afecta las operaciones.
- Orden de despliegue: compilar e instalar primero el core, luego esta web. La web funciona
  también con un core anterior (el filtro usa reflexión) pero sin usuario/IP en la automática.

## Consultas útiles
```sql
SELECT fechaMovimiento, tipoMovimiento, tabla, referencia, valorAnterior, valorNuevo, ip, idUsuario
FROM Bitacora ORDER BY idBitacora DESC LIMIT 100;
-- historial de un registro
SELECT * FROM Bitacora WHERE tabla = 'Venta' AND referencia = 12345 ORDER BY idBitacora;
```
Pendiente (no incluido): inicios de sesión, cambio de contraseña y altas de usuarios/perfiles
en eventos de negocio (la automática cubre los cambios de Usuario/Perfil si se enciende), y una
pantalla de consulta de la bitácora.
