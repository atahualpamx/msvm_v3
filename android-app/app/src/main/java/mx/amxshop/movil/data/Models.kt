package mx.amxshop.movil.data

import kotlinx.serialization.Serializable

@Serializable data class LoginRequest(val empresa: Int, val usuario: String, val password: String, val dispositivo: String)
@Serializable data class RefreshRequest(val refreshToken: String, val dispositivo: String? = null)

@Serializable
data class Sesion(
    val accessToken: String,
    val expiresIn: Int = 900,
    val refreshToken: String,
    val usuario: Perfil? = null,
)

@Serializable data class TiendaDto(val idTienda: Int, val nombre: String? = null, val numero: Int? = null)

@Serializable
data class AvisoSuscripcion(
    val estado: String? = null,
    val vence: String? = null,
    val diasRestantes: Long? = null,
    val nivel: String? = null,
    val mensaje: String? = null,
)

@Serializable
data class Perfil(
    val idUsuario: Int,
    val nombreUsuario: String,
    val idEmpresa: Int,
    val empresa: String? = null,
    val admin: Boolean = false,
    val perfil: String? = null,
    val puedeAjustarInventario: Boolean = false,
    val tiendas: List<TiendaDto> = emptyList(),
    val suscripcion: AvisoSuscripcion? = null,
    val pushDisponible: Boolean = false,
)

@Serializable
data class PushIn(val token: String, val dispositivo: String? = null, val venta: Boolean? = null, val corte: Boolean? = null)

@Serializable
data class PushPrefs(val registrado: Boolean = false, val venta: Boolean = true, val corte: Boolean = true, val disponible: Boolean = false)

@Serializable
data class AlmacenDto(val idAlmacen: Int, val nombre: String? = null, val ubicacion: String? = null, val idTienda: Int, val tienda: String? = null)

@Serializable data class Grupo(val etiqueta: String, val num: Long = 0, val total: Double = 0.0)

@Serializable
data class Resumen(
    val desde: String? = null,
    val hasta: String? = null,
    val numVentas: Long = 0,
    val total: Double = 0.0,
    val ticketPromedio: Double = 0.0,
    val canceladas: Long = 0,
    val porFormaPago: List<Grupo> = emptyList(),
    val porTienda: List<Grupo> = emptyList(),
    val porDia: List<Grupo> = emptyList(),
)

@Serializable
data class Pagina<T>(val items: List<T> = emptyList(), val pagina: Int = 0, val hayMas: Boolean = false, val almacen: String? = null)

@Serializable
data class VentaResumen(
    val idVenta: Int,
    val folio: String? = null,
    val fecha: String? = null,
    val tienda: String? = null,
    val total: Double? = null,
    val formaPago: String? = null,
    val usuario: String? = null,
    val cancelada: Boolean = false,
    val apartado: Boolean = false,
)

@Serializable
data class LineaVenta(
    val producto: String? = null,
    val clave: String? = null,
    val talla: String? = null,
    val cantidad: Double? = null,
    val precio: Double? = null,
    val descuento: Double? = null,
    val oferta: Boolean = false,
)

@Serializable
data class VentaDetalle(
    val idVenta: Int,
    val folio: String? = null,
    val fecha: String? = null,
    val tienda: String? = null,
    val total: Double? = null,
    val formaPago: String? = null,
    val usuario: String? = null,
    val cancelada: Boolean = false,
    val apartado: Boolean = false,
    val subTotal: Double? = null,
    val montoDescuento: Double? = null,
    val montoEfectivo: Double? = null,
    val otroMonto: Double? = null,
    val observaciones: String? = null,
    val lineas: List<LineaVenta> = emptyList(),
)

@Serializable
data class Existencia(
    val idAlmacenProducto: Int,
    val idProducto: Int? = null,
    val clave: String? = null,
    val producto: String? = null,
    val talla: String? = null,
    val codigoBarras: String? = null,
    val existencia: Double = 0.0,
    val minima: Double? = null,
    val maxima: Double? = null,
    val bajoMinimo: Boolean = false,
    val granel: Boolean = false,
)

