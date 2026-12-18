# Suscripciones: qué cambió

**Regla única:** la suscripción vigente de una empresa es la de mayor `idSuscripcion` (la misma que usa el login).
Antes el panel mostraba `get(0)` de una lista sin orden y las renovaciones podían tomar el plan/precio viejo.

## Código
- `services/SuscripcionService` (nuevo): `vigente`, `estado`, `renovar`, `cambiarPlan`, `cambiarEstatus`.
  Cada operación es una sola transacción, bloquea la fila de la empresa (sin doble cobro) y escribe en Bitácora
  (`SUSCRIPCION_RENOVADA`, `SUSCRIPCION_PLAN_CAMBIADO`, `SUSCRIPCION_ESTATUS`).
- Renovar: valida monto > 0, método, fecha futura y rechaza un pago idéntico en los últimos 30 s.
  Nueva vigencia = 1 mes sobre lo que quede vigente (si ya venció, desde hoy).
- Cambiar plan: **ya no regala un mes**. Si la empresa sigue vigente conserva su vencimiento; si ya había vencido,
  la suscripción nace vencida hoy y debe pagar para entrar.
- `suscripciones.xhtml`: tarjetas (vigentes, por vencer, en gracia, vencidas, sin suscripción, ingreso mensual),
  filtro por estado, columna Estado con días, botones que se deshabilitan mientras procesan.
- `MenuBean`: el aviso de vencimiento usa la misma suscripción que el login y avisa también durante la gracia.

## Variables de entorno (ambas apagadas por omisión: el acceso se comporta como hoy)
| Variable | Efecto |
|---|---|
| `AMX_SUSCRIPCION_GRACIA_DIAS=N` | Días tras el vencimiento en que aún se puede entrar (default 0). |
| `AMX_SUSCRIPCION_ESTRICTA=true` | El login también rechaza empresas cuyo estatus no sea ACTIVA (suspendida/cancelada). |

## Pendiente (requiere decisión tuya)
- Cortar sesiones ya abiertas al vencer (hoy solo se revisa al iniciar sesión).
- Aplicar `permiteModificarPrecio` en la pantalla de cobro.
- Recordatorios por correo y tarea programada.

## Pantallas de administración (segunda pasada)
**plan_venta.xhtml / PlanVentaBean**
- Columnas "Empresas" (cuántas usan el plan hoy) y "Módulos"; orden por precio y filtro por nombre.
- Botón **Duplicar plan** (copia límites y módulos; se guarda al pulsar Guardar).
- Validaciones: nombre obligatorio y único, precio ≥ 0, límites 1 o más (o -1 ilimitado), al menos un módulo.
  El diálogo ya no se cierra si hay errores.
- No se puede dar de baja un plan que usan empresas.
- Bitácora: `PLAN_CREADO`, `PLAN_ACTUALIZADO`, `PLAN_BAJA`.

**suscripciones.xhtml / SuscripcionBean**
- Buscador global (empresa o RFC), orden por empresa y vencimiento, filas vencidas/inactivas resaltadas.
- Columna "Uso / Límite del plan" (usuarios, tiendas y almacenes activos vs. máximo; en rojo si lo rebasa).
- Historial con detalle de pagos por suscripción (fila expandible) y campo Observaciones al registrar un pago.
