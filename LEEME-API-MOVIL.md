# API móvil + app Android

Rama `claude/api-movil` (basada en `claude/suscripciones`). **No se ha compilado ni probado en ejecución**: el entorno donde se escribió no tiene Payara, Maven, Gradle ni Android SDK. Se verificó solo sintaxis y la lógica pura.

## 1. Puesta en marcha del API (dentro del WAR actual)

1. Ejecuta `sql/api_movil.sql` en MySQL (crea `ApiRefreshToken`).
2. Define variables de entorno / propiedades de Payara:
   | Variable | Descripción |
   |---|---|
   | `AMX_API_JWT_SECRET` | **Obligatoria**, ≥ 32 caracteres aleatorios, distinta de `AMX_JWT_SECRET`. Sin ella el API responde 503. |
   | `AMX_API_MOVIL=false` | Interruptor para apagar el API. |
   | `AMX_API_ACCESO_MIN` | Vigencia del token de acceso (15 por omisión, máx. 60). |
   | `AMX_API_REFRESH_DIAS` | Vigencia del token de renovación (14 por omisión, máx. 60). |
   | `AMX_API_PERMITIR_HTTP=true` | **Solo desarrollo**. Por omisión se exige HTTPS. |
3. Nginx (HTTPS, mismo servidor): debe enviar `X-Forwarded-Proto https` y `X-Real-IP`; limita además el login:
   ```nginx
   limit_req_zone $binary_remote_addr zone=amxlogin:10m rate=10r/m;
   location /amxshop/resources/v1/auth/ {
       limit_req zone=amxlogin burst=5 nodelay;
       proxy_pass http://127.0.0.1:8080;
       proxy_set_header X-Real-IP $remote_addr;
       proxy_set_header X-Forwarded-Proto https;
   }
   ```
4. Prueba: `curl -X POST https://TU-DOMINIO/amxshop/resources/v1/auth/login -H 'Content-Type: application/json' -d '{"empresa":1,"usuario":"...","password":"...","dispositivo":"curl"}'`

## 2. Endpoints (`/resources/v1`)
| Método | Ruta | Notas |
|---|---|---|
| POST | `auth/login` | `{empresa, usuario, password, dispositivo}` → `accessToken`, `refreshToken`, `usuario` |
| POST | `auth/refresh` | rota el token de renovación (un solo uso) |
| POST | `auth/logout` | revoca la sesión del dispositivo |
| GET | `me`, `tiendas`, `almacenes` | catálogos visibles para el usuario |
| GET | `resumen`, `ventas`, `ventas/{id}` | `tienda`, `desde`, `hasta` (yyyy-MM-dd, máx. 92 días), `pagina`, `tam` |
| GET | `almacenes/{id}/existencias` (`q`, `bajoMinimo`), `.../existencias/codigo/{c}`, `.../ajustes` | |
| GET | `entradas`, `transferencias`, `cortes` | |
| POST | `inventario/ajuste` | `{idAlmacenProducto, cantidadNueva, cantidadEsperada?, motivo}` · requiere permiso |
| POST | `almacenes/{id}/conteo` | `{motivo?, items:[{idAlmacenProducto, cantidad}]}` · todo o nada · requiere permiso |

Errores: `{"error":"codigo","mensaje":"..."}` (401 sesión, 403 permiso/suscripción, 404, 409 conflicto de existencia, 422 cantidad inválida, 429 demasiados intentos).

## 3. Seguridad implementada
- **Autenticación**: mismas credenciales/bcrypt del sistema + empresa. Superusuarios excluidos. Mensajes idénticos para usuario inexistente o clave mala y verificación bcrypt de relleno (sin enumeración por tiempo).
- **Fuerza bruta**: 5 fallos por cuenta o 20 por IP → bloqueo 15 min (429); complementar con `limit_req` de Nginx.
- **Tokens**: acceso JWT HS256 de 15 min (emisor, audiencia, tipo y vigencia validados; secreto propio). Renovación opaco de 256 bits, **solo su hash SHA-256** en base, de un solo uso con rotación; si un token ya usado reaparece se revoca toda la familia (robo/clonado).
- **Cada petición** revalida en la base que el usuario siga activo, la empresa vigente y la suscripción (misma regla que el login web): una baja surte efecto de inmediato.
- **Aislamiento**: todas las consultas se acotan a las tiendas del usuario (admin: las de su empresa; otros: las de su empleado). Un id ajeno responde 404, igual que uno inexistente.
- **Escrituras**: ajuste/conteo exigen admin o perfil con menú de almacén; usan el mismo `InventarioService` (bloqueo de fila, historial en `AjusteAlmacen`), validan cantidad (0–1,000,000, 3 decimales, enteros si no es granel, máximo del almacén), detectan cambios concurrentes (`cantidadEsperada` → 409) y quedan en Bitácora (`API_LOGIN`, `API_LOGOUT`, `API_AJUSTE`, `API_CONTEO`).
- **Transporte**: HTTPS obligatorio (o `X-Forwarded-Proto` solo desde el Nginx local), `Cache-Control: no-store`, HSTS.
- **App**: token de renovación cifrado con AES-GCM (clave en Android Keystore), token de acceso solo en memoria, sin respaldos, `FLAG_SECURE`, tráfico en claro prohibido y solo CA del sistema en release, *certificate pinning* opcional (`AMX_CERT_PIN`), cierre automático si la sesión no se puede renovar.