@Serializable
data class AjusteHist(
    val idAjuste: Int,
    val fecha: String? = null,
    val producto: String? = null,
    val cantidadAnterior: Double = 0.0,
    val cantidadNueva: Double = 0.0,
    val motivo: String? = null,
    val usuario: String? = null,
)

@Serializable
data class EntradaDto(
    val idEntrada: Int,
    val folio: String? = null,
    val fecha: String? = null,
    val almacen: String? = null,
    val factura: String? = null,
    val montoTotal: Double? = null,
    val aCredito: Boolean = false,
)

@Serializable
data class TransferenciaDto(
    val idTransferencia: Int,
    val fechaEnvio: String? = null,
    val fechaRecepcion: String? = null,
    val origen: String? = null,
    val destino: String? = null,
    val recibida: Boolean = false,
    val observaciones: String? = null,
)

@Serializable
data class CorteDto(
    val idCajaCorte: Int,
    val folio: String? = null,
    val tienda: String? = null,
    val caja: Int? = null,
    val inicio: String? = null,
    val fin: String? = null,
    val efectivoInicial: Double? = null,
    val venta: Double? = null,
    val gasto: Double? = null,
    val efectivoFinal: Double? = null,
    val diferencia: Double? = null,
    val finalizado: Boolean = false,
)

@Serializable
data class AjusteRequest(val idAlmacenProducto: Int, val cantidadNueva: Double, val cantidadEsperada: Double? = null, val motivo: String)

@Serializable data class AjusteResultado(val idAjuste: Int? = null, val cantidadAnterior: Double = 0.0, val cantidadNueva: Double = 0.0)

@Serializable data class ItemConteo(val idAlmacenProducto: Int, val cantidad: Double)
@Serializable data class ConteoRequest(val motivo: String? = null, val items: List<ItemConteo>)
@Serializable data class ConteoResultado(val ajustados: Int = 0, val sinCambio: Int = 0)

@Serializable data class ErrorApi(val error: String = "", val mensaje: String = "")

// ------------------------------------------------------------------ análisis (gráficas de salida de producto)

@Serializable data class AnKpi(
    val ingreso: Double = 0.0, val ventas: Long = 0, val ticket: Double = 0.0, val ingresoPrevio: Double = 0.0,
    val variacionIngreso: Double? = null, val cobertura: Double? = null, val agotados: Int = 0, val enRiesgo: Int = 0,
    val sinMovimiento: Int = 0, val productosA: Int = 0,
)
@Serializable data class AnProducto(
    val producto: String = "", val unidades: Double = 0.0, val ingreso: Double = 0.0, val existencia: Double = 0.0,
    val clase: String = "-", val acumulado: Double = 0.0, val diasInventario: Double? = null, val rotacionAnual: Double = 0.0,
    val ultimaVenta: String? = null,
)
@Serializable data class AnAbc(
    val a: Int = 0, val b: Int = 0, val c: Int = 0, val ingresoA: Double = 0.0, val ingresoB: Double = 0.0, val ingresoC: Double = 0.0,
)
@Serializable data class AnCompra(
    val producto: String = "", val nivel: String = "", val existencia: Double = 0.0, val demandaDiaria: Double = 0.0,
    val diasInventario: Double? = null, val sugerida: Long = 0,
)
@Serializable data class AnHistoria(val etiquetas: List<String> = emptyList(), val ingresos: List<Double> = emptyList(), val unidades: List<Double> = emptyList())
@Serializable data class AnProyeccion(
    val metrica: String = "INGRESO", val etiquetas: List<String> = emptyList(), val real: List<Double> = emptyList(),
    val pronostico: List<Double> = emptyList(), val escenario: List<Double> = emptyList(), val usaEstacionalidad: Boolean = false,
)
@Serializable data class Analisis(
    val tienda: String = "", val desde: String = "", val hasta: String = "", val diasPeriodo: Int = 0,
    val kpi: AnKpi = AnKpi(), val top: List<AnProducto> = emptyList(), val rotacion: List<AnProducto> = emptyList(),
    val abc: AnAbc = AnAbc(), val comprar: List<AnCompra> = emptyList(), val sinMovimiento: List<AnProducto> = emptyList(),
    val historia: AnHistoria = AnHistoria(), val proyeccion: AnProyeccion = AnProyeccion(),
)
