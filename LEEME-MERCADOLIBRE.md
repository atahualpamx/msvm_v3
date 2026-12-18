# Mercado Libre — etapa 1 (conexión, pedidos y aviso push)

## Qué hace
- Un administrador conecta la cuenta de vendedor de su empresa (botón del carrito en **Administración → Empresa**).
- Mercado Libre avisa cada pedido (`orders_v2`) a `POST /resources/ml/notificaciones`. El servidor responde 200 de inmediato y,
  en segundo plano, consulta el pedido con el token de la empresa, lo guarda en `MercadoLibrePedido` y,
  cuando está **pagado**, manda un push a los administradores de la empresa (una sola vez por pedido).
- Los tokens se guardan cifrados (AES-GCM con `AMX_CRYPTO_KEY`).

## Puesta en marcha (una vez por instalación)
1. Ejecuta `sql/mercadolibre.sql` en MySQL (crea `MercadoLibreConfig`, `MercadoLibreCuenta` y `MercadoLibrePedido`).
2. Variable de entorno en Payara (se lee solo al arrancar): `AMX_ML_REDIRECT_URI=https://TU-DOMINIO/resources/ml/callback`.
   `AMX_CRYPTO_KEY` ya debe existir. **App ID y Secret no van en variables**: se capturan por empresa (abajo).
3. Nginx debe dejar pasar `/resources/ml/` por HTTPS. Mercado Libre exige respuesta en menos de 500 ms.

## Alta de cada empresa (cliente)
1. El cliente crea su aplicación en developers.mercadolibre.com.mx (México) y registra la URL de retorno y la URL de
   notificaciones (tema `orders_v2`, permiso de lectura de pedidos). Ambas URL aparecen en el diálogo del sistema.
2. El administrador de la empresa abre Administración → Empresa → botón del carrito, captura **App ID** y **Secret key**
   (el Secret se guarda cifrado y no se vuelve a mostrar) y pulsa **Guardar**.
3. Pulsa **Conectar cuenta** y autoriza en Mercado Libre. El carrito queda en verde.

## Notas
- El aviso llega a administradores con la preferencia "venta" activa en la app.
- Si la cookie de sesión usa `SameSite=Strict`, el regreso desde Mercado Libre no traerá la sesión: usa `Lax`.
- Etapas siguientes: 2) crear la venta/pedido en el sistema ligando SKU = código de barras; 3) descontar inventario al pagarse.
- Pendiente: recuperar notificaciones perdidas con `GET /missed_feeds`.