## 4. App Android (`android-app/`)
Kotlin + Jetpack Compose (Material 3), Retrofit/OkHttp, kotlinx.serialization. minSdk 26.
1. Abre `android-app/` en Android Studio (descargará Gradle 8.9 y dependencias).
2. Edita `gradle.properties`: `AMX_BASE_URL_RELEASE` (https://…/amxshop/resources/); `AMX_BASE_URL_DEBUG` apunta a `10.0.2.2:8181` para el emulador.
3. Pantallas: Login · Resumen (KPIs, ventas por día, por forma de pago/tienda) · Ventas y detalle · Almacén (búsqueda, bajo mínimo, ajuste con motivo) · Historial de ajustes · Entradas · Transferencias · Cortes de caja · Conteo físico.

## 5. Escáner y aviso de suscripción
- **Escáner**: botón de escanear en *Conteo físico* y en *Almacén*. Usa el escáner de Google Play Services (`play-services-code-scanner`): no pide permiso de cámara y requiere un dispositivo/emulador con Google Play (imagen "Google APIs"). En conteo, al leer el código se consulta `existencias/codigo/{codigo}` y se abre la captura de la cantidad; si el código no existe en ese almacén lo indica. Formatos: EAN-13/8, UPC-A/E, Code 128/39/93, ITF y QR.
- **Aviso de vencimiento** (sin correos, por decisión del proyecto): banner persistente en la web (plantilla principal) y en la app (pestañas). `/v1/me` y el login traen `usuario.suscripcion {estado, vence, diasRestantes, nivel, mensaje}`. Niveles: 15–8 días informativo, 7–4 aviso, 3–0 urgente, vencida en gracia urgente. Sin aviso si faltan más de 15 días. Los avisos posteriores al vencimiento solo se ven si configuras `AMX_SUSCRIPCION_GRACIA_DIAS` (sin gracia, una empresa vencida ya no puede entrar).

## 5b. Ícono, tema, análisis y sesión

- **Ícono**: la manita del logotipo (adaptativo, con versión monocromática) y logo en el login.
- **Tema**: colores del sistema web (pizarra/azul) en claro y oscuro.
- **Pestaña Análisis**: `GET /v1/analisis` (ventas por mes, Pareto/ABC, rotación, qué comprar, sin movimiento, proyección), limitado a las tiendas del usuario.
- **Sesión al reabrir**: la app renueva el token al arrancar (con pantalla de carga) y distingue sesión inválida de falla de red/servidor (botón Reintentar). En el servidor, `renovar()` ya tolera fechas/booleanos de cualquier versión del driver (antes podía dar error 500 y verse como "Sesión no válida o expirada").

## 5c. Fondo dinámico, fotos de producto y logo de empresa

- **Fondo dinámico** (`ui/Fondo.kt`): manchas de degradado con los colores de la marca que se mueven despacio (login con más intensidad, pantallas internas suave). Se queda quieto si el sistema tiene las animaciones desactivadas.
- **API**: `GET /v1/productos/{id}/imagen?px=320` y `GET /v1/empresa/logo?px=512`. Solo de la empresa del token, reducidas al tamaño pedido (máx. 1024 px), con ETag y `Cache-Control: private`. 404 `sin_imagen` si no hay imagen. `GET .../existencias` ahora incluye `idProducto`.
- **App**: dependencia `coil-compose`; cargador con el mismo cliente HTTP autenticado y caché en disco de 40 MB que se borra al cerrar sesión. Foto en cada fila de almacén y en el diálogo de ajuste; logo de la empresa en Resumen y Más (si no tiene logo, se usa la manita).
- El logo no puede mostrarse en el login porque ahí aún no se sabe qué empresa es y el API exige sesión para entregar imágenes.

## 5d. Notificaciones push (ventas y cortes)

Avisan al teléfono cuando se **cobra una venta** y cuando se **abre o cierra un corte**, con tienda y monto (ej. "Venta · Centro — Venta por $1,250.00").

**Quién las recibe:** usuarios de la misma empresa que sean administradores o empleados asignados a esa tienda y tengan la app con sesión iniciada. Cada usuario puede apagar "Ventas" y "Apertura y cierre de corte" en la app (Más > Notificaciones); la preferencia es por teléfono. Al cerrar sesión el teléfono se da de baja.

**Puesta en marcha (una sola vez):**
1. Ejecutar `sql/api_push.sql` en la base de datos.
2. En la consola de Firebase crear un proyecto y agregar una app Android con el paquete `mx.amxshop.movil`.
3. En `android-app/gradle.properties` llenar `AMX_FCM_PROJECT_ID`, `AMX_FCM_APP_ID`, `AMX_FCM_API_KEY` y `AMX_FCM_SENDER_ID` (Configuración del proyecto > Tus apps). No hace falta `google-services.json`. Si se dejan vacíos la app funciona sin notificaciones.
4. En Firebase: Configuración del proyecto > Cuentas de servicio > "Generar nueva clave privada". Copiar ese JSON al servidor **fuera del WAR y del repositorio**, legible solo por el usuario que ejecuta Payara.
5. En Payara definir `AMX_FCM_CREDENCIALES=/ruta/al/archivo.json` y reiniciar (las variables se leen al arrancar). Sin esta variable el servidor no envía nada y la app no pide permiso de notificaciones.
6. Recompilar y desplegar el WAR, sincronizar Gradle y reinstalar la app. En Android 13 o superior pedirá el permiso la primera vez.

**Detalles:** el envío es asíncrono y nunca retrasa ni rompe un cobro o un corte; si Firebase rechaza un token (app desinstalada) el servidor lo borra. Endpoints: `POST /v1/push/registro`, `POST /v1/push/baja`, `GET|POST /v1/push/preferencias`.

## 6. Pendiente / siguientes pasos
- Compilar y probar. Revisar versiones de dependencias en `app/build.gradle.kts`.
- Biometría para abrir la app, notificaciones push, modo sin conexión.
- Si usas varios nodos de Payara, el límite de intentos es por nodo (el de Nginx cubre el resto).
