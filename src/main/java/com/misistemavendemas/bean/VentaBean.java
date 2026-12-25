package com.misistemavendemas.bean;

import com.google.gson.Gson;
import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.clases.Denominacion;
import com.misistemavendemas.clases.mercadopago.PaymentResponse;
import com.misistemavendemas.clases.mercadopago.PointOrderResponse;
import com.misistemavendemas.datamodel.AlmacenProductoLazyDataModel;
import com.misistemavendemas.dto.ResumenProductoDTO;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Apartado;
import com.misistemavendemas.entities.ApartadoAbono;
import com.misistemavendemas.entities.Banco;
import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.CajaCorte;
import com.misistemavendemas.entities.Cliente;
import com.misistemavendemas.entities.Devolucion;
import com.misistemavendemas.entities.DevolucionDetalle;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.FormaPago;
import com.misistemavendemas.entities.Gasto;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.ProductoPrecio;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.entities.TipoCaja;
import com.misistemavendemas.entities.TipoDescuento;
import com.misistemavendemas.entities.TipoDevolucion;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaProducto;
import com.misistemavendemas.task.TaskAdministrarCaja;
import com.misistemavendemas.task.TaskBajaVentaProducto;
import com.misistemavendemas.task.TaskCaja;
import com.misistemavendemas.services.InventarioService;
import com.misistemavendemas.services.CancelacionVentaService;
import com.misistemavendemas.task.TaskVentaProducto;
import com.misistemavendemas.util.FacesUtil;
import java.io.File;
import java.io.InputStream;
import java.io.Serializable;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.application.ViewHandler;
import jakarta.faces.component.UIViewRoot;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.CajaCorteUsuario;
import com.misistemavendemas.entities.Color;
import com.misistemavendemas.entities.Configuracion;
import com.misistemavendemas.entities.ConfiguracionTerminalPago;
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Cotizacion;
import com.misistemavendemas.entities.CotizacionDetalle;
import com.misistemavendemas.entities.EstatusCotizacion;
import com.misistemavendemas.entities.Menu;
import com.misistemavendemas.entities.Talla;
import com.misistemavendemas.entities.TipoTalla;
import com.misistemavendemas.entities.VentaCancelada;
import com.misistemavendemas.entities.VentaPromocion;
import com.misistemavendemas.services.MercadoPagoPointService;
import com.misistemavendemas.services.PromocionService;
import com.misistemavendemas.task.TaskEntradaCancelarApartado;
import com.misistemavendemas.task.TaskEnviarResumen;
import com.misistemavendemas.task.TaskSendMail;
import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.util.PasswordUtil;
import com.misistemavendemas.util.TxUtil;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import jakarta.faces.application.FacesMessage;
import jakarta.persistence.NoResultException;
import jakarta.persistence.NonUniqueResultException;
import jakarta.persistence.TypedQuery;
import org.primefaces.PrimeFaces;
import org.primefaces.component.inputnumber.InputNumber;
import org.primefaces.event.CellEditEvent;
import org.primefaces.event.SelectEvent;
import org.primefaces.extensions.model.codescanner.Code;
import org.primefaces.model.LazyDataModel;
import org.primefaces.util.EscapeUtils;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("ventaBean")
public class VentaBean implements Serializable {
    @jakarta.inject.Inject
    private com.misistemavendemas.apimovil.ApiPushService apiPush;

    @Inject
    private ConfiguracionBean configuracionBean;
    @Inject
    private EmpleadoTiendaBean empleadoTiendaBean;
    @Inject
    private ClienteBean clienteBean;
    @Inject
    private ProductoBean productoBean;
    @Inject
    private TipoDescuentoBean tipoDescuentoBean;
    @Inject
    private FormaPagoBean formaPagoBean;
    @Inject
    private BancoBean bancoBean;
    @Inject
    private ImpresionBean impresionBean;
    @Inject
    private PromocionService promocionService;
    @Inject
    private InventarioService inventarioService;
    @Inject
    private CancelacionVentaService cancelacionVentaService;
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundleMessage;
    ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(VentaBean.class.getCanonicalName());
    private Query query = null;
    private Empresa empresa;
    private Usuario usuario;
    private CajaCorte cajaCorte;
    private CajaCorte cajaCorteAnterior;
    private Venta venta;
    private Venta venta_clon;
    private Color color;
    private Tienda tienda;
    private TiendaDispositivo tiendaDispositivo;
    private EmpleadoTienda empleadoTienda;
    private Marca marca;
    private Linea linea;
    private Devolucion devolucion;
    private CajaCorteUsuario cajaCorteUsuario;
    private VentaCancelada ventaCancelada;
    private Apartado apartado;
    private ApartadoAbono apartadoAbono;
    private Caja caja;
    private List<VentaProducto> lstVentaProducto;
    private List<VentaProducto> lstVentaProductoTemp;
    private List<Banco> lstBanco;
    private List<FormaPago> lstFormaPago;
    private List<Caja> lstCaja;
    private List<EmpleadoTienda> lstEmpleadoTienda;
    private List<Cliente> lstCliente;
    private List<Venta> lstVentasPendientes;
    private List<Apartado> lstVentasApartados;
    private List<ApartadoAbono> lstApartadoAbono;
    private List<AlmacenProducto> lstProductosSeleccionados;
    private List<AlmacenProducto> lstAlmacenProducto;
    private List<VentaProducto> lstNota;
    private List<Marca> lstMarca;
    private List<Linea> lstLinea;
    private List<String> tags;
    private List<TipoDescuento> lstTipoDescuento;
    private List<DevolucionDetalle> lstSeleccionDevolucion;
    private List<TipoDevolucion> lstTipoDevolucion;
    private List<Usuario> lstUsuario;
    private List<VentaProducto> lstVentas;
    private List<Color> lstColores;
    private List<Venta> lstUltimasCompras;
    private List<VentaProducto> lstUltimasComprasProducto;
    private List<Talla> lstTallas;
    private LazyDataModel<AlmacenProducto> lazyModelProducto;
    private List<VentaPromocion> lstVentaPromocion;
    private List<Cotizacion> lstCotizacionesVigentes;
    private String modelo;
    private String codigoBarras;
    private String tmpFile;
    private String tmpFileToPrint;
    private String wallpaper;
    private String codeBarBusqueda;
    private String codigoDevolucion;
    private String usuarioAutorizas;
    private String password;
    private String talla;
    private String email;
    private String codigoBarrasDevolucion;
    private String colorDescr;
    private String modoTerminal;
    private boolean existeCorte;
    private boolean iniciarCorte;
    private boolean terminarCorte;
    private boolean permitirGuardarVenta;
    private boolean permitirGenerarCupon;
    private boolean verOtrasTiendas;
    private boolean permitirVender;
    private boolean enviarTicketPorCorreo;
    private boolean imprimirTicket = true;
    private boolean mostrarUsuarioExistente = false;
    private boolean corteSinTerminar = false;
    private boolean barcodeReader = false;
    private boolean esDispositivoMovil = false;
    private int valor1000p;
    private int valor500p;
    private int valor200p;
    private int valor100p;
    private int valor50p;
    private int valor20p;
    private int valor10p;
    private int valor5p;
    private int valor2p;
    private int valor1p;
    private int valor50c;
    private int valor20c;
    private int valor10c;
    private int valor5c;
    private double totalProductos;
    private int folio;
    private int anio;
    private int totalSeleccionadosTmp;
    private int dias_apartado;
    private long tot_prod = 0;
    private double valorIva;
    private double valorDescuento;
    private double totalCorte;
    private double montoRestante;
    private double cambio;
    private double comision;
    private double valorComision;
    /**
     * Evita cobros duplicados (doble clic o poll de la terminal solapado).
     */
    private transient boolean cobroEnProceso;
    private double totalVentaEfectivo;
    private double totalVentaOtrosPagos;
    private double totalDevolucion;
    private double valorDescuentoPromocion;
    private Map<Long, VentaProducto> itemsVentaMap; // Key: AlmacenProducto ID, Value: VentaProducto object
    private Map<Integer, BigDecimal> cantidadesSeleccionadasParaVenta;

    // REsumen venta 
    private List<ResumenProductoDTO> lstResumenProductos;
    private int resumenTotalPiezas;
    private BigDecimal resumenTotalVendido;
    private BigDecimal resumenEfectivo;

    // Propiedades para Mercado Pago
    private String intentIdActual;
    private boolean esperandoPagoTerminal = false;
    private String estadoPagoTerminal = "PENDIENTE";
    private ConfiguracionTerminalPago ctp;

    public boolean isEsDispositivoMovil() {
        return esDispositivoMovil;
    }

    public void setEsDispositivoMovil(boolean esDispositivoMovil) {
        this.esDispositivoMovil = esDispositivoMovil;
    }

    public List<Cotizacion> getLstCotizacionesVigentes() {
        return lstCotizacionesVigentes;
    }

    public void setLstCotizacionesVigentes(List<Cotizacion> lstCotizacionesVigentes) {
        this.lstCotizacionesVigentes = lstCotizacionesVigentes;
    }

    public List<ResumenProductoDTO> getLstResumenProductos() {
        return lstResumenProductos;
    }

    public void setLstResumenProductos(List<ResumenProductoDTO> lstResumenProductos) {
        this.lstResumenProductos = lstResumenProductos;
    }

    public int getResumenTotalPiezas() {
        return resumenTotalPiezas;
    }

    public void setResumenTotalPiezas(int resumenTotalPiezas) {
        this.resumenTotalPiezas = resumenTotalPiezas;
    }

    public BigDecimal getResumenTotalVendido() {
        return resumenTotalVendido;
    }

    public void setResumenTotalVendido(BigDecimal resumenTotalVendido) {
        this.resumenTotalVendido = resumenTotalVendido;
    }

    public BigDecimal getResumenEfectivo() {
        return resumenEfectivo;
    }

    public void setResumenEfectivo(BigDecimal resumenEfectivo) {
        this.resumenEfectivo = resumenEfectivo;
    }

    public String getModoTerminal() {
        return modoTerminal;
    }

    public void setModoTerminal(String modoTerminal) {
        this.modoTerminal = modoTerminal;
    }

    public ConfiguracionTerminalPago getCtp() {
        return ctp;
    }

    public void setCtp(ConfiguracionTerminalPago ctp) {
        this.ctp = ctp;
    }

    public String getIntentIdActual() {
        return intentIdActual;
    }

    public void setIntentIdActual(String intentIdActual) {
        this.intentIdActual = intentIdActual;
    }

    public boolean isEsperandoPagoTerminal() {
        return esperandoPagoTerminal;
    }

    public void setEsperandoPagoTerminal(boolean esperandoPagoTerminal) {
        this.esperandoPagoTerminal = esperandoPagoTerminal;
    }

    public String getEstadoPagoTerminal() {
        return estadoPagoTerminal;
    }

    public void setEstadoPagoTerminal(String estadoPagoTerminal) {
        this.estadoPagoTerminal = estadoPagoTerminal;
    }

    public double getValorDescuentoPromocion() {
        return valorDescuentoPromocion;
    }

    public void setValorDescuentoPromocion(double valorDescuentoPromocion) {
        this.valorDescuentoPromocion = valorDescuentoPromocion;
    }

    public Caja getCaja() {
        return caja;
    }

    public void setCaja(Caja caja) {
        this.caja = caja;
    }

    public boolean isBarcodeReader() {
        return barcodeReader;
    }

    public void setBarcodeReader(boolean barcodeReader) {
        this.barcodeReader = barcodeReader;
    }

    public String getColorDescr() {
        return colorDescr;
    }

    public void setColorDescr(String colorDescr) {
        this.colorDescr = colorDescr;
    }

    public Map<Integer, BigDecimal> getCantidadesSeleccionadasParaVenta() {
        return cantidadesSeleccionadasParaVenta;
    }

    public void setCantidadesSeleccionadasParaVenta(Map<Integer, BigDecimal> cantidadesSeleccionadasParaVenta) {
        this.cantidadesSeleccionadasParaVenta = cantidadesSeleccionadasParaVenta;
    }

    public TiendaDispositivo getTiendaDispositivo() {
        return tiendaDispositivo;
    }

    public void setTiendaDispositivo(TiendaDispositivo tiendaDispositivo) {
        this.tiendaDispositivo = tiendaDispositivo;
    }

    public boolean isMostrarUsuarioExistente() {
        return mostrarUsuarioExistente;
    }

    public void setMostrarUsuarioExistente(boolean mostrarUsuarioExistente) {
        this.mostrarUsuarioExistente = mostrarUsuarioExistente;
    }

    public LazyDataModel<AlmacenProducto> getLazyModelProducto() {
        return lazyModelProducto;
    }

    public void setLazyModelProducto(LazyDataModel<AlmacenProducto> lazyModelProducto) {
        this.lazyModelProducto = lazyModelProducto;
    }

    private List<Denominacion> lstDenominaciones;

    public List<Denominacion> getLstDenominaciones() {
        return lstDenominaciones;
    }

    public void setLstDenominaciones(List<Denominacion> lstDenominaciones) {
        this.lstDenominaciones = lstDenominaciones;
    }

    public boolean isPermitirGenerarCupon() {
        return permitirGenerarCupon;
    }

    public void setPermitirGenerarCupon(boolean permitirGenerarCupon) {
        this.permitirGenerarCupon = permitirGenerarCupon;
    }

    public String getCodigoBarrasDevolucion() {
        return codigoBarrasDevolucion;
    }

    public void setCodigoBarrasDevolucion(String codigoBarrasDevolucion) {
        this.codigoBarrasDevolucion = codigoBarrasDevolucion;
    }

    public double getTotalDevolucion() {
        return totalDevolucion;
    }

    public void setTotalDevolucion(double totalDevolucion) {
        this.totalDevolucion = totalDevolucion;
    }

    public ApartadoAbono getApartadoAbono() {
        return apartadoAbono;
    }

    public void setApartadoAbono(ApartadoAbono apartadoAbono) {
        this.apartadoAbono = apartadoAbono;
    }

    public List<ApartadoAbono> getLstApartadoAbono() {
        return lstApartadoAbono;
    }

    public void setLstApartadoAbono(List<ApartadoAbono> lstApartadoAbono) {
        this.lstApartadoAbono = lstApartadoAbono;
    }

    public List<Apartado> getLstVentasApartados() {
        return lstVentasApartados;
    }

    public void setLstVentasApartados(List<Apartado> lstVentasApartados) {
        this.lstVentasApartados = lstVentasApartados;
    }

    public List<Talla> getLstTallas() {
        return lstTallas;
    }

    public void setLstTallas(List<Talla> lstTallas) {
        this.lstTallas = lstTallas;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getDias_apartado() {
        return dias_apartado;
    }

    public void setDias_apartado(int dias_apartado) {
        this.dias_apartado = dias_apartado;
    }

    public Apartado getApartado() {
        return apartado;
    }

    public void setApartado(Apartado apartado) {
        this.apartado = apartado;
    }

    public List<VentaProducto> getLstUltimasComprasProducto() {
        return lstUltimasComprasProducto;
    }

    public void setLstUltimasComprasProducto(List<VentaProducto> lstUltimasComprasProducto) {
        this.lstUltimasComprasProducto = lstUltimasComprasProducto;
    }

    public List<Venta> getLstUltimasCompras() {
        return lstUltimasCompras;
    }

    public void setLstUltimasCompras(List<Venta> lstUltimasCompras) {
        this.lstUltimasCompras = lstUltimasCompras;
    }

    public String getTalla() {
        return talla;
    }

    public void setTalla(String talla) {
        this.talla = talla;
    }

    public List<Color> getLstColores() {
        return lstColores;
    }

    public void setLstColores(List<Color> lstColores) {
        this.lstColores = lstColores;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public List<VentaProducto> getLstVentas() {
        return lstVentas;
    }

    public void setLstVentas(List<VentaProducto> lstVentas) {
        this.lstVentas = lstVentas;
    }

    public int getTotalSeleccionadosTmp() {
        return totalSeleccionadosTmp;
    }

    public void setTotalSeleccionadosTmp(int totalSeleccionadosTmp) {
        this.totalSeleccionadosTmp = totalSeleccionadosTmp;
    }

    public VentaCancelada getVentaCancelada() {
        return ventaCancelada;
    }

    public void setVentaCancelada(VentaCancelada ventaCancelada) {
        this.ventaCancelada = ventaCancelada;
    }

    public double getTotalVentaEfectivo() {
        return totalVentaEfectivo;
    }

    public double getTotalVentaOtrosPagos() {
        return totalVentaOtrosPagos;
    }

    public boolean isImprimirTicket() {
        return imprimirTicket;
    }

    public void setImprimirTicket(boolean imprimirTicket) {
        this.imprimirTicket = imprimirTicket;
    }

    public boolean isEnviarTicketPorCorreo() {
        return enviarTicketPorCorreo;
    }

    public void setEnviarTicketPorCorreo(boolean enviarTicketPorCorreo) {
        this.enviarTicketPorCorreo = enviarTicketPorCorreo;
    }

    public String getUsuarioAutorizas() {
        return usuarioAutorizas;
    }

    public void setUsuarioAutorizas(String usuarioAutorizas) {
        this.usuarioAutorizas = usuarioAutorizas;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public List<Usuario> getLstUsuario() {
        return lstUsuario;
    }

    public void setLstUsuario(List<Usuario> lstUsuario) {
        this.lstUsuario = lstUsuario;
    }

    public CajaCorteUsuario getCajaCorteUsuario() {
        return cajaCorteUsuario;
    }

    public void setCajaCorteUsuario(CajaCorteUsuario cajaCorteUsuario) {
        this.cajaCorteUsuario = cajaCorteUsuario;
    }

    public String getCodigoDevolucion() {
        return codigoDevolucion;
    }

    public void setCodigoDevolucion(String codigoDevolucion) {
        this.codigoDevolucion = codigoDevolucion;
    }

    public List<TipoDevolucion> getLstTipoDevolucion() {
        return lstTipoDevolucion;
    }

    public void setLstTipoDevolucion(List<TipoDevolucion> lstTipoDevolucion) {
        this.lstTipoDevolucion = lstTipoDevolucion;
    }

    public List<DevolucionDetalle> getLstSeleccionDevolucion() {
        return lstSeleccionDevolucion;
    }

    public void setLstSeleccionDevolucion(List<DevolucionDetalle> lstSeleccionDevolucion) {
        this.lstSeleccionDevolucion = lstSeleccionDevolucion;
    }

    public List<VentaProducto> getLstNota() {
        return lstNota;
    }

    public void setLstNota(List<VentaProducto> lstNota) {
        this.lstNota = lstNota;
    }

    public String getCodeBarBusqueda() {
        return codeBarBusqueda;
    }

    public void setCodeBarBusqueda(String codeBarBusqueda) {
        this.codeBarBusqueda = codeBarBusqueda;
    }

    public String getWallpaper() {
        return wallpaper;
    }

    public void setWallpaper(String wallpaper) {
        this.wallpaper = wallpaper;
    }

    public Devolucion getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(Devolucion devolucion) {
        this.devolucion = devolucion;
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        this.anio = anio;
    }

    public boolean isPermitirVender() {
        return permitirVender;
    }

    public void setPermitirVender(boolean permitirVender) {
        this.permitirVender = permitirVender;
    }

    public boolean isVerOtrasTiendas() {
        return verOtrasTiendas;
    }

    public void setVerOtrasTiendas(boolean verOtrasTiendas) {
        this.verOtrasTiendas = verOtrasTiendas;
    }

    public double getTotalProductos() {
        return totalProductos;
    }

    public void setTotalProductos(double totalProductos) {
        this.totalProductos = totalProductos;
    }

    public double getValorComision() {
        return valorComision;
    }

    public void setValorComision(double valorComision) {
        this.valorComision = valorComision;
    }

    public double getComision() {
        return comision;
    }

    public void setComision(double comision) {
        this.comision = comision;
    }

    public int getFolio() {
        return folio;
    }

    public void setFolio(int folio) {
        this.folio = folio;
    }

    public String getTmpFile() {
        return tmpFile;
    }

    public void setTmpFile(String tmpFile) {
        this.tmpFile = tmpFile;
    }

    public boolean isPermitirGuardarVenta() {
        return permitirGuardarVenta;
    }

    public void setPermitirGuardarVenta(boolean permitirGuardarVenta) {
        this.permitirGuardarVenta = permitirGuardarVenta;
    }

    public double getCambio() {
        return cambio;
    }

    public void setCambio(double cambio) {
        this.cambio = cambio;
    }

    public double getMontoRestante() {
        return montoRestante;
    }

    public void setMontoRestante(double montoRestante) {
        this.montoRestante = montoRestante;
    }

    public List<Banco> getLstBanco() {
        return lstBanco;
    }

    public void setLstBanco(List<Banco> lstBanco) {
        this.lstBanco = lstBanco;
    }

    public List<FormaPago> getLstFormaPago() {
        return lstFormaPago;
    }

    public void setLstFormaPago(List<FormaPago> lstFormaPago) {
        this.lstFormaPago = lstFormaPago;
    }

    public double getValorIva() {
        return valorIva;
    }

    public void setValorIva(double valorIva) {
        this.valorIva = valorIva;
    }

    public double getValorDescuento() {
        return valorDescuento;
    }

    public void setValorDescuento(double valorDescuento) {
        this.valorDescuento = valorDescuento;
    }

    public List<TipoDescuento> getLstTipoDescuento() {
        return lstTipoDescuento;
    }

    public void setLstTipoDescuento(List<TipoDescuento> lstTipoDescuento) {
        this.lstTipoDescuento = lstTipoDescuento;
    }

    public List<VentaProducto> getLstVentaProductoTemp() {
        return lstVentaProductoTemp;
    }

    public void setLstVentaProductoTemp(List<VentaProducto> lstVentaProductoTemp) {
        this.lstVentaProductoTemp = lstVentaProductoTemp;
    }

    public List<AlmacenProducto> getLstAlmacenProducto() {
        return lstAlmacenProducto;
    }

    public void setLstAlmacenProducto(List<AlmacenProducto> lstAlmacenProducto) {
        this.lstAlmacenProducto = lstAlmacenProducto;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public Linea getLinea() {
        return linea;
    }

    public void setLinea(Linea linea) {
        this.linea = linea;
    }

    public List<AlmacenProducto> getLstProductosSeleccionados() {
        return lstProductosSeleccionados;
    }

    public void setLstProductosSeleccionados(List<AlmacenProducto> lstProductosSeleccionados) {
        this.lstProductosSeleccionados = lstProductosSeleccionados;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public List<Linea> getLstLinea() {
        return lstLinea;
    }

    public void setLstLinea(List<Linea> lstLinea) {
        this.lstLinea = lstLinea;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public List<Venta> getLstVentasPendientes() {
        return lstVentasPendientes;
    }

    public void setLstVentasPendientes(List<Venta> lstVentasPendientes) {
        this.lstVentasPendientes = lstVentasPendientes;
    }

    public EmpleadoTienda getEmpleadoTienda() {
        return empleadoTienda;
    }

    public void setEmpleadoTienda(EmpleadoTienda empleadoTienda) {
        this.empleadoTienda = empleadoTienda;
    }

    public List<Cliente> getLstCliente() {
        return lstCliente;
    }

    public void setLstCliente(List<Cliente> lstCliente) {
        this.lstCliente = lstCliente;
    }

    public List<EmpleadoTienda> getLstEmpleadoTienda() {
        return lstEmpleadoTienda;
    }

    public void setLstEmpleadoTienda(List<EmpleadoTienda> lstEmpleadoTienda) {
        this.lstEmpleadoTienda = lstEmpleadoTienda;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public boolean isIniciarCorte() {
        return iniciarCorte;
    }

    public void setIniciarCorte(boolean iniciarCorte) {
        this.iniciarCorte = iniciarCorte;
    }

    public boolean isTerminarCorte() {
        return terminarCorte;
    }

    public void setTerminarCorte(boolean terminarCorte) {
        this.terminarCorte = terminarCorte;
    }

    public List<Caja> getLstCaja() {
        return lstCaja;
    }

    public void setLstCaja(List<Caja> lstCaja) {
        this.lstCaja = lstCaja;
    }

    public double getTotalCorte() {
        return totalCorte;
    }

    public void setTotalCorte(double totalCorte) {
        this.totalCorte = totalCorte;
    }

    public int getValor1000p() {
        return valor1000p;
    }

    public void setValor1000p(int valor1000p) {
        this.valor1000p = valor1000p;
    }

    public int getValor500p() {
        return valor500p;
    }

    public void setValor500p(int valor500p) {
        this.valor500p = valor500p;
    }

    public int getValor200p() {
        return valor200p;
    }

    public void setValor200p(int valor200p) {
        this.valor200p = valor200p;
    }

    public int getValor100p() {
        return valor100p;
    }

    public void setValor100p(int valor100p) {
        this.valor100p = valor100p;
    }

    public int getValor50p() {
        return valor50p;
    }

    public void setValor50p(int valor50p) {
        this.valor50p = valor50p;
    }

    public int getValor20p() {
        return valor20p;
    }

    public void setValor20p(int valor20p) {
        this.valor20p = valor20p;
    }

    public int getValor10p() {
        return valor10p;
    }

    public void setValor10p(int valor10p) {
        this.valor10p = valor10p;
    }

    public int getValor5p() {
        return valor5p;
    }

    public void setValor5p(int valor5p) {
        this.valor5p = valor5p;
    }

    public int getValor2p() {
        return valor2p;
    }

    public void setValor2p(int valor2p) {
        this.valor2p = valor2p;
    }

    public int getValor1p() {
        return valor1p;
    }

    public void setValor1p(int valor1p) {
        this.valor1p = valor1p;
    }

    public int getValor50c() {
        return valor50c;
    }

    public void setValor50c(int valor50c) {
        this.valor50c = valor50c;
    }

    public int getValor20c() {
        return valor20c;
    }

    public void setValor20c(int valor20c) {
        this.valor20c = valor20c;
    }

    public int getValor10c() {
        return valor10c;
    }

    public void setValor10c(int valor10c) {
        this.valor10c = valor10c;
    }

    public int getValor5c() {
        return valor5c;
    }

    public void setValor5c(int valor5c) {
        this.valor5c = valor5c;
    }

    public boolean isExisteCorte() {
        return existeCorte;
    }

    public void setExisteCorte(boolean existeCorte) {
        this.existeCorte = existeCorte;
    }

    public List<VentaProducto> getLstVentaProducto() {
        return lstVentaProducto;
    }

    public void setLstVentaProducto(List<VentaProducto> lstVentaProducto) {
        this.lstVentaProducto = lstVentaProducto;
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;
    }

    public CajaCorte getCajaCorte() {
        return cajaCorte;
    }

    public void setCajaCorte(CajaCorte cajaCorte) {
        this.cajaCorte = cajaCorte;
    }

    public CajaCorte getCajaCorteAnterior() {
        return cajaCorteAnterior;
    }

    public void setCajaCorteAnterior(CajaCorte cajaCorteAnterior) {
        this.cajaCorteAnterior = cajaCorteAnterior;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public VentaBean() {
        this.lstDenominaciones = Arrays.asList(
                new Denominacion("txt1000p", "1000p", 1000, valor1000p, "otSum1000"),
                new Denominacion("txt500p", "500p", 500, valor500p, "otSum500"),
                new Denominacion("txt200p", "200p", 200, valor200p, "otSum200"),
                new Denominacion("txt100p", "100p", 100, valor100p, "otSum100")
        );
    }

    @PostConstruct
    public void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ViewHandler vh = fc.getApplication().getViewHandler();

            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);

            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());

            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) (session != null ? session.getAttribute("amxUsr") : null);

            if (this.usuario != null) {
                this.empresa = this.usuario.getIdEmpresa();
                try {
                    this.query = this.em.createQuery(
                            "SELECT t FROM EmpleadoTienda t WHERE t.idEmpleado = :idEmpleado AND t.baja = false",
                            EmpleadoTienda.class
                    );
                    this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
                    EmpleadoTienda et = (EmpleadoTienda) this.query.setMaxResults(1).getSingleResult();

                    this.tienda = et.getIdTienda();
                    this.empleadoTienda = et;
                } catch (NoResultException ee) {
                    String title = this.bundleLabel.getString("tienda");
                    boolean isAdmin = Boolean.TRUE.equals(this.usuario.getAdmin());
                    String targetUrl = isAdmin ? "/empresa/empleados/empleados.xhtml" : "/welcome.xhtml";
                    String linkKey = isAdmin ? "configurar" : "skip";

                    String url = vh.getActionURL(fc, targetUrl);
                    String linkText = this.bundleMessage.getString(linkKey);
                    String message = this.bundleMessage.getString("empleado_sin_tienda")
                            + "<br/><br/><a href='" + url + "'>" + linkText + "</a>";

                    String escapedTitle = EscapeUtils.forJavaScript(title);
                    String escapedMessage = EscapeUtils.forJavaScript(message);

                    PrimeFaces.current().executeScript(
                            String.format("Swal.fire({ title: '%s', html: '%s', icon: 'error' });", escapedTitle, escapedMessage)
                    );
                    return;
                }

                /* Se verifica la configuración */
                if (existen_cajas()) {
                    cargar_dispositivos();
                    verificarCorte();

                    if (this.existeCorte) {
                        if (this.cajaCorte != null && this.cajaCorte.getIdUsuarioInicia() != null
                                && !this.cajaCorte.getIdUsuarioInicia().getIdUsuario().equals(this.usuario.getIdUsuario())) {
                            this.mostrarUsuarioExistente = true;
                        }
                        cargar_terminales_pdv();
                    }

                    if (!this.corteSinTerminar) {
                        nueva_venta();
                        contar_ventas_apartadas();
                        this.lstTipoDescuento = this.tipoDescuentoBean.cargarTipoDescuentoes();
                        this.permitirVender = true;

                        /* Se carga la lista de usuarios */
                        String myquery = "SELECT u.* FROM Usuario u "
                                + "INNER JOIN Empleado e ON e.idEmpleado = u.idEmpleado "
                                + "INNER JOIN EmpleadoTienda et ON et.idEmpleado = e.idEmpleado "
                                + "WHERE u.baja = 0 AND et.baja = 0 AND et.idTienda = ? "
                                + "ORDER BY u.nombreUsuario ";
                        this.query = this.em.createNativeQuery(myquery, Usuario.class);
                        this.query.setParameter(1, this.tienda.getIdTienda());
                        this.lstUsuario = this.query.getResultList();
                    }
                } else {
                    this.permitirVender = false;

                    // Obtenemos directamente la lista de Menús o Permisos sin pasar por MenuPerfil
                    @SuppressWarnings("unchecked")
                    List<Menu> lstMenu = session != null ? (List<Menu>) session.getAttribute("listMenu") : null;

                    boolean tienePermisoTienda = lstMenu != null && lstMenu.stream()
                            .filter(m -> m != null && m.getUrl() != null)
                            .anyMatch(m -> "EMP_TIENDAS".equalsIgnoreCase(m.getUrl()));

                    String titulo = this.bundleLabel.getString("caja");
                    String mensajeBase = this.bundleMessage.getString("sin_cajas");

                    StringBuilder contenidoHtml = new StringBuilder();
                    contenidoHtml.append("<p style=\"font-size: 18px !important; color: #333 !important;\">")
                            .append(mensajeBase)
                            .append("</p>");

                    if (tienePermisoTienda) {
                        String urlConfig = vh.getActionURL(fc, "/catalogos/tienda.xhtml");
                        String labelConfig = this.bundleMessage.getString("configurar");
                        contenidoHtml.append("<br/><a href=\"").append(urlConfig)
                                .append("\" style=\"font-size: 16px; color: #3085d6; font-weight: bold;\">")
                                .append(labelConfig).append("</a>");
                    }

                    String escapedTitle = EscapeUtils.forJavaScript(titulo);
                    String escapedHtml = EscapeUtils.forJavaScript(contenidoHtml.toString());
                    String escapedPlainMessage = EscapeUtils.forJavaScript(mensajeBase);

                    String script = String.format(
                            "setTimeout(function() { "
                            + "  if (typeof Swal !== 'undefined') { "
                            + "    Swal.fire({ "
                            + "      icon: 'warning', "
                            + "      title: '<span style=\"font-size: 26px !important;\">%s</span>', "
                            + "      html: '%s', "
                            + "      confirmButtonText: 'Aceptar', "
                            + "      confirmButtonColor: '#3085d6' "
                            + "    }); "
                            + "  } else { "
                            + "    alert('%s'); "
                            + "  } "
                            + "}, 30);",
                            escapedTitle, escapedHtml, escapedPlainMessage
                    );

                    PrimeFaces.current().executeScript(script);
                }
            } else {
                this.permitirVender = false;
            }

            /* Se valida el tiempo para establecer el fondo */
            String contextPath = ec.getRequestContextPath();
            String pathImage = "/".equals(contextPath)
                    ? "/faces/jakarta.faces.resource/images/"
                    : contextPath + "/faces/jakarta.faces.resource/images/";

            int timeOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (timeOfDay >= 0 && timeOfDay < 12) {
                this.wallpaper = pathImage + "morning.jpg";
            } else if (timeOfDay >= 12 && timeOfDay < 16) {
                this.wallpaper = pathImage + "afternoon.jpg";
            } else if (timeOfDay >= 16 && timeOfDay < 20) {
                this.wallpaper = pathImage + "evening.jpg";
            } else {
                this.wallpaper = pathImage + "night.jpg";
            }

            this.lstVentaPromocion = new ArrayList<>();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error en el metodo init()", ee);
        }
    }

    public void actualizarEfectivoInicialAutomatico() {
        // Primero recalculamos por si hay algún cambio pendiente
        sumarDineroCorte(null);
        if (this.cajaCorte != null) {
            this.cajaCorte.setEfectivoInicial(this.totalCorte);
        }
    }

    private void cargar_catalogo_devolucion() {
        try {
            this.query = this.em.createQuery("SELECT d FROM TipoDevolucion d "
                    + "ORDER BY d.nombre", TipoDevolucion.class);
            this.lstTipoDevolucion = new ArrayList<>();
            this.lstTipoDevolucion = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private boolean existen_cajas() {
        try {
            this.query = this.em.createQuery("SELECT c FROM Caja c "
                    + "WHERE c.idTienda = :idTienda", Caja.class);
            this.query.setParameter("idTienda", this.tienda);
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return false;
    }

    private void cargarEmpleados() {
        try {
            this.lstEmpleadoTienda = new ArrayList<>();
            this.lstEmpleadoTienda = this.empleadoTiendaBean.cargar_empleados_por_tienda(this.tienda);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_tallas(TipoTalla tt) {
        try {
            this.lstTallas = new ArrayList<>();
            Query q = this.em.createQuery("SELECT t FROM Talla t "
                    + "WHERE t.baja = false AND t.idTipoTalla = :idTipoTalla ORDER BY t.mex",
                    Talla.class);
            q.setParameter("idTipoTalla", tt);
            this.lstTallas = q.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void verificarCorte() {
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int year = calendar.get(Calendar.YEAR);
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            LOG.log(Level.INFO, "==> FECHA ACTUAL: " + fecha.toString() + " <==");
            this.corteSinTerminar = existen_cortes_sin_terminar();
            if (!this.corteSinTerminar) {
                corteTerminadoSinUsuario();
                Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));
                //                Date fecha2 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("23:59"));
                this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.anio = :anio "
                        + "AND c.idCaja.idTienda = :idTienda "
                        + "AND (c.fechaInicioCorte > :fecha_inicial) AND c.corteFinalizado = false "
                        //+ "AND c.idUsuarioInicia = :idUsuario "
                        + "ORDER BY c.idCajaCorte DESC", CajaCorte.class);
                this.query.setParameter("anio", year);
                this.query.setParameter("fecha_inicial", fecha1);
                this.query.setParameter("idTienda", this.tienda);
                //this.query.setParameter("idUsuario", this.usuario);
                switch (this.query.getResultList().size()) {
                    case 0:
                        this.existeCorte = false;
                        break;
                    case 1:
                        this.existeCorte = true;
                        this.cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        break;
                    default:
                        this.cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        this.existeCorte = true;
                        break;
                }
            }
        } catch (ParseException ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void corteTerminadoSinUsuario() {
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int year = calendar.get(Calendar.YEAR);
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));
            this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.anio = :anio "
                    + "AND (c.fechaInicioCorte > :fecha_inicial) AND c.corteFinalizado = true "
                    + "AND c.idUsuarioInicia = :idUsuario AND c.idUsuarioTermina IS NULL "
                    + "ORDER BY c.idCajaCorte DESC", CajaCorte.class);
            this.query.setParameter("anio", year);
            this.query.setParameter("fecha_inicial", fecha1);
            this.query.setParameter("idUsuario", this.usuario);
            if (!this.query.getResultList().isEmpty()) {
                CajaCorte cc = new CajaCorte();
                cc = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                cc.setCorteFinalizado(false);
                uTx.begin();
                this.em.merge(cc);
                this.em.flush();
                uTx.commit();

                /**
                 * Se agrega a la bitácora
                 */
//                ObjectMapper obm = new ObjectMapper();
//                String jsonStr = obm.writeValueAsString(cc);
//                new TaskBitacora(em, uTx, jsonStr, "VENTA", 
//                        "Se revierte el corte finalizado, sin usuario", this.usuario);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void verificarCorteSinUsuario() {
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int year = calendar.get(Calendar.YEAR);
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            this.corteSinTerminar = existen_cortes_sin_terminar();
            if (!this.corteSinTerminar) {
                Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));
                this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.anio = :anio "
                        + "AND (c.fechaInicioCorte > :fecha_inicial) AND c.corteFinalizado = false "
                        + "ORDER BY c.idCajaCorte DESC", CajaCorte.class);
                this.query.setParameter("anio", year);
                this.query.setParameter("fecha_inicial", fecha1);
                switch (this.query.getResultList().size()) {
                    case 0:
                        this.existeCorte = false;
                        break;
                    case 1:
                        this.existeCorte = true;
                        this.cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        break;
                    default:
                        this.cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        this.existeCorte = true;
                        break;
                }
            } else {

            }
        } catch (ParseException ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public boolean existen_cortes_sin_terminar() {
        try {
            PrimeFaces current = PrimeFaces.current();
            //Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));

            this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE (c.fechaInicioCorte < :fecha_inicial) "
                    + "AND c.idCaja.idTienda = :idTienda "
                    + "AND c.corteFinalizado = false", CajaCorte.class);
            this.query.setParameter("fecha_inicial", fecha1)
                    .setParameter("idTienda", this.tienda);

            if (!this.query.getResultList().isEmpty()) {
                this.cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                this.cajaCorte.setFechaTerminoCorte(fecha);
                cargar_cajas();
                this.iniciarCorte = false;
                this.terminarCorte = true;
                terminar_corte();

                // Obtener las cadenas de los ResourceBundle
                String titulo = this.bundleLabel.getString("corte_caja").replace("'", "\\'");
                String mensaje = this.bundleMessage.getString("corte_sin_terminar").replace("'", "\\'");

                // Script seguro: Espera a que window.Swal esté disponible antes de ejecutar
                String script = String.format(
                        "setTimeout(function() { "
                        + "  if (typeof Swal !== 'undefined') { "
                        + "    Swal.fire({ "
                        + "      icon: 'warning', "
                        + "      title: '<span style=\"font-size: 26px !important;\">%s</span>', "
                        + "      html: '<p style=\"font-size: 18px !important; color: #333 !important;\">%s</p>', "
                        + "      confirmButtonText: 'Aceptar', "
                        + "      confirmButtonColor: '#3085d6' "
                        + "    }); "
                        + "  } else { "
                        + "    alert('%s'); "
                        + "  } "
                        + "}, 30);",
                        titulo, mensaje, mensaje
                );
                current.executeScript(script);
                return true;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        return false;
    }

    public void sumarDineroCorte(AjaxBehaviorEvent event) {
        // Definimos un arreglo de denominaciones y sus respectivos valores
        double[] valores = {1000, 500, 200, 100, 50, 20, 10, 5, 2, 1, 0.50, 0.20, 0.10, 0.05};
        double[] cantidades = {
            this.valor1000p, this.valor500p, this.valor200p, this.valor100p,
            this.valor50p, this.valor20p, this.valor10p, this.valor5p,
            this.valor2p, this.valor1p, this.valor50c, this.valor20c,
            this.valor10c, this.valor5c
        };

        // Inicializamos la suma total
        this.totalCorte = 0;

        // Calculamos el total utilizando un bucle
        for (int i = 0; i < valores.length; i++) {
            this.totalCorte += cantidades[i] * valores[i];
        }
    }

    public void cargar_cajas() {
        try {
            this.query = this.em.createQuery("SELECT t FROM TipoCaja t WHERE t.baja = false "
                    + "AND t.nombre = :tipo", TipoCaja.class);
            this.query.setParameter("tipo", "Venta");
            TipoCaja tc = new TipoCaja();
            tc = (TipoCaja) this.query.getSingleResult();

            this.lstCaja = new ArrayList<>();
            this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false AND c.idTienda = :idTienda "
                    + "AND c.idTipoCaja = :tipoCaja ORDER BY c.numeroCaja", Caja.class);
            this.query.setParameter("idTienda", this.tienda);
            this.query.setParameter("tipoCaja", tc);
            this.lstCaja = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevo_corte() {
        try {
            if (!validarHorarioOperacion()) {
                return;
            }

            if (!existen_cortes_sin_terminar()) {
                PrimeFaces current = PrimeFaces.current();
                Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(fecha);
                int ani = calendar.get(Calendar.YEAR);
                cargar_cajas();
                this.cajaCorteAnterior = null;
                this.cajaCorte = new CajaCorte();
                this.cajaCorte.setFechaInicioCorte(fecha);
                this.cajaCorte.setAnio(ani);
                this.cajaCorte.setIdUsuarioInicia(this.usuario);
                this.cajaCorte.setCorteFinalizado(false);
                this.cajaCorte.setRetiroDeCaja(0d);
                this.iniciarCorte = true;
                this.terminarCorte = false;
                this.totalDevolucion = 0d;
                current.executeScript("PF('popcorte').show();");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void terminar_corte() {
        try {
            PrimeFaces current = PrimeFaces.current();
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            //Volvemos a cargar los datos del corte exitente, ésto para que se actualice
            this.cajaCorte = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.idCajaCorte = :idcajacorte", CajaCorte.class)
                    .setParameter("idcajacorte", this.cajaCorte.getIdCajaCorte())
                    .getSingleResult();
            double gasto = calcular_gastos(this.cajaCorte.getIdCaja());
            double ven = calcular_venta(this.cajaCorte);

//            BigDecimal efectivoFinal = ((venta + this.cajaCorte.getEfectivoInicial()) - gasto);
            double efectivoFinal = (((this.cajaCorte.getEfectivoInicial() + this.totalVentaEfectivo) - gasto) - (this.cajaCorte.getRetiroDeCaja() == null ? 0d : this.cajaCorte.getRetiroDeCaja()));
            this.cajaCorte.setGasto(gasto);
            this.cajaCorte.setVenta(ven);
            this.cajaCorte.setFechaTerminoCorte(fecha);
            this.cajaCorte.setEfectivoFinal(efectivoFinal);
            this.cajaCorte.setCorteFinalizado(true);

            this.iniciarCorte = false;
            this.terminarCorte = true;
            diferencia_efectivo();
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/blank";
            url = host + ":" + port + "/" + url + nombre_reporte;
            current.executeScript("PF('popcorte').show();");
            if (this.tiendaDispositivo != null) {
                AmxPrintConf impr = new AmxPrintConf();
                impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                impr.setFileToPrint(url);
                List<AmxPrintConf> lst = new ArrayList<>();
                lst.add(impr);
                this.impresionBean.setImpresion(lst);
                this.impresionBean.enviar_impresion();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void isTerminandoCorte() {
        try {
            if (this.terminarCorte) {
                if (this.tiendaDispositivo != null) {
                    AmxPrintConf impr = new AmxPrintConf();
                    impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                    impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                    impr.setFileToPrint(this.tmpFile);
                    List<AmxPrintConf> lst = new ArrayList<>();
                    lst.add(impr);
                    this.impresionBean.setImpresion(lst);
                    this.impresionBean.enviar_impresion();
                }
            }
        } catch (Exception ee) {
        }
    }

    public double calcular_gastos(Caja caja) {
        double total_gasto = 0;
        try {
            List<Gasto> lstGastos = new ArrayList<>();
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(this.cajaCorte.getFechaInicioCorte()).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("23:59"));
            this.query = this.em.createQuery("SELECT g FROM Gasto g WHERE g.idCaja = :idCaja"
                    + " AND g.fechaMovimiento BETWEEN :fecha1 AND :fecha2", Gasto.class);
            this.query.setParameter("idCaja", caja);
            this.query.setParameter("fecha1", fecha1);
            this.query.setParameter("fecha2", fecha2);
            lstGastos = this.query.getResultList();
            for (Gasto g : lstGastos) {
                total_gasto += g.getMonto();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return total_gasto;
    }

    public double calcular_venta(CajaCorte cajaCorte) {
        double total_venta = 0;
        this.totalVentaOtrosPagos = 0;
        this.totalVentaEfectivo = 0;
        this.totalDevolucion = 0;
        try {
            List<Venta> lstVentas = new ArrayList<>();
            this.query = this.em.createQuery("SELECT v FROM Venta v WHERE v.idCajaCorte = :idCajaCorte "
                    + "AND v.baja = false AND v.compraFinalizada = true", Venta.class);
            this.query.setParameter("idCajaCorte", cajaCorte);
            lstVentas = this.query.getResultList();
            for (Venta v : lstVentas) {
                total_venta += v.getTotal();
                this.totalVentaOtrosPagos += v.getOtroMonto() == null ? 0d : v.getOtroMonto();

                double om = v.getOtroMonto() == null ? 0d : v.getOtroMonto();
                double me = v.getMontoEfectivo() == null ? 0d : v.getMontoEfectivo();
                this.totalDevolucion += (v.getMontoDevolucion() == null ? 0d : v.getMontoDevolucion());
                if (om == 0 && me > 0) { // Si solamente se hizo pago en EFECTIVO
                    //this.totalVentaEfectivo += v.getTotal();
                    if (v.getMontoDevolucion() != null) {
                        this.totalVentaEfectivo += ((v.getTotal() - v.getMontoDevolucion()) < 0d ? 0d : (v.getTotal() - v.getMontoDevolucion()));
                    } else {
                        this.totalVentaEfectivo += v.getTotal();
                    }
                } else if (om > 0 && me > 0) { //Si hubo pago en EFECTIVO y OTRA FORMA PAGO
                    //this.totalVentaEfectivo += v.getMontoEfectivo();
                    if (v.getMontoDevolucion() != null) {
                        this.totalVentaEfectivo += (v.getMontoEfectivo() - v.getMontoDevolucion());
                    } else {
                        this.totalVentaEfectivo += v.getMontoEfectivo();
                    }
                } else if (om == 0 && me == 0) { //SI NO SE REALIZÓ CUALQUIER FORMA DE PAGO
                    if (v.getMontoDevolucion() != null) {
                        if (v.getTotal() < v.getMontoDevolucion()) {
                            this.totalVentaEfectivo += 0;
                        }
                    }
                }
            }

//            this.totalVentaEfectivo = (this.totalVentaEfectivo - this.totalDevolucion);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return total_venta;
    }

    public void cargar_ultimo_corte() {
        try {
            if (existe_corte_inicial(this.cajaCorte.getIdCaja())) {
                verificarCorteSinUsuario();
                nueva_venta();
                PrimeFaces.current().executeScript("PF('popcorte').hide();");
            } else {
                /**
                 * Se verifica si se hizo un cierre de corte, en caso de que así
                 * haya sido, ya no se puede realizar un corte nuevo *
                 */
                Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(fecha);
                int year = calendar.get(Calendar.YEAR);
                SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
                SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));
                this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.anio = :anio "
                        + "AND (c.fechaInicioCorte > :fecha_inicial) AND c.corteFinalizado = true "
                        + "AND c.idCaja = :idCaja "
                        + "ORDER BY c.idCajaCorte DESC", CajaCorte.class);
                this.query.setParameter("anio", year);
                this.query.setParameter("fecha_inicial", fecha1);
                this.query.setParameter("idCaja", this.cajaCorte.getIdCaja());

                if (this.query.getResultList().isEmpty()) {
//                    Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
//                Calendar calendar = Calendar.getInstance();
                    calendar.setTime(fecha);
                    int anio = calendar.get(Calendar.YEAR);
                    this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.idCaja = :idCaja AND c.anio = :anio "
                            + "ORDER BY c.idCajaCorte DESC", CajaCorte.class);
                    this.query.setParameter("idCaja", this.cajaCorte.getIdCaja());
                    this.query.setParameter("anio", anio);

                    if (this.query.setMaxResults(1).getResultList().size() > 0) {
                        this.cajaCorteAnterior = new CajaCorte();
                        this.cajaCorteAnterior = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        this.cajaCorte.setNumeroCorte(this.cajaCorteAnterior.getNumeroCorte() + 1);
                    } else {
                        this.cajaCorteAnterior = new CajaCorte();
                        this.cajaCorteAnterior.setQuedaEnCaja(0.0);
                        this.cajaCorte.setNumeroCorte(1);
                    }

                    String host = MyUtil.getVariableAmbiente("main_host");
                    String port = MyUtil.getVariableAmbiente("jasper_port");
                    String url = MyUtil.getVariableAmbiente("path_reporte");
                    String nombre_reporte = "&reportUnit=/reportes/blank";
                    url = host + ":" + port + "/" + url + nombre_reporte;
                    PrimeFaces.current().executeScript("PF('popcorte').show();");
                    if (this.tiendaDispositivo != null) {
                        AmxPrintConf impr = new AmxPrintConf();
                        impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                        impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                        impr.setFileToPrint(url);
                        List<AmxPrintConf> lst = new ArrayList<>();
                        lst.add(impr);
                        this.impresionBean.setImpresion(lst);
                        this.impresionBean.enviar_impresion();
                    }
                } else {
//                    FacesUtil.addErrorMessage(null, this.bundleLabel.getString("iniciar_corte"), this.bundleMessage.getString("no_corte"));
                    String title = this.bundleLabel.getString("iniciar_corte");
                    String message = this.bundleMessage.getString("no_corte");
                    String script = String.format("Swal.fire({ icon: 'error', title: '%s', text: '%s' }); PF('popcorte').hide();", title, message);
                    PrimeFaces.current().executeScript(script);
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public boolean existe_corte_inicial(Caja caja) {
        boolean tieneCorte = false;
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int anio = calendar.get(Calendar.YEAR);
            this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.idCaja = :idCaja "
                    + "AND c.anio = :anio AND c.corteFinalizado = false "
                    + "ORDER BY c.idCaja DESC", CajaCorte.class);
            this.query.setParameter("idCaja", this.cajaCorte.getIdCaja());
            this.query.setParameter("anio", anio);
            tieneCorte = !this.query.getResultList().isEmpty();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return tieneCorte;
    }

    /**
     * *
     * Carga el último corte, sin necesidad de aumentar el contador
     */
    public void cargar_ultimo_corte_pendiente() {
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int anio = calendar.get(Calendar.YEAR);
            this.query = this.em.createQuery("SELECT c FROM CajaCorte c "
                    + "WHERE c.idCaja = :idCaja AND c.anio = :anio "
                    + "AND c.corteFinalizado = false ORDER BY c.idCaja DESC", CajaCorte.class);
            this.query.setParameter("idCaja", this.cajaCorte.getIdCaja());
            this.query.setParameter("anio", anio);

            if (this.query.setMaxResults(1).getResultList().size() > 0) {
                this.cajaCorteAnterior = new CajaCorte();
                this.cajaCorteAnterior = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
            } else {
                this.cajaCorteAnterior = new CajaCorte();
                this.cajaCorteAnterior.setQuedaEnCaja(0.0);
                this.cajaCorte.setNumeroCorte(1);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void calcular_diferencia_efectivo() {
        try {
            if (this.cajaCorte.getEfectivoRetirado() < 0) {
                this.cajaCorte.setEfectivoRetirado(0d);
            }
            double efectivoTotal = this.cajaCorte.getEfectivoFinal();
            double efectivoRetirado = this.cajaCorte.getEfectivoRetirado();
            //double efectivoRetiradoEnVenta = this.cajaCorte.getRetiroDeCaja() == null ? 0d : this.cajaCorte.getRetiroDeCaja();

            //double restante = (efectivoTotal - efectivoRetirado);
            double restante = (efectivoTotal - efectivoRetirado);
            this.cajaCorte.setQuedaEnCaja(restante);
        } catch (Exception ee) {
        }
    }

    public void diferencia_efectivo() {
        try {
            double efectivoInicial = this.cajaCorte.getEfectivoInicial();
            double efectivoFinal = this.cajaCorte.getEfectivoFinal();
            double diferencia = (efectivoFinal - efectivoInicial);
            this.cajaCorte.setDiferenciaEfectivo(diferencia);
        } catch (Exception ee) {
        }
    }

    private static double nz(Number n) {
        return n == null ? 0d : n.doubleValue();
    }

    /** Notificación push a la app móvil (0 = venta, 1 = corte abierto, 2 = corte cerrado). Nunca interrumpe la operación. */
    private void enviarPush(int tipo, double a, double b, int numnota) {
        try {
            if (this.tienda == null || this.empresa == null) {
                return;
            }
            int e = this.empresa.getIdEmpresa();
            int t = this.tienda.getIdTienda();
            String nombreTienda = this.tienda.getNombre();
            String quien = this.usuario == null ? "" : this.usuario.getNombreUsuario();
            if (tipo == 0) {
                this.apiPush.avisarVenta(e, t, nombreTienda, a, numnota);
            } else if (tipo == 1) {
                this.apiPush.avisarCorteAbierto(e, t, nombreTienda, quien, a);
            } else {
                this.apiPush.avisarCorteCerrado(e, t, nombreTienda, quien, a, b);
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo programar la notificación push: {0}", ex.toString());
        }
    }

    public void guardar_corte() {
        try {
            uTx.begin();
            if (this.cajaCorte.getIdCajaCorte() == null) {
                this.em.persist(this.cajaCorte);
            }
            this.em.flush();
            uTx.commit();
            this.bitacoraService.registrar("CORTE_GUARDADO", "CajaCorte", this.cajaCorte.getIdCajaCorte(), null,
                    "efectivoInicial=" + this.cajaCorte.getEfectivoInicial());
            this.existeCorte = true;
            enviarPush(1, nz(this.cajaCorte.getEfectivoInicial()), 0d, 0);

            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
            nueva_venta();
            cargar_terminales_pdv();
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popcorte').hide()");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(VentaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(VentaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(VentaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_cierre() {
        try {
            uTx.begin();
            this.cajaCorte.setIdUsuarioTermina(this.usuario);
            this.cajaCorte.setCorteFinalizado(true);
            this.em.merge(this.cajaCorte);
            this.em.flush();

            uTx.commit();
            this.bitacoraService.registrar("CORTE_CERRADO", "CajaCorte", this.cajaCorte.getIdCajaCorte(), null,
                    "efectivoFinal=" + this.cajaCorte.getEfectivoFinal() + "; diferencia=" + this.cajaCorte.getDiferenciaEfectivo());

            this.existeCorte = false;
            enviarPush(2, nz(this.cajaCorte.getVenta()), nz(this.cajaCorte.getDiferenciaEfectivo()), 0);
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");

            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/reporte_corte&ID_CORTE=" + this.cajaCorte.getIdCajaCorte();
            url = host + ":" + port + "/" + url + nombre_reporte;
            this.tmpFile = url;
            this.permitirVender = true;
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popcorte').hide()");
            /**
             * Se actualiza el monto en caja *
             */
            new TaskCaja(em, uTx, this.cajaCorte);
            new TaskEnviarResumen(em, this.cajaCorte, this.tiendaDispositivo, FacesContext.getCurrentInstance().getExternalContext(), this.impresionBean);
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(VentaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(VentaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(VentaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nueva_venta() {
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int anios = calendar.get(Calendar.YEAR);

            cargarEmpleados();
            this.lstCliente = this.clienteBean.cargar_clientes(this.empresa);

            this.query = this.em.createQuery("SELECT c FROM Cliente c "
                    + "WHERE c.idEmpresa = :idEmpresa "
                    + "AND c.baja = false "
                    + "AND c.idPersona.nombre = :nombre", Cliente.class);
            this.query.setParameter("nombre", "PÚBLICO");
            this.query.setParameter("idEmpresa", this.empresa);

            this.venta = new Venta();
            this.venta.setIdTienda(this.tienda);
            this.venta.setIdCajaCorte(this.cajaCorte);

            this.itemsVentaMap = new HashMap<>();
            this.lstVentaProducto = new ArrayList<>();
            this.codigoBarras = "";

            if (this.query.getResultList().isEmpty()) {
                Cliente cliente = new Cliente();
                this.venta.setIdCliente(cliente);
            } else {
                Cliente cliente = (Cliente) this.query.setMaxResults(1).getSingleResult();
                this.venta.setIdCliente(cliente);
            }
            this.venta.setIdUsuario(this.usuario);
            this.venta.setAnio(anios);
            this.venta.setCambioComoCupon(false);
            this.venta.setPermitirDescuentoOfertas(false);

            //this.venta.setFechaVenta(fecha);
            this.venta.setFechaVenta(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.venta.setIdFormaPago(null);
            this.venta.setIdBanco(null);
            this.venta.setNumReferencia("");
            this.venta.setMontoEfectivo(0d);
            this.venta.setOtroMonto(null);
            this.venta.setMontoVenta(null);
            this.venta.setAplicaDescuento(false);
            this.venta.setIdTipoDescuento(null);
            this.venta.setMontoDescuento(null);
            this.venta.setIncluyeIva(false);
            this.venta.setPorcentajeIva(null);
            this.venta.setSubTotal(0d);
            this.venta.setTotal(0d);
            this.venta.setCuponDevolucion(false);
            this.venta.setIdDevolucion(null);
            this.venta.setMontoDevolucion(null);
            this.venta.setObservaciones("");
            this.venta.setCompraFinalizada(false);
            this.venta.setMarcarComoApartado(false);
            this.venta.setBaja(false);

            this.valorDescuentoPromocion = 0d;
            this.totalProductos = 0;
            this.valorDescuento = 0d;
            this.valorIva = 0.0;
            this.lstVentaProducto = new ArrayList<>();
            this.email = null;
            this.enviarTicketPorCorreo = false;

            contar_ventas_pendientes();
            contar_ventas_apartadas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void onCellEdit(CellEditEvent event) {
        VentaProducto select = (VentaProducto) event.getRowData();

        if (!event.getNewValue().equals(event.getOldValue())) {
            try {
                uTx.begin();
                if (select.getCantidad() == BigDecimal.ZERO) {
                    em.createQuery("DELETE FROM VentaProducto vp WHERE vp.idVentaProducto = :id")
                            .setParameter("id", select.getIdVentaProducto())
                            .executeUpdate();
                } else {
                    VentaProducto vp = em.find(VentaProducto.class, select.getIdVentaProducto());
                    if (vp != null) {
                        vp.setCantidad(select.getCantidad());
                        vp.setCostoProducto(select.getCostoProducto());
                        vp.setIdEmpleadoTienda(select.getIdEmpleadoTienda());
                        em.merge(vp);
                    }
                }

                // --- INICIO: Lógica para Sincronizar Totales y Promociones ---
                // 1. Recarga la lista en memoria (necesario si hubo un DELETE)
                this.lstVentaProducto = cargar_productos(this.venta);
                this.venta.setVentaProductoList(this.lstVentaProducto);
                // Esto es crucial para que los totales no se queden desactualizados.
                sumar_productos();

                if (this.totalProductos == 0) {
                    //uTx.begin();
                    Query delQuery = this.em.createNativeQuery("DELETE FROM Venta WHERE idVenta = ?");
                    delQuery.setParameter(1, venta.getIdVenta());
                    delQuery.executeUpdate();
                    this.em.flush();
                    uTx.commit();

                    nueva_venta();
                } else {
                    this.em.flush();
                    uTx.commit();
                    this.aplicarPromociones();
                    guardar_venta_principal_solo();
                }
                // --- FIN: Lógica para Sincronizar Totales y Promociones ---
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Error al editar celda", ex);
            }
        }
    }

    public void carga_venta_edit() {
        try {
            this.lstVentaProducto = new ArrayList<>();
            this.lstVentaProducto = cargar_productos(this.venta);
            this.aplicarPromociones();
            //calcularTotal();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void buscar_producto() {
        try {
            if (!this.codigoBarras.equals("")) {
                this.query = this.em.createQuery("SELECT p FROM AlmacenProducto p WHERE p.baja = false AND p.codigoBarras = :codigoBarras "
                        + "AND p.idAlmacen.idTienda = :idTienda AND p.idAlmacen.idTienda.baja = false", AlmacenProducto.class);
                this.query.setParameter("idTienda", this.tienda);
                this.query.setParameter("codigoBarras", this.codigoBarras);
                BigDecimal cantidad = BigDecimal.ZERO;
                if (!this.query.getResultList().isEmpty()) {

                    final AlmacenProducto ap = (AlmacenProducto) this.query.setMaxResults(1).getSingleResult();
                    VentaProducto vp = new VentaProducto();
                    if (this.lstVentaProducto == null) {
                        this.lstVentaProducto = new ArrayList<>();
                    } else {
                        /**
                         * Validamos si el arreglo contiene el mismo producto. *
                         */
                        int cont = 0;
                        boolean existeProducto = false;
                        for (VentaProducto ventaProducto : this.lstVentaProducto) {
                            if (ap.getIdAlmacenProducto().equals(ventaProducto.getIdAlmacenProducto().getIdAlmacenProducto())) {
                                existeProducto = true;
                                cantidad = ventaProducto.getCantidad();
                                break;
                            } else {
                                cont++;
                            }
                        }

                        if (existeProducto) {
                            vp = this.lstVentaProducto.get(cont);
                            this.lstVentaProducto.remove(cont);
                        } else {
                            vp = new VentaProducto();
                        }
                    }

                    /**
                     * Se busca el precio del producto *
                     */
                    ProductoPrecio pp = new ProductoPrecio();
                    this.query = this.em.createQuery("SELECT p FROM ProductoPrecio p "
                            + "WHERE p.baja = false AND p.idProducto = :idProducto", ProductoPrecio.class);
                    this.query.setParameter("idProducto", ap.getIdProductoColorTipoMaterial().getIdProducto());
                    if (this.query.getResultList().size() > 0) {
                        pp = (ProductoPrecio) this.query.setMaxResults(1).getSingleResult();
                    } else {
                        this.codigoBarras = "";
                        FacesUtil.addErrorMessage(null, this.bundleLabel.getString("producto"),
                                this.bundleMessage.getString("sin_precio"));
                        return;
                    }

                    vp.setIdVenta(this.venta);
                    vp.setCantidad(cantidad.add(BigDecimal.ONE));
                    vp.setIdAlmacenProducto(ap);
                    vp.setIdProductoColorTipoMaterial(ap.getIdProductoColorTipoMaterial());
                    vp.setIdTalla(ap.getIdTalla());
                    vp.setIdEmpleadoTienda(this.empleadoTienda);
                    vp.setCostoProducto(pp.getEnOferta() ? pp.getPrecioOferta() : pp.getPrecioRegular());
                    vp.setCostoOriginal(pp.getPrecioRegular());
                    vp.setOferta(pp.getEnOferta());

                    if (this.venta.getIdVenta() == null) {
                        // Si es la primera vez, guarda la Venta principal y obtén su ID
                        guardar_venta_principal_solo();
                        vp.setIdVenta(this.venta); // Asigna la Venta persistida a VentaProducto
                    }

                    if (this.lstVentaProducto == null) {
                        this.lstVentaProducto = new ArrayList<>();
                    }

                    // Reemplaza la lógica de búsqueda y remoción en la lista
                    Optional<VentaProducto> existingVp = this.lstVentaProducto.stream()
                            .filter(item -> ap.getIdAlmacenProducto().equals(item.getIdAlmacenProducto().getIdAlmacenProducto()))
                            .findFirst();

                    if (existingVp.isPresent()) {
                        VentaProducto vpToUpdate = existingVp.get();
                        vpToUpdate.setCantidad(vpToUpdate.getCantidad().add(BigDecimal.ONE)); // Incrementa la cantidad
                        // Asigna los otros atributos de precio/oferta si es necesario
                    } else {
                        // Si es un producto nuevo en la lista, añádelo (ya tiene la cantidad 1)
                        this.lstVentaProducto.add(vp);
                    }

                    // Ahora, guarda la Venta (actualiza totales, promociones y VentaProductos)
                    guardar_venta();

                    // Recarga la lista desde la BD para asegurar consistencia (si TaskVentaProducto no la retorna)
                    this.lstVentaProducto = cargar_productos(this.venta);
                    // --- Fin Cambios Clave ---                    
                    this.codigoBarras = "";
                } else {
                    this.codigoBarras = "";
                    FacesUtil.addErrorMessage(null, this.bundleLabel.getString("producto"), this.bundleMessage.getString("producto_inexistente"));
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void guardar_venta() {
        try {
            //calcularTotal();
            this.aplicarPromociones();
            /**
             * Este proceso se hace porque al guardar la venta, el ProductoVenta
             * se regresa a su valor original.
             */
            if (this.venta.getIdVenta() == null) {
                Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(fecha);
                int anios = calendar.get(Calendar.YEAR);
                this.query = this.em.createQuery("SELECT v FROM Venta v "
                        + "WHERE v.idTienda = :idTienda AND v.anio = :year "
                        + "AND v.idCajaCorte.idCaja = :idCaja ORDER BY v.idVenta DESC", Venta.class);
                this.query.setParameter("idCaja", this.cajaCorte.getIdCaja());
                this.query.setParameter("idTienda", this.tienda);
                this.query.setParameter("year", anios);
                if (this.query.getResultList().size() > 0) {
                    Venta ventaTmp = (Venta) this.query.setMaxResults(1).getSingleResult();
                    this.venta.setConsecutivo(ventaTmp.getConsecutivo() + 1);
                } else {
                    this.venta.setConsecutivo(1);
                }
                this.venta.setVentaProductoList(null);
                if (this.venta.getIdCliente() == null) {
                    this.query = em.createQuery("SELECT c FROM Cliente c WHERE c.idEmpresa = :idEmpresa "
                            + "AND c.idPersona.nombre = :nombre", Cliente.class);
                    query.setParameter("nombre", "PÚBLICO");
                    query.setParameter("idEmpresa", this.empresa);
                    Cliente cliente = new Cliente();
                    cliente = (Cliente) query.setMaxResults(1).getSingleResult();
                    this.venta.setIdCliente(cliente);
                }

                uTx.begin();
                em.persist(venta);
                em.flush();
                uTx.commit();
            } else {
                this.venta.setVentaProductoList(null);
            }
            //new TaskVentaProducto(this.em, this.uTx, this.lstVentaProducto);
            new TaskVentaProducto(this.em, this.uTx, this.venta, this.lstVentaProducto, this.lstVentaPromocion);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void aplicarPromociones() {
        try {
            this.lstVentaPromocion = promocionService.aplicarPromociones(this.lstVentaProducto, this.empresa);
            //uTx.begin();
            for (VentaProducto vp : this.lstVentaProducto) {
                //this.em.merge(vp);
            }
//            this.em.flush();
//            uTx.commit();
            this.calcularTotal();
        } catch (Exception ee) {
        }
    }

    private void contar_ventas_pendientes() {
        try {
            this.query = this.em.createQuery(
                    "SELECT v FROM Venta v WHERE v.baja = false "
                    + "AND v.compraFinalizada = false AND v.idTienda = :tienda "
                    + "AND v.marcarComoApartado = false "
                    + "AND v.idCajaCorte = :cajaCorte", Venta.class);

            this.query.setParameter("cajaCorte", this.cajaCorte);
            this.query.setParameter("tienda", this.tienda);

            this.lstVentasPendientes = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al contar ventas pendientes", ee);
            this.lstVentasPendientes = Collections.emptyList(); // Evita listas nulas
        }
    }

    private void contar_ventas_apartadas() {
        try {
            this.query = this.em.createQuery("SELECT v FROM Apartado v WHERE v.idVenta.baja = false "
                    + "AND v.idVenta.compraFinalizada = false AND v.idVenta.idTienda = :tienda AND v.depachado = false "
                    + "AND v.cancelado = false", Apartado.class);
            this.query.setParameter("tienda", this.tienda);
            this.lstVentasApartados = new ArrayList<>();
            this.lstVentasApartados = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_venta(Venta venta) {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.venta = venta;

            this.lstVentaProducto = cargar_productos(this.venta);
            if (this.lstVentaProducto == null) {
                this.lstVentaProducto = new ArrayList<>();
            }

            // Inicializar acumulador de promociones
            this.valorDescuentoPromocion = 0.0; // o BigDecimal.ZERO según tu declaración

            double totalVenta = this.venta.getTotal() != null ? this.venta.getTotal() : 0.0;

            if (totalVenta == 0.0) {
                double subtotalCalculado = 0.0;

                for (VentaProducto vp : this.lstVentaProducto) {
                    if (vp.getCantidad() != null && vp.getCantidad().compareTo(BigDecimal.ZERO) > 0) {
                        double cantidad = vp.getCantidad().doubleValue();
                        double costo = vp.getCostoProducto() != null ? vp.getCostoProducto() : 0.0;

                        subtotalCalculado += (cantidad * costo);

                        if (vp.getDescuentoPromocion() != null) {
                            // Si valorDescuentoPromocion es double:
                            this.valorDescuentoPromocion += vp.getDescuentoPromocion();
                        }
                    }
                }

                this.venta.setSubTotal(subtotalCalculado);
                this.venta.setTotal(subtotalCalculado);
            } else {
                for (VentaProducto vp : this.lstVentaProducto) {
                    if (vp.getCantidad() != null && vp.getCantidad().compareTo(BigDecimal.ZERO) > 0) {
                        if (vp.getDescuentoPromocion() != null) {
                            this.valorDescuentoPromocion += vp.getDescuentoPromocion();
                        }
                    }
                }
            }

            // Cálculo de Descuento
            if (Boolean.TRUE.equals(this.venta.getAplicaDescuento()) && this.venta.getIdTipoDescuento() != null) {
                double montoDesc = this.venta.getMontoDescuento() != null ? this.venta.getMontoDescuento() : 0.0;
                double subTotal = this.venta.getSubTotal() != null ? this.venta.getSubTotal() : 0.0;

                if (this.venta.getIdTipoDescuento().getSimbolo() != null && this.venta.getIdTipoDescuento().getSimbolo().contains("$")) {
                    this.valorDescuento = montoDesc;
                } else {
                    this.valorDescuento = subTotal * (montoDesc / 100.0);
                }
            } else {
                this.valorDescuento = 0.0;
            }

            // Cálculo de IVA
            if (Boolean.TRUE.equals(this.venta.getIncluyeIva())) {
                double subTotal = this.venta.getSubTotal() != null ? this.venta.getSubTotal() : 0.0;
                double porcentajeIva = this.venta.getPorcentajeIva() != null ? this.venta.getPorcentajeIva() : 0.0;

                this.valorIva = subTotal * (porcentajeIva / 100.0);
            } else {
                this.valorIva = 0.0;
            }

            sumar_productos();
            current.executeScript("PF('poppendiente').hide();");

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar la venta", ee);
        }
    }

    public void cargar_apartado(Apartado apartado) {
        try {
            if (apartado == null || apartado.getIdVenta() == null) {
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("error"), "El apartado seleccionado no contiene una venta válida.");
                return;
            }

            PrimeFaces current = PrimeFaces.current();
            this.venta = apartado.getIdVenta();
            this.empleadoTienda = null;

            this.lstVentaProducto = cargar_productos(this.venta);
            if (this.lstVentaProducto == null) {
                this.lstVentaProducto = new ArrayList<>();
            }

            double totalVenta = this.venta.getTotal() != null ? this.venta.getTotal() : 0.0;

            if (totalVenta == 0.0) {
                double subtotalCalculado = 0.0;

                for (VentaProducto vp : this.lstVentaProducto) {
                    if (vp.getCantidad() != null && vp.getCantidad().compareTo(BigDecimal.ZERO) > 0) {
                        double cantidad = vp.getCantidad().doubleValue();
                        double costo = vp.getCostoProducto() != null ? vp.getCostoProducto() : 0.0;

                        subtotalCalculado += (cantidad * costo);
                    }
                }

                this.venta.setSubTotal(subtotalCalculado);
                this.venta.setTotal(subtotalCalculado);
            }

            // Cálculo de Descuento
            if (Boolean.TRUE.equals(this.venta.getAplicaDescuento()) && this.venta.getIdTipoDescuento() != null) {
                double montoDesc = this.venta.getMontoDescuento() != null ? this.venta.getMontoDescuento() : 0.0;
                double subTotal = this.venta.getSubTotal() != null ? this.venta.getSubTotal() : 0.0;
                double totalActual = this.venta.getTotal() != null ? this.venta.getTotal() : 0.0;

                if (this.venta.getIdTipoDescuento().getSimbolo() != null && this.venta.getIdTipoDescuento().getSimbolo().contains("$")) {
                    this.valorDescuento = montoDesc;
                } else {
                    this.valorDescuento = subTotal * (montoDesc / 100.0);
                }

                this.venta.setTotal(totalActual - this.valorDescuento);
            } else {
                this.valorDescuento = 0.0;
            }

            // Cálculo de IVA
            if (Boolean.TRUE.equals(this.venta.getIncluyeIva())) {
                double subTotal = this.venta.getSubTotal() != null ? this.venta.getSubTotal() : 0.0;
                double porcentajeIva = this.venta.getPorcentajeIva() != null ? this.venta.getPorcentajeIva() : 0.0;

                this.valorIva = subTotal * (porcentajeIva / 100.0);
            } else {
                this.valorIva = 0.0;
            }

            cargarEmpleados();
            this.lstCliente = this.clienteBean.cargar_clientes(this.empresa);
            sumar_productos();
            current.executeScript("PF('popvapartado').hide();");

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar el apartado", ee);
        }
    }

    public List<VentaProducto> cargar_productos(Venta venta) {
        List<VentaProducto> lstVentProd = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT v FROM VentaProducto v "
                    + "WHERE v.baja = false AND v.idVenta = :venta "
                    + "ORDER BY v.idProductoColorTipoMaterial.idProducto.idMarca.nombre, v.idProductoColorTipoMaterial.idProducto.clave, "
                    + "v.idProductoColorTipoMaterial.idColor.nombre, v.idTalla.mex", VentaProducto.class);
            this.query.setParameter("venta", venta);
            lstVentProd = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        return lstVentProd;
    }

    public int contar_productos_pendiente(List<VentaProducto> lstVentaProd) {
        if (lstVentaProd == null) {
            return 0;
        }

        BigDecimal totalCantidad = lstVentaProd.stream()
                .filter(vp -> vp != null && Boolean.FALSE.equals(vp.getBaja()))
                .map(VentaProducto::getCantidad)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return totalCantidad.intValue();
    }

    public void mostrar_pendientes() {
        try {
            PrimeFaces current = PrimeFaces.current();
            contar_ventas_pendientes();
            current.executeScript("PF('poppendiente').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void mostrar_apartados() {
        try {
            PrimeFaces current = PrimeFaces.current();
            //contar_ventas_apartadas();
            current.executeScript("PF('popvapartado').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<VentaProducto> depurar_productos_pendiente(List<VentaProducto> lstVentaProd) {
        try {
            List<VentaProducto> lstTmp = new ArrayList<>();
            for (VentaProducto vp : lstVentaProd) {
                if (!vp.getBaja()) {
                    lstTmp.add(vp);
                }
            }
            return lstTmp;
        } catch (Exception ee) {
            return null;
        }
    }

    public void borrar_venta(Venta venta) {
        try {
            uTx.begin();
            venta.setBaja(true);
            this.em.merge(venta);
            this.em.flush();

            uTx.commit();
            this.bitacoraService.registrar("VENTA_BORRADA", "Venta", venta.getIdVenta(), null, "baja=true (venta pendiente)");
            contar_ventas_pendientes();
            TaskBajaVentaProducto taskBajaVentaProducto = new TaskBajaVentaProducto(em, uTx, venta);
            taskBajaVentaProducto.ejecutarTarea();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void borrar_apartado(Apartado apartado) {
        try {
            /**
             * Se da de baja el apartado y la venta *
             */
            uTx.begin();
            apartado.setCancelado(true);
            apartado.setFechaCancelacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.merge(apartado);
            Venta venta = apartado.getIdVenta();
            venta.setBaja(true);
            this.em.merge(venta);

            this.em.flush();
            uTx.commit();

            /**
             * Se vuelven a integrar los productos al almacén *
             */
            TaskEntradaCancelarApartado tarea1 = new TaskEntradaCancelarApartado(this.em, uTx, this.usuario, apartado, this.inventarioService);
            tarea1.ejecutarTarea();
            TaskBajaVentaProducto tarea2 = new TaskBajaVentaProducto(em, uTx, venta);
            tarea2.ejecutarTarea();
            this.bitacoraService.registrar("APARTADO_CANCELADO", "Apartado", apartado.getIdApartado(), null,
                    "venta=" + venta.getIdVenta() + "; baja=true");
            contar_ventas_apartadas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void quitar_producto(VentaProducto vp) {
        try {
            uTx.begin();
            Query delQuery = this.em.createNativeQuery("DELETE FROM VentaProducto WHERE idVentaProducto = ?");
            delQuery.setParameter(1, vp.getIdVentaProducto());
            delQuery.executeUpdate();

            Venta venta = vp.getIdVenta();
            vp = null;
            this.lstVentaProducto = cargar_productos(venta);
            this.venta.setVentaProductoList(this.lstVentaProducto);
            sumar_productos();

            if (this.totalProductos == 0) {
                //uTx.begin();
                delQuery = this.em.createNativeQuery("DELETE FROM Venta WHERE idVenta = ?");
                delQuery.setParameter(1, venta.getIdVenta());
                delQuery.executeUpdate();
                this.em.flush();
                uTx.commit();

                nueva_venta();
            } else {
                this.em.flush();
                uTx.commit();
                this.aplicarPromociones();
                guardar_venta_principal_solo();

            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void guardar_venta_principal_solo() {
        try {
            uTx.begin();
            if (this.venta.getIdVenta() == null) {
                Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(fecha);
                int anios = calendar.get(Calendar.YEAR);
                //Se cambia el cálculo de consecutivo aquí
                if (this.cajaCorte != null) {
                    this.query = this.em.createQuery("SELECT v FROM Venta v "
                            + "WHERE v.idTienda = :idTienda AND v.anio = :year "
                            + "AND v.idCajaCorte.idCaja = :idCaja ORDER BY v.idVenta DESC", Venta.class);
                    this.query.setParameter("idCaja", this.cajaCorte.getIdCaja());
                    this.query.setParameter("idTienda", this.tienda);
                    this.query.setParameter("year", anios);
                    if (this.query.getResultList().size() > 0) {
                        Venta ventaTmp = (Venta) this.query.setMaxResults(1).getSingleResult();
                        this.venta.setConsecutivo(ventaTmp.getConsecutivo() + 1);
                    } else {
                        this.venta.setConsecutivo(1);
                    }
                } else {
                    this.venta.setConsecutivo(1);
                }
                em.persist(venta);
            } else {
                // Solo actualiza la entidad Venta, que contiene los totales
                em.merge(this.venta);
            }
            em.flush();
            uTx.commit();
        } catch (Exception ee) {

            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void nuevo_cliente() {
        PrimeFaces primeFaces = PrimeFaces.current();
        this.clienteBean.setEmpresa(this.empresa);
        this.clienteBean.nuevo_cliente_venta();
        primeFaces.executeScript("PF('popcliente').show();");
    }

    public void guardar_cliente() {
        try {
            if (this.clienteBean.getCliente() != null) {
                if (this.clienteBean.getCliente().getIdPersona().getNombre() != null) {
                    this.clienteBean.guardar();
                    this.lstCliente = this.clienteBean.cargar_clientes(this.empresa);
                    this.venta.setIdCliente(this.clienteBean.getCliente());
                    FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
                } else {
                    this.enviarTicketPorCorreo = false;
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void cargar_catalogos_busqueda() {
        this.productoBean.cargar_catalogos();
        this.lstMarca = new ArrayList<>();
        this.lstMarca = this.productoBean.getLstMarca();
        this.lstLinea = new ArrayList<>();
        this.lstLinea = this.productoBean.getLstLinea();
        this.lstAlmacenProducto = null;
        this.tags = null;
        this.lstColores = new ArrayList();
        this.lstColores = this.productoBean.getLstColores();
    }

    public void buscar_producto_almacen() {
        try {
            PrimeFaces current = PrimeFaces.current();
            cargar_catalogos_busqueda();
            this.lstAlmacenProducto = null;
            this.lstProductosSeleccionados = null;
            this.lazyModelProducto = null;
            this.lstProductosSeleccionados = new ArrayList<>();
            this.itemsVentaMap = new HashMap<>();
            this.lstVentaProductoTemp = new ArrayList<>();
            this.lstVentaProductoTemp = null;
            this.marca = null;
            this.modelo = null;
            this.linea = null;
            this.tags = null;
            this.colorDescr = null;
            this.talla = null;
            this.cantidadesSeleccionadasParaVenta = new HashMap<>();
            current.executeScript("PF('popproducto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_producto_almacen() {
        try {
            if (this.marca == null && this.linea == null
                    && (this.modelo == null || this.modelo.equals(""))
                    && (this.tags == null || this.tags.isEmpty())
                    && (this.colorDescr == null || this.colorDescr.equals(""))
                    && (this.talla == null || this.talla.equals(""))) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_parametro"), "");
            } else {
                this.lazyModelProducto = new AlmacenProductoLazyDataModel(this.em, this.marca, this.linea,
                        this.modelo, this.colorDescr, this.talla, this.verOtrasTiendas, this.tags,
                        this.empresa, this.tienda);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void quitar_producto_seleccionados(VentaProducto vp) {
        try {
            this.lstVentaProductoTemp.remove(vp);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popproductosselec').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void aplicarDescuento() {
        if (this.venta.getAplicaDescuento()) {
            this.calcularTotal();
            PrimeFaces.current().executeScript("PF('popdescuento').show();");
        }
    }

    public void calcularTotal() {
        try {
            if (this.lstVentaProducto == null) {
                return;
            }

            double montoIva = 0d;

            // Suma de productos con oferta
            double montoOferta = this.lstVentaProducto.stream()
                    .filter(vp -> vp != null
                    && Boolean.TRUE.equals(vp.getOferta())
                    && vp.getCantidad() != null
                    && vp.getCantidad().compareTo(BigDecimal.ZERO) > 0)
                    .mapToDouble(vp -> (vp.getCostoProducto() != null ? vp.getCostoProducto() : 0d) * vp.getCantidad().doubleValue())
                    .sum();

            // Suma de productos sin oferta
            double montoSinOferta = this.lstVentaProducto.stream()
                    .filter(vp -> vp != null
                    && !Boolean.TRUE.equals(vp.getOferta())
                    && vp.getCantidad() != null
                    && vp.getCantidad().compareTo(BigDecimal.ZERO) > 0)
                    .mapToDouble(vp -> (vp.getCostoProducto() != null ? vp.getCostoProducto() : 0d) * vp.getCantidad().doubleValue())
                    .sum();

            double montoDescuento = 0d;
            double subTotalConDescuento = 0d;
            double subTotalSinDescuento = 0d;
            this.valorDescuentoPromocion = 0d;
            double total = 0d;

            if (this.venta != null && this.venta.getSubTotal() != null) {

                // Acumular el descuento por promoción
                for (VentaProducto vp : this.lstVentaProducto) {
                    if (vp != null && vp.getDescuentoPromocion() != null) {
                        this.valorDescuentoPromocion += vp.getDescuentoPromocion();
                    }
                }

                if (Boolean.TRUE.equals(this.venta.getAplicaDescuento())) {
                    if (Boolean.TRUE.equals(this.venta.getPermitirDescuentoOfertas())) {
                        montoSinOferta += montoOferta;
                        montoOferta = 0d; // Se anula porque ya se sumó al montoSinOferta
                    }

                    if (montoSinOferta > 0d) {
                        if (this.venta.getIdTipoDescuento() != null) {
                            double montoDescVenta = this.venta.getMontoDescuento() != null ? this.venta.getMontoDescuento() : 0d;

                            if ("$".equals(this.venta.getIdTipoDescuento().getSimbolo())) {
                                this.valorDescuento = montoDescVenta;
                                montoDescuento = Math.max(0d, montoSinOferta - this.valorDescuento);
                            } else {
                                this.valorDescuento = Math.round(montoSinOferta * (montoDescVenta / 100.0));
                                montoDescuento = Math.max(0d, montoSinOferta - this.valorDescuento);
                            }
                        }
                    }
                } else {
                    this.valorDescuento = 0d;
                }

                subTotalSinDescuento = montoSinOferta + montoOferta;
                subTotalConDescuento = montoOferta + montoDescuento;

                double porcentajeIva = (this.venta.getPorcentajeIva() != null) ? this.venta.getPorcentajeIva() : 0d;
                boolean incluyeIva = Boolean.TRUE.equals(this.venta.getIncluyeIva());

                if (this.valorDescuento > 0d) {
                    montoIva = incluyeIva ? (subTotalConDescuento * porcentajeIva) / 100.0 : 0d;
                    total = subTotalConDescuento + montoIva;
                } else {
                    montoIva = incluyeIva ? (subTotalSinDescuento * porcentajeIva) / 100.0 : 0d;
                    total = subTotalSinDescuento + montoIva;
                }

                // Se aplica el descuento acumulado de la promoción
                total -= this.valorDescuentoPromocion;

                this.valorIva = montoIva;
                this.venta.setSubTotal(subTotalSinDescuento);
                this.venta.setTotal(total);
            }

            sumar_productos();

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al calcular el total de la venta", ee);
        }
    }

    // <editor-fold defaultstate="collapsed" desc="Todo lo relacionado con el cobro">
    public void generar_cobro() {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.comision = 0d;
            this.valorComision = 0d;
            this.lstFormaPago = this.formaPagoBean.cargarFormaPagoVentas();
            this.lstBanco = this.bancoBean.cargarBancoes();
            this.montoRestante = this.venta.getTotal();
            this.permitirGuardarVenta = false;
            this.permitirGenerarCupon = false;
            this.estadoPagoTerminal = "";
            calcular_comision_();
            if (this.venta.getMarcarComoApartado()) {
                this.montoRestante = (this.venta.getTotal() - (this.venta.getMontoAbonado() == null ? 0d : this.venta.getMontoAbonado()));
                restar_montos();
            }
            current.executeScript("PF('popcobro').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_cobro() {
        if (this.cobroEnProceso) {
            LOG.log(Level.WARNING, "Cobro ignorado: ya hay uno en proceso");
            return;
        }
        this.cobroEnProceso = true;
        java.util.List listasVentaProducto = null, listasVentaCancelada = null, listasVentaPromocion = null;
        boolean cobroConfirmado = false;
        try {
            PrimeFaces current = PrimeFaces.current();
            uTx.begin();
            // Se guardan las listas para restaurarlas si el cobro falla y el usuario reintenta
            listasVentaProducto = this.venta.getVentaProductoList();
            listasVentaCancelada = this.venta.getVentaCanceladaList();
            listasVentaPromocion = this.venta.getVentaPromocionList();
            this.venta.setVentaProductoList(null);
            this.venta.setVentaCanceladaList(null);
            this.venta.setVentaPromocionList(null);
            this.venta.setFechaVenta(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.venta.setCompraFinalizada(Boolean.TRUE);
            this.venta.setMontoVenta(this.venta.getSubTotal());
            if (this.venta_clon != null) {
                this.venta.setOtroMonto(this.venta_clon.getOtroMonto());
            }
            this.em.merge(this.venta);
            if (Boolean.TRUE.equals(this.venta.getCuponDevolucion())) {
                // Bloqueo pesimista: evita que el mismo cupón se cobre dos veces en paralelo
                Devolucion dev = this.em.find(Devolucion.class, this.venta.getIdDevolucion().getIdDevolucion(),
                        jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
                if (dev == null || Boolean.TRUE.equals(dev.getAplicado())) {
                    throw new IllegalStateException("El cupón de devolución ya fue aplicado o no existe");
                }
                dev.setAplicado(true);
                dev.setFechaCobro(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                this.em.merge(dev);
            }

            if (!this.venta.getMarcarComoApartado()) {
                // Misma transacción del cobro: si algo falla, no queda venta sin descontar ni descuento sin venta
                this.inventarioService.descontarPorVenta(this.venta, this.usuario);
            } else {
                this.query = this.em.createQuery("SELECT a FROM Apartado a WHERE a.idVenta = :venta", Apartado.class);
                this.query.setParameter("venta", this.venta);
                Apartado apa = new Apartado();
                apa = (Apartado) this.query.getSingleResult();
                apa.setDepachado(true);
                apa.setFechaApartado(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                em.merge(apa);
            }

            this.em.flush();
            uTx.commit();
            cobroConfirmado = true;
            this.bitacoraService.registrar("VENTA_COBRADA", "Venta", this.venta.getIdVenta(), null,
                    "total=" + this.venta.getTotal() + "; subtotal=" + this.venta.getSubTotal()
                    + "; efectivo=" + this.venta.getMontoEfectivo() + "; otroMonto=" + this.venta.getOtroMonto());

            enviarPush(0, nz(this.venta.getTotal()), 0d, this.venta.getConsecutivo());

            TaskAdministrarCaja taskAdministrarCaja = new TaskAdministrarCaja(em, uTx, this.venta, cajaCorte);

            boolean mostrarTicket = false;
            try {
                mostrarTicket = configuracionBean.getConfiguracion().getMostrarPdfTicket() == null ? false : configuracionBean.getConfiguracion().getMostrarPdfTicket();
            } catch (NullPointerException npe) {
            }
            generarTicketVentaServer(this.venta);
            if (mostrarTicket) {
                current.executeScript("PF('poppreview').show();");
            } else if (this.enviarTicketPorCorreo && this.imprimirTicket) {
                Contacto contacto = new Contacto();
                this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.idPersona = :idPersona", Contacto.class);
                this.query.setParameter("idPersona", this.venta.getIdCliente().getIdPersona());
                if (!this.query.getResultList().isEmpty()) {
                    contacto = (Contacto) this.query.setMaxResults(1).getSingleResult();
                    new TaskSendMail(contacto.getCorreoElectronico().toLowerCase().trim(),
                            "Comprobante de compra", em, this.venta, FacesContext.getCurrentInstance().getExternalContext());
                } else {
                    new TaskSendMail(this.email.toLowerCase().trim(),
                            "Comprobante de compra", em, this.venta, FacesContext.getCurrentInstance().getExternalContext());
                }
                if (this.tiendaDispositivo != null) {
                    AmxPrintConf impr = new AmxPrintConf();
                    impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                    impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                    impr.setFileToPrint(this.tmpFileToPrint);
                    List<AmxPrintConf> lst = new ArrayList<>();
                    lst.add(impr);
                    this.impresionBean.setImpresion(lst);
                    this.impresionBean.enviar_impresion();
                }

                nueva_venta();
            } else if (this.enviarTicketPorCorreo) {
                Contacto contacto = new Contacto();
                this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.idPersona = :idPersona", Contacto.class);
                this.query.setParameter("idPersona", this.venta.getIdCliente().getIdPersona());
                if (!this.query.getResultList().isEmpty()) {
                    contacto = (Contacto) this.query.setMaxResults(1).getSingleResult();
                    new TaskSendMail(contacto.getCorreoElectronico().toLowerCase().trim(),
                            "Comprobante de compra", em, this.venta, FacesContext.getCurrentInstance().getExternalContext());
                } else {
                    new TaskSendMail(this.email.toLowerCase().trim(),
                            "Comprobante de compra", em, this.venta, FacesContext.getCurrentInstance().getExternalContext());
                }
                nueva_venta();
            } else if (this.imprimirTicket) {
                AmxPrintConf impr = new AmxPrintConf();
                impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                impr.setFileToPrint(this.tmpFileToPrint);
                List<AmxPrintConf> lst = new ArrayList<>();
                lst.add(impr);
                this.impresionBean.setImpresion(lst);
                this.impresionBean.enviar_impresion();
                nueva_venta();
            } else {
                nueva_venta();
            }
            this.permitirGuardarVenta = false;
            this.permitirGenerarCupon = false;
            limpiar_campos_cobro();
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            // Sin rollback la transacción queda abierta y los siguientes cobros fallan en uTx.begin()
            TxUtil.rollback(uTx);
            if (!cobroConfirmado) {
                // La transacción no se confirmó: se deja la venta como estaba para poder reintentar
                try {
                    this.venta.setVentaProductoList(listasVentaProducto);
                    this.venta.setVentaCanceladaList(listasVentaCancelada);
                    this.venta.setVentaPromocionList(listasVentaPromocion);
                    this.venta.setCompraFinalizada(Boolean.FALSE);
                } catch (Exception restore) {
                    LOG.log(Level.WARNING, "No se pudo restaurar el estado de la venta", restore);
                }
            }
            LOG.log(Level.SEVERE, "Error al guardar el cobro", ee);
            FacesUtil.addErrorMessage(null, cobroConfirmado
                    ? "El cobro se registró, pero falló un paso posterior (ticket, correo o impresión). Revise la venta."
                    : "No se pudo registrar el cobro. Revise los datos e intente de nuevo.", "");
        } finally {
            this.cobroEnProceso = false;
        }
    }

    public void enviar_cambio_cupon() {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis((MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime())).getTime());
            this.devolucion = new Devolucion();
            this.devolucion.setIdEmpresa(this.empresa);
            this.devolucion.setIdTienda(this.tienda);
            this.devolucion.setIdVenta(this.venta);
            this.venta.setCambioComoCupon(true);
            this.devolucion.setAnio(cal.get(Calendar.YEAR));
            this.devolucion.setAplicado(false);
            this.devolucion.setFechaDevolucion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.devolucion.setMontoTotal(this.cambio);
            this.devolucion.setFechaDevolucion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            cal.add(Calendar.DATE, this.configuracionBean.getConfiguracion().getMaxDiasCambios());
            this.devolucion.setFechaLimiteCobro(cal.getTime());
            generar_cupon_devolucion_sin_detalle();
            this.cambio = 0d;
            guardar_cobro();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void limpiar_campos_cobro() {
        this.venta.setMontoEfectivo(0d);
        this.venta.setOtroMonto(0d);
        this.valorComision = (0d);
        this.comision = 0d;
        this.cambio = 0;
        this.montoRestante = 0;
        this.codigoDevolucion = "";
        this.enviarTicketPorCorreo = false;
        this.imprimirTicket = true;
    }

    public void restar_montos() {
        try {
            // 1. Normalización de valores nulos a 0.0
            // Todo se redondea a centavos: con doubles 0.1+0.2 != 0.3 dejaba un restante de 1e-16
            // y el botón de cobrar se quedaba deshabilitado.
            double total = redondear(obtenerValorValido(this.venta.getTotal()));
            double efectivo = redondear(obtenerValorValido(this.venta.getMontoEfectivo()));
            double devolucion = (Boolean.TRUE.equals(this.venta.getCuponDevolucion()))
                    ? redondear(obtenerValorValido(this.venta.getMontoDevolucion())) : 0.0;
            double abonado = (Boolean.TRUE.equals(this.venta.getMarcarComoApartado()))
                    ? redondear(obtenerValorValido(this.venta.getMontoAbonado())) : 0.0;
            double otroMonto = redondear(obtenerValorValido(this.venta.getOtroMonto()));

            if (!Boolean.TRUE.equals(this.venta.getCuponDevolucion())) {
                this.venta.setMontoDevolucion(0d);
            }
            this.venta.setMontoEfectivo(efectivo);

            // 2. Determinar la deuda a cubrir (Total - Descuentos/Abonos/Otros Pagos)
            double totalAbonosNoEfectivo = devolucion + abonado + otroMonto;
            double aPagarSinEfectivo = redondear(total - totalAbonosNoEfectivo);

            // 3. Determinar el saldo restante por pagar y el cambio en efectivo
            if (efectivo >= aPagarSinEfectivo) {
                this.montoRestante = 0.0;
                // El cambio surge solo si el efectivo entregado supera la deuda neta restante
                this.cambio = redondear((aPagarSinEfectivo > 0) ? (efectivo - aPagarSinEfectivo) : efectivo);
            } else {
                this.montoRestante = redondear(aPagarSinEfectivo - efectivo);
                this.cambio = 0.0;
            }

            // 4. Banderas de control para UI / Guardado
            if (this.cambio > 0 && efectivo == 0.0) {
                this.permitirGuardarVenta = false;
                this.permitirGenerarCupon = true;
            } else {
                this.permitirGuardarVenta = this.montoRestante <= 0;
                this.permitirGenerarCupon = this.cambio > 0;
            }

            // 5. Clonación del estado de la venta
            this.venta_clon = (Venta) this.venta.clone();

            this.calcular_comision_();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al calcular montos de la venta", ee);
            FacesUtil.addErrorMessage(null, "No se pudieron calcular los montos. Verifique los importes capturados.", "");
        }
    }

    /**
     * Redondea a 2 decimales (centavos) con HALF_UP.
     */
    private static double redondear(double valor) {
        return java.math.BigDecimal.valueOf(valor).setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Máximo que se puede capturar como "otro pago": total - cupón - abono -
     * efectivo, nunca negativo.
     */
    public double getMaxOtroMonto() {
        try {
            double total = redondear(obtenerValorValido(this.venta.getTotal()));
            double efectivo = redondear(obtenerValorValido(this.venta.getMontoEfectivo()));
            double devolucion = Boolean.TRUE.equals(this.venta.getCuponDevolucion())
                    ? redondear(obtenerValorValido(this.venta.getMontoDevolucion())) : 0.0;
            double abonado = Boolean.TRUE.equals(this.venta.getMarcarComoApartado())
                    ? redondear(obtenerValorValido(this.venta.getMontoAbonado())) : 0.0;
            return Math.max(0.0, redondear(total - devolucion - abonado - efectivo));
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * Validador del campo "otro monto": se evalúa en servidor con los montos
     * vigentes, sin depender de un maxValue ya enviado al cliente.
     */
    public void validarOtroMonto(FacesContext ctx, jakarta.faces.component.UIComponent comp, Object valor) {
        if (valor == null) {
            return;
        }
        double monto = redondear(((Number) valor).doubleValue());
        double max = getMaxOtroMonto();
        if (monto > max) {
            throw new jakarta.faces.validator.ValidatorException(new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "El monto no puede exceder " + String.format("$%,.2f", max), null));
        }
    }

    public void calcular_comision_() {
        try {
            double otro = obtenerValorValido(this.venta.getOtroMonto());
            this.valorComision = redondear(otro + (otro * (this.comision / 100)));
        } catch (Exception ee) {
            LOG.log(Level.WARNING, "No se pudo calcular la comisión", ee);
        }
    }

    public void calcular_comision(AjaxBehaviorEvent event) {
        try {
            // El valor ya fue asignado a this.comision en UPDATE_MODEL_VALUES; solo hay que recalcular
            calcular_comision_();
        } catch (Exception ee) {
            LOG.log(Level.WARNING, "No se pudo calcular la comisión", ee);
        }
    }

    // Método auxiliar para evitar NullPointerException en wrappers Double
    private Double obtenerValorValido(Double monto) {
        return (monto != null) ? monto : 0.0;
    }

    public void borrar_archivo_temporal() {
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat(this.tmpFile);
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ee) {
        }
    }

    // </editor-fold>
    public void mandarReimpresion() {
        this.query = this.em.createQuery("SELECT v FROM Venta v WHERE v.anio = :year "
                + "AND v.idTienda = :idTienda "
                + "AND v.consecutivo = :folio", Venta.class)
                .setParameter("year", this.anio)
                .setParameter("folio", this.folio)
                .setParameter("idTienda", this.tienda);
        Venta vent = new Venta();
        if (this.query.getResultList().size() > 0) {
            vent = (Venta) this.query.setMaxResults(1).getSingleResult();
            try {
                if (vent.getBaja()) {
                    VentaCancelada vc = this.em.createQuery("SELECT c FROM VentaCancelada c WHERE c.idVenta = :venta", VentaCancelada.class)
                            .setParameter("venta", vent)
                            .getSingleResult();

                    FacesUtil.addErrorMessage(null, this.bundleLabel.getString("venta_cancelada") + " " + String.valueOf(vent.getConsecutivo()) + "/" + String.valueOf(vent.getAnio()), this.bundleMessage.getString("venta_cancelada") + " " + vc.getMotivoCancelacion());
                } else if (vent.getCompraFinalizada()) {
                    generarTicketVentaServer(vent);
                    if (this.tmpFile != null) {
                        PrimeFaces current = PrimeFaces.current();
                        current.executeScript("PF('poppreview').show();");
                        current.executeScript("PF('popreprint').hide();");
                    } else {
                        FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("error_reporte"));
                    }
                } else {
                    FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("venta_sin_termina"));
                }
//                generarTicketVentaLocal(vent);

            } catch (Exception ee) {
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("error_reporte"));
                return;
            }
        } else {
            FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("sin_registros"));
            return;
        }
        //this.folio = 0;
        //this.anio = 0;
    }

    public void mandarReimpresionCorte() {
        this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.idCaja = :caja AND c.corteFinalizado = true ORDER BY c.idCajaCorte DESC", CajaCorte.class)
                .setMaxResults(2)
                .setParameter("caja", this.caja);

        if (this.query.getResultList().size() > 0) {
            CajaCorte cc = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
            try {
                String host = MyUtil.getVariableAmbiente("main_host");
                String port = MyUtil.getVariableAmbiente("jasper_port");
                String url = MyUtil.getVariableAmbiente("path_reporte");
                String nombre_reporte = "&reportUnit=/reportes/reporte_corte&ID_CORTE=" + cc.getIdCajaCorte();
                url = host + ":" + port + "/" + url + nombre_reporte;
                String fileName = "corte_".concat(String.valueOf(cc.getNumeroCorte())).concat(".pdf");
                String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
                path = path.concat("/tmp/");
                path = path.concat(fileName);
                InputStream in = new URL(url).openStream();
                Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
                //this.tmpFile = url;
                this.tmpFile = "/tmp/" + fileName;
                this.tmpFileToPrint = url;
                LOG.log(Level.INFO, this.tmpFile);
//                this.tmpFile = url;
                if (this.tmpFile != null) {
                    PrimeFaces current = PrimeFaces.current();
                    current.executeScript("PF('poppreview').show();");
                    current.executeScript("PF('popreprintcorte').hide();");
                }
            } catch (Exception ee) {
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("corte_caja"), this.bundleMessage.getString("error_reporte"));
                LOG.log(Level.SEVERE, ee.getMessage(), ee);
                return;
            }
        } else {
            FacesUtil.addErrorMessage(null, this.bundleLabel.getString("corte_caja"), this.bundleMessage.getString("sin_registros"));
            return;
        }
        //this.folio = 0;
        //this.anio = 0;
    }

    private void generarTicketVentaServer(Venta vent) {
        try {
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/ticket&ID_VENTA=" + vent.getIdVenta();

            String fileName = "myticket".concat(String.valueOf(vent.getIdVenta())).concat(".pdf");
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            url = host + ":" + port + "/" + url + nombre_reporte;
            InputStream in = new URL(url).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
            //this.tmpFile = url;
            this.tmpFile = "/tmp/" + fileName;
            this.tmpFileToPrint = url;
            LOG.log(Level.INFO, this.tmpFile);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void cargar_dispositivos() {
        try {
            this.query = this.em.createQuery("SELECT d FROM TiendaDispositivo d "
                    + "WHERE d.idTienda = :idTienda AND d.baja = false AND d.actual = true", TiendaDispositivo.class);
            this.query.setParameter("idTienda", this.tienda);
            if (!this.query.getResultList().isEmpty()) {
                this.tiendaDispositivo = (TiendaDispositivo) this.query.setMaxResults(1).getSingleResult();
            } else {
                String titulo = this.bundleLabel.getString("dispositivo");
                String mensaje = this.bundleMessage.getString("sin_dispositivos");

// Sanitizar comillas simples y saltos de línea para evitar romper la sintaxis de JS
                String tituloEscapado = titulo.replace("'", "\\'").replace("\n", "\\n");
                String mensajeEscapado = mensaje.replace("'", "\\'").replace("\n", "\\n");

                String script = String.format(
                        "Swal.fire({"
                        + "  icon: 'error',"
                        + "  title: '%s',"
                        + "  text: '%s',"
                        + "  confirmButtonText: 'Aceptar'"
                        + "});",
                        tituloEscapado,
                        mensajeEscapado
                );

                PrimeFaces.current().executeScript(script);
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, e.getMessage(), e);
        }
    }

    public void sumar_productos() {
        if (this.lstVentaProducto == null) {
            this.totalProductos = 0;
            return;
        }

        this.totalProductos = this.lstVentaProducto.stream()
                .filter(vp -> vp != null && vp.getCantidad() != null)
                .mapToInt(vp -> vp.getCantidad().intValue())
                .sum();
    }

    public void agregar_seleccionado(AjaxBehaviorEvent event) {
        try {
            if (event == null || event.getComponent() == null) {
                return;
            }

            InputNumber in = (InputNumber) event.getComponent();
            AlmacenProducto ap = (AlmacenProducto) in.getAttributes().get("currentAlmacenProducto");

            if (ap == null) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "Producto no encontrado."));
                PrimeFaces.current().ajax().update("growl_ventas");
                return;
            }

            // Obtención segura de cantidad como BigDecimal
            Object value = in.getValue();
            BigDecimal cantidad = BigDecimal.ZERO;

            if (value instanceof BigDecimal) {
                cantidad = (BigDecimal) value;
            } else if (value instanceof Number) {
                cantidad = BigDecimal.valueOf(((Number) value).doubleValue());
            } else if (value != null) {
                try {
                    cantidad = new BigDecimal(value.toString());
                } catch (NumberFormatException e) {
                    cantidad = BigDecimal.ZERO;
                }
            }

            Long almacenProductId = ap.getIdAlmacenProducto() != null ? ap.getIdAlmacenProducto().longValue() : null;
            if (almacenProductId == null) {
                return;
            }

            VentaProducto existingVentaProducto = this.itemsVentaMap.get(almacenProductId);

            // --- Búsqueda de Precio ---
            ProductoPrecio pp = null;
            TypedQuery<ProductoPrecio> queryPrecio = this.em.createQuery(
                    "SELECT p FROM ProductoPrecio p WHERE p.baja = false "
                    + "AND p.idProducto = :idProducto", ProductoPrecio.class);
            queryPrecio.setParameter("idProducto", ap.getIdProductoColorTipoMaterial().getIdProducto());

            try {
                pp = queryPrecio.setMaxResults(1).getSingleResult();
            } catch (NoResultException | NonUniqueResultException e) {
                LOG.log(Level.WARNING, "Precio no encontrado para producto: " + ap.getIdProductoColorTipoMaterial().getIdProducto().getClave(), e);
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, "Advertencia",
                        this.bundleMessage.getString("sin_precio") + " para " + ap.getIdProductoColorTipoMaterial().getIdProducto().getClave()));
                in.setValue(null);
                PrimeFaces.current().ajax().update("growl_ventas");
                return;
            }

            boolean esCantidadMayorACero = cantidad != null && cantidad.compareTo(BigDecimal.ZERO) > 0;

            // Registro o remoción en la estructura de cantidades seleccionadas
            if (esCantidadMayorACero) {
                this.cantidadesSeleccionadasParaVenta.put(ap.getIdAlmacenProducto(), cantidad);
            } else {
                this.cantidadesSeleccionadasParaVenta.remove(ap.getIdAlmacenProducto());
            }

            // Actualización o inserción en el carrito de venta
            if (esCantidadMayorACero) {
                boolean enOferta = Boolean.TRUE.equals(pp.getEnOferta());
                double costoCalculado = enOferta ? pp.getPrecioOferta() : pp.getPrecioRegular();

                if (existingVentaProducto != null) {
                    // Actualizar item existente
                    existingVentaProducto.setCantidad(cantidad);
                    existingVentaProducto.setCostoProducto(costoCalculado);
                    existingVentaProducto.setOferta(enOferta);
                } else {
                    // Agregar nuevo item
                    VentaProducto nuevoVentaProducto = new VentaProducto();
                    nuevoVentaProducto.setBaja(false);
                    nuevoVentaProducto.setCantidad(cantidad);
                    nuevoVentaProducto.setIdAlmacenProducto(ap);
                    nuevoVentaProducto.setCostoProducto(costoCalculado);
                    nuevoVentaProducto.setCostoOriginal(pp.getPrecioRegular());
                    nuevoVentaProducto.setIdEmpleadoTienda(this.empleadoTienda);
                    nuevoVentaProducto.setIdProductoColorTipoMaterial(ap.getIdProductoColorTipoMaterial());
                    nuevoVentaProducto.setIdTalla(ap.getIdTalla());
                    nuevoVentaProducto.setIdVenta(this.venta);
                    nuevoVentaProducto.setOferta(enOferta);

                    this.itemsVentaMap.put(almacenProductId, nuevoVentaProducto);
                }
            } else {
                // Remueve el producto si la cantidad es 0 o menor
                this.itemsVentaMap.remove(almacenProductId);
            }

            PrimeFaces.current().ajax().update("dtVentaProducto");

        } catch (ClassCastException cce) {
            LOG.log(Level.SEVERE, "Error de formato en la cantidad ingresada", cce);
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error de formato", "Por favor, ingrese un número válido."));
            PrimeFaces.current().ajax().update("growl_ventas");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al agregar/actualizar producto para venta: " + ee.getMessage(), ee);
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar el producto en el carrito."));
            PrimeFaces.current().ajax().update("growl_ventas");
        }
    }

    public void guardar_seleccionados() {
        try {
            if (this.itemsVentaMap != null && !this.itemsVentaMap.isEmpty()) {

                if (this.venta != null && this.venta.getIdVenta() == null) {
                    guardar_venta();
                }

                uTx.begin();

                for (VentaProducto vp : this.itemsVentaMap.values()) {
                    if (vp != null && vp.getCantidad() != null && vp.getCantidad().compareTo(BigDecimal.ZERO) > 0) {

                        if (this.lstVentaProducto == null) {
                            this.lstVentaProducto = new ArrayList<>();
                        }

                        // Búsqueda de producto existente en el listado local con validaciones anti-NPE
                        Optional<VentaProducto> existente = this.lstVentaProducto.stream()
                                .filter(v -> v != null
                                && v.getIdAlmacenProducto() != null
                                && v.getIdAlmacenProducto().equals(vp.getIdAlmacenProducto())
                                && v.getIdTalla() != null
                                && v.getIdTalla().equals(vp.getIdTalla()))
                                .findFirst();

                        if (existente.isPresent()) {
                            VentaProducto vp2 = existente.get();
                            BigDecimal cantidadActual = vp2.getCantidad() != null ? vp2.getCantidad() : BigDecimal.ZERO;

                            // Suma de BigDecimal con BigDecimal
                            vp2.setCantidad(cantidadActual.add(vp.getCantidad()));
                            this.em.merge(vp2);
                        } else {
                            // Asignar relación con la venta guardada antes de persistir
                            vp.setIdVenta(this.venta);
                            this.lstVentaProducto.add(vp);
                            this.em.persist(vp);
                        }

                        // Cálculos de subtotal y total en double
                        double subtotalActual = (this.venta.getSubTotal() != null) ? this.venta.getSubTotal() : 0.0;
                        double costoProd = (vp.getCostoProducto() != null) ? vp.getCostoProducto() : 0.0;
                        double importeProducto = vp.getCantidad().doubleValue() * costoProd;

                        subtotalActual += importeProducto;

                        this.venta.setSubTotal(subtotalActual);
                        this.venta.setTotal(subtotalActual);
                    }
                }

                this.em.flush();
                uTx.commit();

                this.lstVentaProducto = cargar_productos(this.venta);

                // Recalcular y actualizar estado de la venta
                calcularTotal();
                guardar_venta();
            }

            PrimeFaces.current().executeScript("PF('popproducto').hide();");

        } catch (Exception ee) {
            try {
                if (uTx != null && uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (Exception rollEx) {
                LOG.log(Level.SEVERE, "Error al realizar rollback en guardar_seleccionados", rollEx);
            }

            LOG.log(Level.SEVERE, "Error al guardar productos seleccionados: " + ee.getMessage(), ee);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudieron guardar los productos seleccionados."));
            PrimeFaces.current().ajax().update("growl_ventas");
        }
    }

    public void generar_devolucion() {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis((MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime())).getTime());
            this.devolucion = new Devolucion();
            this.devolucion.setIdEmpresa(this.empresa);
            this.devolucion.setIdTienda(this.tienda);
            this.devolucion.setIdVenta(this.venta);
            this.devolucion.setAnio(cal.get(Calendar.YEAR));
            this.devolucion.setAplicado(false);
            this.devolucion.setFechaDevolucion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.devolucion.setMontoTotal(0d);
            this.lstSeleccionDevolucion = new ArrayList<>();
            this.lstNota = new ArrayList<>();
            this.devueltoPrevio = new HashMap<>();
            this.codeBarBusqueda = "";
            this.codigoBarrasDevolucion = "";
            this.folio = 0;
            this.anio = cal.get(Calendar.YEAR);
            cargar_catalogo_devolucion();
            PrimeFaces.current().executeScript("PF('popdevolucion').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private static final Object LOCK_DEVOLUCION = new Object();
    private Map<Integer, Long> devueltoPrevio = new HashMap<>();

    /** Siguiente folio de devolución del año. Llamar dentro de la transacción y bajo LOCK_DEVOLUCION. */
    private int siguienteConsecutivoDevolucion(int year) {
        Object max = this.em.createQuery("SELECT MAX(d.consecutivo) FROM Devolucion d WHERE d.anio = :anio")
                .setParameter("anio", year).getSingleResult();
        return max == null ? 1 : ((Number) max).intValue() + 1;
    }

    /** Piezas ya devueltas (cupones generados) por renglón de la venta. */
    private void cargarDevueltoPrevio(Venta v) {
        this.devueltoPrevio = new HashMap<>();
        try {
            List<Object[]> rows = this.em.createQuery("SELECT d.idVentaProducto.idVentaProducto, SUM(d.cantidad) "
                    + "FROM DevolucionDetalle d WHERE d.baja = false AND d.idDevolucion.idVenta = :venta "
                    + "AND d.idDevolucion.fechaLimiteCobro IS NOT NULL "
                    + "GROUP BY d.idVentaProducto.idVentaProducto", Object[].class)
                    .setParameter("venta", v).getResultList();
            for (Object[] r : rows) {
                this.devueltoPrevio.put(((Number) r[0]).intValue(), ((Number) r[1]).longValue());
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al consultar devoluciones previas: " + ee.getMessage(), ee);
        }
    }

    /** Piezas que todavía se pueden devolver de un renglón de la venta (vendidas - ya devueltas). */
    public int disponibleDevolucion(VentaProducto vp) {
        if (vp == null || vp.getCantidad() == null || vp.getIdVentaProducto() == null) {
            return 0;
        }
        long devuelto = this.devueltoPrevio.getOrDefault(vp.getIdVentaProducto(), 0L);
        return (int) Math.max(0L, vp.getCantidad().longValue() - devuelto);
    }

    /** Precio neto (ya con descuento de la nota) tal como se mostró en la tabla de la nota. */
    private double costoNetoDevolucion(VentaProducto vp) {
        if (this.lstNota != null) {
            for (VentaProducto n : this.lstNota) {
                if (n != null && n.getIdVentaProducto() != null && n.getIdVentaProducto().equals(vp.getIdVentaProducto())) {
                    return n.getCostoProducto() != null ? n.getCostoProducto() : 0.0;
                }
            }
        }
        return vp.getCostoProducto() != null ? vp.getCostoProducto() : 0.0;
    }

    private void recalcularTotalDevolucion() {
        double total = 0.0;
        if (this.lstSeleccionDevolucion != null) {
            for (DevolucionDetalle d : this.lstSeleccionDevolucion) {
                if (d != null && d.getCantidad() != null) {
                    total += d.getCantidad() * (d.getCostoProducto() != null ? d.getCostoProducto() : 0.0);
                }
            }
        }
        if (this.devolucion != null) {
            this.devolucion.setMontoTotal(Math.round(total * 100.0) / 100.0);
        }
    }

    /** Persiste/actualiza los renglones en la transacción activa y da de baja los que ya no están. */
    private List<DevolucionDetalle> sincronizarDetalles(Devolucion dev) {
        List<DevolucionDetalle> guardados = new ArrayList<>();
        for (DevolucionDetalle d : this.lstSeleccionDevolucion) {
            d.setIdDevolucion(dev);
            if (d.getIdDevolucionDetalle() == null) {
                this.em.persist(d);
                guardados.add(d);
            } else {
                guardados.add(this.em.merge(d));
            }
        }
        this.em.flush();
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (DevolucionDetalle d : guardados) {
            ids.add(d.getIdDevolucionDetalle());
        }
        List<DevolucionDetalle> enBd = this.em.createQuery("SELECT d FROM DevolucionDetalle d "
                + "WHERE d.idDevolucion = :dev AND d.baja = false", DevolucionDetalle.class)
                .setParameter("dev", dev).getResultList();
        for (DevolucionDetalle d : enBd) {
            if (!ids.contains(d.getIdDevolucionDetalle())) {
                d.setBaja(true);
            }
        }
        return guardados;
    }


    public void buscar_ticket() {
        try {
            if (this.codeBarBusqueda != null && !this.codeBarBusqueda.equals("")) {
                int idVenta = Integer.parseInt(this.codeBarBusqueda);
                this.query = this.em.createQuery("SELECT v FROM VentaProducto v WHERE v.idVenta.idVenta = :idVenta "
                        + "AND v.idVenta.compraFinalizada = true", VentaProducto.class)
                        .setParameter("idVenta", idVenta);
                carga_venta_nota();

            } else if (this.folio > 0 && this.anio > 0) {
                this.query = this.em.createQuery("SELECT v FROM VentaProducto v WHERE v.idVenta.consecutivo = :consecutivo AND v.idVenta.anio = :anio "
                        + "AND v.baja = false AND v.idVenta.compraFinalizada = true", VentaProducto.class);
                this.query.setParameter("consecutivo", folio);
                this.query.setParameter("anio", this.anio);
                carga_venta_nota();
            } else {
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("error_param_busqueda"));
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void carga_venta_nota() {
        try {
            List<VentaProducto> lstTmp = this.query.getResultList();

            if (lstTmp != null && !lstTmp.isEmpty()) {
                this.lstNota = new ArrayList<>();
                Venta vVenta = lstTmp.get(0).getIdVenta();
                this.devolucion.setIdVenta(vVenta);
                cargarDevueltoPrevio(vVenta);

                if (Boolean.TRUE.equals(vVenta.getAplicaDescuento())) {

                    // Consulta para sumar las cantidades de los productos
                    String sql = Boolean.TRUE.equals(vVenta.getPermitirDescuentoOfertas())
                            ? "SELECT SUM(vp.cantidad) FROM VentaProducto vp WHERE vp.baja = false AND vp.idVenta = :venta"
                            : "SELECT SUM(vp.cantidad) FROM VentaProducto vp WHERE vp.oferta = false AND vp.baja = false AND vp.idVenta = :venta";

                    Query q = this.em.createQuery(sql);
                    q.setParameter("venta", vVenta);

                    Object resSum = q.getSingleResult();

                    // Conversión segura de la suma de BigDecimal/Number a double
                    double totalCantProductos = 0.0;
                    if (resSum instanceof Number) {
                        totalCantProductos = ((Number) resSum).doubleValue();
                    }

                    if (totalCantProductos > 0.0) {
                        this.tot_prod = (long) totalCantProductos; // Mantenemos la variable global si se usa en la vista

                        boolean esPorcentaje = vVenta.getIdTipoDescuento() != null
                                && "%".equals(vVenta.getIdTipoDescuento().getSimbolo());

                        if (esPorcentaje) {
                            double montoOferta = 0.0;
                            double montoSinOferta = 0.0;

                            for (VentaProducto vp : lstTmp) {
                                if (vp != null && vp.getCantidad() != null) {
                                    double cant = vp.getCantidad().doubleValue();
                                    double costo = vp.getCostoProducto() != null ? vp.getCostoProducto() : 0.0;

                                    if (Boolean.TRUE.equals(vp.getOferta())) {
                                        montoOferta += (costo * cant);
                                    } else {
                                        montoSinOferta += (costo * cant);
                                    }
                                }
                            }

                            double baseParaDescuento = Boolean.TRUE.equals(vVenta.getPermitirDescuentoOfertas())
                                    ? (montoOferta + montoSinOferta)
                                    : montoSinOferta;

                            double porcentajeAplicar = vVenta.getMontoDescuento() != null ? vVenta.getMontoDescuento() : 0.0;

                            for (VentaProducto vp : lstTmp) {
                                if (vp != null) {
                                    boolean aplicaAEsteProducto = Boolean.TRUE.equals(vVenta.getPermitirDescuentoOfertas())
                                            || !Boolean.TRUE.equals(vp.getOferta());

                                    if (aplicaAEsteProducto) {
                                        double costoOrig = vp.getCostoProducto() != null ? vp.getCostoProducto() : 0.0;
                                        double descuentoUnitario = costoOrig * (porcentajeAplicar / 100.0);
                                        vp.setCostoProducto(Math.max(0.0, costoOrig - descuentoUnitario));
                                    }
                                    this.lstNota.add(vp);
                                }
                            }

                        } else {
                            // Descuento en monto fijo ($) prorrateado por la cantidad total de productos válidos
                            double montoDescTotal = vVenta.getMontoDescuento() != null ? vVenta.getMontoDescuento() : 0.0;
                            double descPorUnidad = montoDescTotal / totalCantProductos;

                            for (VentaProducto vp : lstTmp) {
                                if (vp != null) {
                                    boolean aplicaAEsteProducto = Boolean.TRUE.equals(vVenta.getPermitirDescuentoOfertas())
                                            || !Boolean.TRUE.equals(vp.getOferta());

                                    if (aplicaAEsteProducto) {
                                        double costoOrig = vp.getCostoProducto() != null ? vp.getCostoProducto() : 0.0;
                                        vp.setCostoProducto(Math.max(0.0, costoOrig - descPorUnidad));
                                        vp.getIdVenta().setMontoDescuento(descPorUnidad);
                                    }
                                    this.lstNota.add(vp);
                                }
                            }
                        }
                    } else {
                        FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("sin_productos_validos"));
                    }
                } else {
                    this.lstNota = lstTmp;
                }
            } else {
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("sin_registros"));
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar la venta para nota: " + ee.getMessage(), ee);
        }
    }

    public void limpiar_busqueda_ticket() {
        try {
            this.anio = 0;
            this.folio = 0;
            this.lstNota = new ArrayList<>();
            PrimeFaces.current().executeScript("PF('wvnota').clearFilters();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void buscar_producto_devolucion() {
        try {
            if (this.lstSeleccionDevolucion == null) {
                this.lstSeleccionDevolucion = new ArrayList<>();
            }
            String codigo = this.codigoBarrasDevolucion == null ? "" : this.codigoBarrasDevolucion.trim();
            if (codigo.isEmpty() || this.devolucion == null || this.devolucion.getIdVenta() == null) {
                return;
            }
            List<VentaProducto> candidatos = this.em.createQuery("SELECT v FROM VentaProducto v "
                    + "WHERE v.idAlmacenProducto.codigoBarras = :codigo AND v.idVenta = :venta AND v.baja = false",
                    VentaProducto.class)
                    .setParameter("codigo", codigo)
                    .setParameter("venta", this.devolucion.getIdVenta()).getResultList();
            if (candidatos.isEmpty()) {
                FacesUtil.addWarningMessage(null, this.bundleLabel.getString("devolucion"), this.bundleMessage.getString("sin_registros"));
                this.codigoBarrasDevolucion = "";
                return;
            }
            // Se toma el primer renglón de la nota (no oferta) al que aún le queden piezas por devolver.
            for (VentaProducto vp : candidatos) {
                if (Boolean.TRUE.equals(vp.getOferta())) {
                    continue;
                }
                DevolucionDetalle existente = null;
                for (DevolucionDetalle d : this.lstSeleccionDevolucion) {
                    if (d.getIdVentaProducto() != null && d.getIdVentaProducto().equals(vp)) {
                        existente = d;
                        break;
                    }
                }
                int enLista = existente == null || existente.getCantidad() == null ? 0 : existente.getCantidad();
                if (enLista + 1 > disponibleDevolucion(vp)) {
                    continue;
                }
                if (existente != null) {
                    existente.setCantidad(enLista + 1);
                } else {
                    DevolucionDetalle dd = new DevolucionDetalle();
                    dd.setBaja(false);
                    dd.setCantidad(1);
                    dd.setIdDevolucion(this.devolucion);
                    dd.setIdVentaProducto(vp);
                    dd.setCostoProducto(costoNetoDevolucion(vp));
                    dd.setDefecto(false);
                    dd.setObservaciones("");
                    this.lstSeleccionDevolucion.add(dd);
                }
                recalcularTotalDevolucion();
                PrimeFaces.current().executeScript("PrimeFaces.info('Se agreg\u00f3 el c\u00f3digo: " + codigo.replace("'", "") + "')");
                this.codigoBarrasDevolucion = "";
                return;
            }
            FacesUtil.addWarningMessage(null, this.bundleLabel.getString("devolucion"), this.bundleMessage.getString("devolucion_cantidad_excedida"));
            this.codigoBarrasDevolucion = "";
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al buscar producto para devoluci\u00f3n: " + ee.getMessage(), ee);
        }
    }


    public void agregar_a_devolucion(AjaxBehaviorEvent event) {
        try {
            if (event == null || event.getComponent() == null) {
                return;
            }
            if (this.lstSeleccionDevolucion == null) {
                this.lstSeleccionDevolucion = new ArrayList<>();
            }

            InputNumber in = (InputNumber) event.getComponent();
            VentaProducto vp = (VentaProducto) in.getAttributes().get("idVentaProducto");
            if (vp == null) {
                return;
            }

            Object value = in.getValue();
            int solicitada = 0;
            if (value instanceof Number) {
                solicitada = ((Number) value).intValue();
            } else if (value != null) {
                try {
                    solicitada = new BigDecimal(value.toString()).intValue();
                } catch (NumberFormatException e) {
                    solicitada = 0;
                }
            }

            // Tope: vendidas menos ya devueltas (la validación del navegador no basta).
            int disponible = disponibleDevolucion(vp);
            if (Boolean.TRUE.equals(vp.getOferta())) {
                disponible = 0;
            }
            if (solicitada > disponible) {
                solicitada = disponible;
                FacesUtil.addWarningMessage(null, this.bundleLabel.getString("devolucion"), this.bundleMessage.getString("devolucion_cantidad_excedida"));
            }

            DevolucionDetalle existente = null;
            for (DevolucionDetalle d : this.lstSeleccionDevolucion) {
                if (d != null && d.getIdVentaProducto() != null && d.getIdVentaProducto().equals(vp)) {
                    existente = d;
                    break;
                }
            }

            if (solicitada > 0) {
                double costo = costoNetoDevolucion(vp);   // ya incluye el descuento de la nota
                if (existente != null) {
                    existente.setCantidad(solicitada);
                    existente.setCostoProducto(costo);
                } else {
                    DevolucionDetalle dd = new DevolucionDetalle();
                    dd.setBaja(false);
                    dd.setCantidad(solicitada);
                    dd.setIdDevolucion(this.devolucion);
                    dd.setIdVentaProducto(vp);
                    dd.setCostoProducto(costo);
                    dd.setDefecto(false);
                    dd.setObservaciones("");
                    this.lstSeleccionDevolucion.add(dd);
                }
            } else if (existente != null) {
                this.lstSeleccionDevolucion.remove(existente);
            }
            recalcularTotalDevolucion();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al agregar producto a devoluci\u00f3n: " + ee.getMessage(), ee);
        }
    }


    public void guardar_devolucion_detalle() {
        PrimeFaces current = PrimeFaces.current();
        try {
            if (this.devolucion == null || this.lstSeleccionDevolucion == null || this.lstSeleccionDevolucion.isEmpty()) {
                FacesUtil.addWarningMessage(null, this.bundleLabel.getString("devolucion"), this.bundleMessage.getString("devolucion_sin_piezas"));
                return;
            }
            recalcularTotalDevolucion();
            synchronized (LOCK_DEVOLUCION) {
                uTx.begin();
                Devolucion dev;
                if (this.devolucion.getIdDevolucion() == null) {
                    // El folio se asigna aqu\u00ed, dentro del candado y de la transacci\u00f3n.
                    this.devolucion.setConsecutivo(siguienteConsecutivoDevolucion(this.devolucion.getAnio()));
                    this.em.persist(this.devolucion);
                    dev = this.devolucion;
                } else {
                    dev = this.em.merge(this.devolucion);
                }
                List<DevolucionDetalle> guardados = sincronizarDetalles(dev);
                uTx.commit();
                this.devolucion = dev;
                this.lstSeleccionDevolucion = guardados;
            }
            this.codeBarBusqueda = "";
            current.executeScript("PF('popdevolucion').hide();");
            current.executeScript("PF('popdevoluciondetalle').show();");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, "Error al guardar la devoluci\u00f3n: " + ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, this.bundleLabel.getString("devolucion"), this.bundleMessage.getString("devolucion_error_inventario"));
        }
    }


    public void onDetalleDevolucionCellEdit(CellEditEvent event) {
        Object oldValue = event.getOldValue();
        Object newValue = event.getNewValue();
        DevolucionDetalle select = this.lstSeleccionDevolucion.get(event.getRowIndex());
        if (newValue != null && !newValue.equals(oldValue)) {
            try {
                uTx.begin();
                this.em.merge(select);
                this.em.flush();
                uTx.commit();
                FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");
            } catch (Exception ex) {
                try {
                    uTx.rollback();
                    LOG.log(Level.SEVERE, null, ex);
                } catch (IllegalStateException ex1) {
                    Logger.getLogger(UsuarioBean.class.getName()).log(Level.SEVERE, null, ex1);
                } catch (SecurityException ex1) {
                    Logger.getLogger(UsuarioBean.class.getName()).log(Level.SEVERE, null, ex1);
                } catch (SystemException ex1) {
                    Logger.getLogger(UsuarioBean.class.getName()).log(Level.SEVERE, null, ex1);
                }
            }
        }
    }

    public void generar_cupon_devolucion() {
        try {
            if (!detalle_devolucion_completo()) {
                FacesUtil.addWarningMessage(null, bundleLabel.getString("devolucion"), bundleMessage.getString("sin_motivo"));
                return;
            }
            if (this.devolucion == null || this.devolucion.getIdDevolucion() == null
                    || this.lstSeleccionDevolucion == null || this.lstSeleccionDevolucion.isEmpty()) {
                FacesUtil.addWarningMessage(null, bundleLabel.getString("devolucion"), bundleMessage.getString("devolucion_sin_piezas"));
                return;
            }

            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DATE, this.configuracionBean.getConfiguracion().getMaxDiasCambios());
            boolean recienGenerado = false;
            try {
                uTx.begin();
                // Candado sobre la devoluci\u00f3n: evita que un doble clic regrese dos veces el stock.
                Devolucion dev = this.em.find(Devolucion.class, this.devolucion.getIdDevolucion(), LockModeType.PESSIMISTIC_WRITE);
                if (dev.getFechaLimiteCobro() == null) {
                    List<DevolucionDetalle> guardados = sincronizarDetalles(dev);
                    recalcularTotalDevolucion();
                    dev.setMontoTotal(this.devolucion.getMontoTotal());
                    dev.setFechaLimiteCobro(cal.getTime());
                    this.em.flush();
                    // Mismo commit: cup\u00f3n + entrada de inventario (lo marcado como defecto no regresa al stock).
                    this.inventarioService.ingresarPorDevolucion(dev, this.usuario);
                    recienGenerado = true;
                    uTx.commit();
                    this.lstSeleccionDevolucion = guardados;
                } else {
                    uTx.commit();   // ya generado antes: solo se reimprime
                }
                this.devolucion = dev;
            } catch (Exception ex) {
                TxUtil.rollback(uTx);
                LOG.log(Level.SEVERE, "No se pudo generar el cup\u00f3n/inventario de la devoluci\u00f3n: " + ex.getMessage(), ex);
                FacesUtil.addErrorMessage(null, bundleLabel.getString("devolucion"), bundleMessage.getString("devolucion_error_inventario"));
                return;
            }
            if (recienGenerado) {
                this.bitacoraService.registrarAlta("DEVOLUCION_CUPON", "Devolucion", this.devolucion.getIdDevolucion(), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.devolucion));
            }

            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/cupon_devolucion&ID_DEVOLUCION=" + this.devolucion.getIdDevolucion();

            String fileName = "cupon_devolucion_" + this.devolucion.getIdDevolucion() + ".pdf";
            String dir = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/") + "/tmp/";
            Files.createDirectories(Paths.get(dir));
            url = host + ":" + port + "/" + url + nombre_reporte;
            try (InputStream in = new URL(url).openStream()) {
                Files.copy(in, Paths.get(dir + fileName), StandardCopyOption.REPLACE_EXISTING);
            }
            this.tmpFile = "/tmp/" + fileName;
            this.tmpFileToPrint = url;
            LOG.log(Level.INFO, this.tmpFile);

            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popdevoluciondetalle').hide();");
            this.folio = 0;
            this.codigoBarras = "";
            this.codeBarBusqueda = "";
            this.anio = 0;

            if (configuracionBean.getConfiguracion().getMostrarPdfTicket()) {
                current.executeScript("PF('poppreview').show();");
            } else {
                AmxPrintConf impr = new AmxPrintConf();
                impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                impr.setFileToPrint(this.tmpFileToPrint);
                List<AmxPrintConf> lst = new ArrayList<>();
                lst.add(impr);
                this.impresionBean.setImpresion(lst);
                this.impresionBean.enviar_impresion();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }


    public void generar_cupon_devolucion_sin_detalle() {
        try {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DATE, this.configuracionBean.getConfiguracion().getMaxDiasCambios());
            this.devolucion.setFechaLimiteCobro(cal.getTime());
            synchronized (LOCK_DEVOLUCION) {
                uTx.begin();
                this.devolucion.setConsecutivo(siguienteConsecutivoDevolucion(this.devolucion.getAnio()));
                this.em.persist(this.devolucion);
                this.em.flush();
                uTx.commit();
            }
            this.bitacoraService.registrarAlta("DEVOLUCION_CUPON", "Devolucion", this.devolucion.getIdDevolucion(), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.devolucion));

            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/cupon_devolucion&ID_DEVOLUCION=" + this.devolucion.getIdDevolucion();
            url = host + ":" + port + "/" + url + nombre_reporte;
            this.tmpFile = url;

            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popdevoluciondetalle').hide();");
//                current.executeScript("PF('poppreview').show();");
            this.folio = 0;
            this.codigoBarras = "";
            this.codeBarBusqueda = "";
            this.anio = 0;

            if (this.configuracionBean.getConfiguracion().getMostrarPdfTicket()) {
                current.executeScript("PF('poppreview').show();");
            } else {
                AmxPrintConf impr = new AmxPrintConf();
                impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                impr.setFileToPrint(this.tmpFile);
                List<AmxPrintConf> lst = new ArrayList<>();
                lst.add(impr);
                this.impresionBean.setImpresion(lst);
                this.impresionBean.enviar_impresion();
            }
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    private boolean detalle_devolucion_completo() {
        boolean estaCompleto = false;
        try {
            int contador = 0;
            for (DevolucionDetalle dd : this.lstSeleccionDevolucion) {
                if (dd.getIdTipoDevolucion() == null) {
                    return false;
                }

                contador++;
            }
            if (this.lstSeleccionDevolucion.size() == contador) {
                return true;
            } else {
                return false;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return estaCompleto;
    }

    public void buscar_codigo_descuento() {
        String titulo = bundleLabel.getString("devolucion");
        String error = bundleMessage.getString("error_devolucion");
        try {
            Devolucion dev = null;
            try {
                int id = Integer.parseInt(this.codigoDevolucion == null ? "" : this.codigoDevolucion.trim());
                // BYPASS: el cupón pudo cobrarse desde otra sesión; no confiar en la caché
                List<Devolucion> lst = this.em.createNamedQuery("Devolucion.findByIdDevolucion", Devolucion.class)
                        .setParameter("idDevolucion", id)
                        .setHint("jakarta.persistence.cache.retrieveMode", "BYPASS")
                        .setMaxResults(1)
                        .getResultList();
                dev = lst.isEmpty() ? null : lst.get(0);
            } catch (NumberFormatException nfe) {
                dev = null;
            }
            boolean otraEmpresa = dev != null && dev.getIdEmpresa() != null && !dev.getIdEmpresa().equals(this.empresa);
            boolean vencido = dev != null && dev.getFechaLimiteCobro() != null
                    && dev.getFechaLimiteCobro().before(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            if (dev == null || otraEmpresa || Boolean.TRUE.equals(dev.getAplicado()) || vencido) {
                this.venta.setCuponDevolucion(false);
                this.venta.setMontoDevolucion(0d);
                this.codigoDevolucion = "";
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, titulo,
                        vencido ? "El cupón está vencido." : error));
                restar_montos();
                return;
            }
            this.venta.setIdDevolucion(dev);
            this.venta.setMontoDevolucion(dev.getMontoTotal());
            restar_montos();
        } catch (Exception ee) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, titulo, error));
            LOG.log(Level.SEVERE, "Error al buscar el cupón de devolución", ee);
        }
    }

    public void cambiar_responsable() {
        try {
            this.cajaCorteUsuario = new CajaCorteUsuario();
            this.cajaCorteUsuario.setIdUsuarioNuevo(this.usuario);
            this.cajaCorteUsuario.setFechaMovimiento(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.cajaCorteUsuario.setIdCajaCorte(this.cajaCorte);
            this.cajaCorteUsuario.setIdUsuarioAnterior(this.cajaCorte.getIdUsuarioInicia());
            this.mostrarUsuarioExistente = false;
            PrimeFaces.current().executeScript("PF('popcambiousuario').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_responsable() {
        try {
            if (this.cajaCorteUsuario.getIdUsuarioNuevo().equals(this.cajaCorte.getIdUsuarioInicia())) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("usuario_diferente"), "");
            } else {
                Usuario usrA = this.em.createQuery("SELECT u FROM Usuario u WHERE u.nombreUsuario = :login "
                        + "AND u.idEmpresa = :idEmpresa "
                        + "AND u.baja = false", Usuario.class)
                        .setParameter("login", this.usuarioAutorizas)
                        .setParameter("idEmpresa", this.empresa)
                        .getResultList().stream().findFirst().orElse(null);

                if (usrA != null && PasswordUtil.verificar(this.password, usrA.getPassword())) {
                    /**
                     * Se guarda el movimiento del corte en usuario *
                     */
                    uTx.begin();
                    this.cajaCorteUsuario.setIdUsuarioAutoriza(usrA);
                    this.em.persist(this.cajaCorteUsuario);

                    /**
                     * Se actualiza el usuario que inició el corte de caja *
                     */
                    this.cajaCorte.setIdUsuarioInicia(this.cajaCorteUsuario.getIdUsuarioNuevo());
                    this.em.merge(this.cajaCorte);

                    this.em.flush();
                    uTx.commit();

                    FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");

                    /**
                     * Se cambia la configuración con el nuevo usuario *
                     */
                    FacesContext context = FacesContext.getCurrentInstance();
                    ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
                    HttpSession session = (HttpSession) ec.getSession(false);
                    session.removeAttribute("amxUsr");
                    session.setAttribute("amxUsr", this.cajaCorteUsuario.getIdUsuarioNuevo());
                    String refreshpage = context.getViewRoot().getViewId();
                    ViewHandler handler = context.getApplication().getViewHandler();
                    UIViewRoot root = handler.createView(context, refreshpage);
                    root.setViewId(refreshpage);
                    context.setViewRoot(root);

                    PrimeFaces.current().executeScript("PF('popcambiousuario').hide();");
                } else {
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("usr_pass_err"), "");
                }
            }
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void verificar_correo_cliente() {
        try {
            if (this.enviarTicketPorCorreo) {
                if (!this.venta.getIdCliente().getIdPersona().getNombre().contains("PÚBLICO")) {
//                    nuevo_cliente();

                    Contacto contacto = new Contacto();
                    this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.idPersona = :idPersona", Contacto.class);
                    this.query.setParameter("idPersona", this.venta.getIdCliente().getIdPersona());
                    if (!this.query.getResultList().isEmpty()) {
                        contacto = (Contacto) this.query.setMaxResults(1).getSingleResult();
                        if (contacto.getCorreoElectronico() == null || contacto.getCorreoElectronico().equals("")) {
                            this.clienteBean.editar_cliente_venta(this.venta.getIdCliente());
                        }
                    } else {
                        this.clienteBean.editar_cliente_venta(this.venta.getIdCliente());
                    }
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cancelar_venta() {
        try {
            this.ventaCancelada = new VentaCancelada();
            this.ventaCancelada.setIdUsuario(this.usuario);
            this.ventaCancelada.setFechaCancelacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            asignar_anio_actual();
            PrimeFaces.current().executeScript("PF('popcancelarventa').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void asignar_anio_actual() {
        try {
            Calendar calendar = Calendar.getInstance();
            Date myfecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            calendar.setTimeInMillis(myfecha.getTime());
            this.anio = calendar.get(Calendar.YEAR);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void buscar_venta_para_cancelar() {
        try {
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("23:59"));

            this.query = this.em.createQuery("SELECT v FROM Venta v WHERE v.anio = :year "
                    + "AND v.consecutivo = :folio "
                    + "AND v.idTienda = :idTienda "
                    //+ "AND v.fechaVenta > :fechade AND v.fechaVenta < :fechahasta "
                    + "AND v.baja = false", Venta.class);
            this.query.setParameter("year", this.anio);
            this.query.setParameter("folio", this.folio);
//            this.query.setParameter("fechade", fecha1);
//            this.query.setParameter("fechahasta", fecha2);
            this.query.setParameter("idTienda", this.tienda);

            Venta v = new Venta();
            if (!this.query.getResultList().isEmpty()) {
                v = (Venta) this.query.setMaxResults(1).getSingleResult();
                this.ventaCancelada.setIdVenta(v);
            } else {
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("numero_nota"), this.bundleMessage.getString("sin_registros"));
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_cancelacion() {
        try {
            if (this.ventaCancelada.getIdVenta() != null) {
                Usuario usrA = this.em.createQuery("SELECT u FROM Usuario u WHERE u.nombreUsuario = :login "
                        + "AND u.idEmpresa = :idEmpresa "
                        + "AND u.baja = false", Usuario.class)
                        .setParameter("login", this.usuarioAutorizas)
                        .setParameter("idEmpresa", this.empresa)
                        .getResultList().stream().findFirst().orElse(null);

                if (usrA != null && PasswordUtil.verificar(this.password, usrA.getPassword())) {
                    uTx.begin();
                    this.em.persist(this.ventaCancelada);
                    this.cancelacionVentaService.cancelar(this.ventaCancelada, this.usuario);
                    this.em.flush();
                    uTx.commit();

                    this.bitacoraService.registrar("VENTA_CANCELADA", "Venta", this.ventaCancelada.getIdVenta().getIdVenta(),
                            "total=" + this.ventaCancelada.getIdVenta().getTotal(), "baja=true");
                    this.ventaCancelada = null;

                    FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
                    PrimeFaces.current().executeScript("PF('popcancelarventa').hide();");
                } else {
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("usr_pass_err"), "");
                }
            } else {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("venta_valida"), "");
            }
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void reImprimeTicket() {
        AmxPrintConf impr = new AmxPrintConf();
        impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
        impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
        impr.setFileToPrint(this.tmpFileToPrint);
        List<AmxPrintConf> lst = new ArrayList<>();
        lst.add(impr);
        this.impresionBean.setImpresion(lst);
        this.impresionBean.enviar_impresion();
    }

    public void contarCarritoTemporal() {
        if (this.lstVentaProductoTemp != null) {
            this.totalSeleccionadosTmp = (int) this.lstVentaProductoTemp.stream()
                    .filter(vp -> vp != null && vp.getCantidad() != null)
                    .mapToDouble(vp -> vp.getCantidad().doubleValue())
                    .sum();
        } else {
            this.totalSeleccionadosTmp = 0;
        }
    }

    public void limpiarTablaProductos() {
        this.lstAlmacenProducto = null;
        this.lstVentaProductoTemp = null;
        this.totalSeleccionadosTmp = 0;
        PrimeFaces.current().executeScript("PF('wvprod').clearFilters();");
    }

    public void limpiar_sumas() {
        valor1000p = 0;
        valor500p = 0;
        valor200p = 0;
        valor100p = 0;
        valor50p = 0;
        valor20p = 0;
        valor10p = 0;
        valor5p = 0;
        valor2p = 0;
        valor1p = 0;
        valor50c = 0;
        valor20c = 0;
        valor10c = 0;
        valor5c = 0;
        totalCorte = 0;
    }

    public void cliente_sin_nota() {
        this.marca = null;
        this.linea = null;
        this.modelo = "";
        PrimeFaces current = PrimeFaces.current();
        cargar_catalogos_busqueda();
        this.lstVentas = new ArrayList<>();
        current.executeScript("PF('popventaproducto').show();");
    }

    public void buscar_producto_venta() {
        try {
            if (this.color == null && this.marca == null && this.linea == null && (this.modelo == null || this.modelo.equals("")) && (this.talla == null || this.talla.equals(""))) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_parametro"), "");
            } else {
                String strQuery = "SELECT p FROM VentaProducto p WHERE p.baja = false AND p.idVenta.idTienda = :idTienda "
                        + "AND (:idMarca IS NULL OR p.idProductoColorTipoMaterial.idProducto.idMarca = :idMarca) "
                        + "AND (:idColor IS NULL OR p.idProductoColorTipoMaterial.idColor = :idColor) "
                        + "AND p.idProductoColorTipoMaterial.idProducto.clave LIKE CONCAT('%',:modelo,'%') "
                        + "AND p.idTalla.mex LIKE CONCAT('%',:talla,'%') AND p.idVenta.compraFinalizada = true "
                        + "ORDER BY p.idVenta.fechaVenta DESC, p.idVenta.consecutivo DESC";

                this.query = this.em.createQuery(strQuery, VentaProducto.class);
                this.query.setParameter("idTienda", this.tienda);
                this.query.setParameter("idMarca", this.marca);
                this.query.setParameter("idColor", this.color);
                this.query.setParameter("modelo", this.modelo == null ? "" : this.modelo);
                this.query.setParameter("talla", this.talla == null ? "" : this.talla);
                this.lstVentas = this.query.setMaxResults(60).getResultList();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void selecionar_venta(Venta venta) {
        this.query = this.em.createQuery("SELECT v FROM VentaProducto v WHERE v.idVenta = :idVenta "
                + "AND v.baja = false AND v.idVenta.compraFinalizada = true", VentaProducto.class);
        this.query.setParameter("idVenta", venta);
        if (!this.query.getResultList().isEmpty()) {
            this.lstNota = this.query.getResultList();
            this.devolucion.setIdVenta(venta);
        }

        this.marca = null;
        this.linea = null;
        this.color = null;
        this.modelo = "";
        this.talla = "";

        PrimeFaces.current().executeScript("PF('popventaproducto').hide();");
        PrimeFaces.current().executeScript("PF('popdevolucion').show();");
    }

    public void ver_compras_cliente() {
        try {
            this.lstUltimasCompras = new ArrayList<>();
            this.query = this.em.createQuery("SELECT v FROM Venta v WHERE v.baja = false "
                    + "AND v.idCliente = :cliente ORDER BY v.fechaVenta DESC", Venta.class);
            this.query.setParameter("cliente", this.venta.getIdCliente());
            this.lstUltimasCompras = this.query.setMaxResults(10).getResultList();
            PrimeFaces.current().executeScript("PF('popproductocliente').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void ver_productos_compra(Venta venta) {
        try {
            this.lstUltimasComprasProducto = new ArrayList<>();
            this.query = this.em.createQuery("SELECT v FROM VentaProducto v "
                    + "WHERE v.baja = false AND v.idVenta = :venta", VentaProducto.class);
            this.query.setParameter("venta", venta);
            this.lstUltimasComprasProducto = this.query.getResultList();
            PrimeFaces.current().executeScript("PF('popproductoclientecons').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void reimprime_ticket() {
        try {
            Calendar cal = Calendar.getInstance();
            Date mifecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            cal.setTimeInMillis(mifecha.getTime());
            this.anio = cal.get(Calendar.YEAR);

            /**
             * Se busca el último folio de venta *
             */
            this.query = this.em.createQuery("SELECT v.consecutivo FROM Venta v WHERE v.anio = :anio AND v.idTienda = :idTienda "
                    + "AND v.baja = false AND v.compraFinalizada = true "
                    + "ORDER BY v.consecutivo DESC", Integer.class)
                    .setMaxResults(1)
                    .setParameter("anio", this.anio)
                    .setParameter("idTienda", this.tienda);
            //this.folio = (this.venta.getConsecutivo() - 1);
            this.folio = this.query.getResultList().size() == 0 ? 0 : (int) this.query.getSingleResult();
            if (this.folio <= 0) {
                this.folio = 0;
            }
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popreprint').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void reimprime_ultimo_corte() {
        try {
            cargar_cajas();
            PrimeFaces.current().executeScript("PF('popreprintcorte').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    /**
     * Proceso para generar el apartado del producto *
     */
    public void marcar_apartado() {
        try {
            if (this.venta.getIdCliente().getIdCliente().equals(1)) {
                //diferente_cliente
                FacesUtil.addErrorMessage(null, this.bundleLabel.getString("cliente"),
                        this.bundleMessage.getString("diferente_cliente"));
            } else {
                this.apartado = new Apartado();
                this.apartado.setIdVenta(this.venta);
                this.apartado.setCancelado(Boolean.FALSE);
                this.apartado.setDepachado(Boolean.FALSE);
                this.apartado.setFechaApartado(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                PrimeFaces.current().executeScript("PF('popapartado').show();");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void calcular_dias() {
        try {
            if (this.apartado != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(this.apartado.getFechaApartado().getTime());
                cal.add(Calendar.DATE, this.dias_apartado);
                this.apartado.setFechaLimiteApartado(cal.getTime());
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void guardar_apartado() {
        try {
            /**
             * Se guarda el apartado *
             */
            uTx.begin();
            this.em.persist(this.apartado);
            this.venta.setMarcarComoApartado(true);
            this.em.merge(this.venta);
            this.inventarioService.descontarPorVenta(this.venta, this.usuario);

            this.em.flush();
            uTx.commit();

            this.bitacoraService.registrar("APARTADO_CREADO", "Apartado", this.apartado.getIdApartado(), null,
                    "venta=" + this.venta.getIdVenta() + "; total=" + this.venta.getTotal());
            nueva_venta();
            FacesUtil.addSuccessMessage(null, this.bundleLabel.getString("venta"),
                    this.bundleMessage.getString("venta_apartada"));
            PrimeFaces.current().executeScript("PF('popapartado').hide();");
            abonar_apartado(this.apartado);
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void abonar_apartado(Apartado apartado) {
        try {
            this.apartadoAbono = new ApartadoAbono();
            this.apartadoAbono.setIdApartado(apartado);
            this.apartadoAbono.setFechaAbono(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));

            this.query = this.em.createQuery("SELECT a FROM ApartadoAbono a WHERE a.idApartado = :apartado", ApartadoAbono.class);
            this.query.setParameter("apartado", apartado);
            this.lstApartadoAbono = new ArrayList<>();
            this.lstApartadoAbono = this.query.getResultList();
            PrimeFaces.current().executeScript("PF('popabono').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void guardar_abono() {
        try {
            uTx.begin();
            if (this.apartadoAbono.getIdApartadoAbono() == null) {
                this.em.persist(this.apartadoAbono);
            } else {
                this.em.merge(this.apartadoAbono);
            }
            this.em.flush();

            uTx.commit();

            Venta v = new Venta();
            v = this.apartadoAbono.getIdApartado().getIdVenta();
            double monto = (v.getMontoAbonado() == null ? 0d : v.getMontoAbonado());
            monto = (monto + this.apartadoAbono.getAbono());
            v.setMontoAbonado(monto);
            uTx.begin();
            this.em.merge(v);
            this.em.flush();

            uTx.commit();

            PrimeFaces.current().executeScript("PF('popabono').hide();");
            FacesUtil.addSuccessMessage(null, this.bundleLabel.getString("abonar"),
                    this.bundleMessage.getString("registro_satisfactorio"));
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public String mostrarImagen() {
        String strLogo = "";
        try {
            String path_file = ""; //MyUtil.getVariableAmbiente("path_file");
            Path path = Path.of(path_file, String.valueOf(this.empresa.getIdEmpresa()), this.empresa.getLogoArchivo() == null ? "" : this.empresa.getLogoArchivo());
            String img = EncryptDecryptUtil.encriptar(path.toString());
            strLogo = "/foto?imagepath=" + img;
        } catch (Exception ee) {
        }
        return strLogo;
    }

    public void add_monto_restante() {
        this.venta.setOtroMonto(this.montoRestante);
        restar_montos();
    }

    public void onCodeScanned(final SelectEvent<Code> event) {
        final Code code = event.getObject();
        this.codigoBarras = code.getValue();
        PrimeFaces.current().executeScript("findProducto();");
    }

    public void cargarResumenDia() {
        try {
            if (this.cajaCorte == null || this.cajaCorte.getIdCajaCorte() == null) {
                this.lstResumenProductos = new ArrayList<>();
                this.resumenTotalPiezas = 0;
                this.resumenTotalVendido = BigDecimal.ZERO;
                this.resumenEfectivo = BigDecimal.ZERO;
                return;
            }

            String jpql = "SELECT "
                    + "  prod.clave, "
                    + "  marca.nombre, "
                    + "  color.nombre, "
                    + "  talla.mex, "
                    + "  SUM(vp.cantidad), "
                    + "  SUM(vp.costoProducto * vp.cantidad - COALESCE(vp.descuentoPromocion, 0)), "
                    + "  v.consecutivo, "
                    + "  fp.descripcion "
                    + "FROM VentaProducto vp "
                    + "JOIN vp.idVenta v "
                    + "LEFT JOIN v.idFormaPago fp "
                    + "LEFT JOIN vp.idAlmacenProducto ap "
                    + "LEFT JOIN ap.idProductoColorTipoMaterial pctm "
                    + "LEFT JOIN pctm.idProducto prod "
                    + "LEFT JOIN prod.idMarca marca "
                    + "LEFT JOIN pctm.idColor color "
                    + "LEFT JOIN ap.idTalla talla "
                    + "WHERE v.idCajaCorte.idCajaCorte = :idCajaCorte "
                    + "  AND v.baja = false "
                    + "  AND v.compraFinalizada = true "
                    + "  AND vp.baja = false "
                    + "GROUP BY v.consecutivo, "
                    + "         prod.clave, "
                    + "         marca.nombre, "
                    + "         color.nombre, "
                    + "         talla.mex, "
                    + "         fp.descripcion "
                    + "ORDER BY v.consecutivo ASC";

            Query q = this.em.createQuery(jpql);
            q.setParameter("idCajaCorte", this.cajaCorte.getIdCajaCorte());
            List<Object[]> resultados = q.getResultList();

            this.lstResumenProductos = new ArrayList<>();
            this.resumenTotalPiezas = 0;
            BigDecimal totalVendidoAcc = BigDecimal.ZERO;

            for (Object[] row : resultados) {
                String clave = (row[0] != null) ? row[0].toString() : "";
                String marc = (row[1] != null) ? row[1].toString() : "";
                String colo = (row[2] != null) ? row[2].toString() : "";
                String tall = (row[3] != null) ? row[3].toString() : "";
                Number cantNum = (Number) row[4];
                Number consecutivo = (Number) row[6];
                String formaPago = (row[7] != null) ? row[7].toString() : "Efectivo";

                Integer cantidad = (cantNum != null) ? cantNum.intValue() : 0;
                Integer consecutivoInt = (consecutivo != null) ? consecutivo.intValue() : 0;

                BigDecimal monto = BigDecimal.ZERO;
                if (row[5] instanceof BigDecimal) {
                    monto = (BigDecimal) row[5];
                } else if (row[5] instanceof Number) {
                    monto = BigDecimal.valueOf(((Number) row[5]).doubleValue());
                }

                ResumenProductoDTO dto = new ResumenProductoDTO(
                        clave, marc, colo, tall, cantidad, monto, consecutivoInt, formaPago
                );
                this.lstResumenProductos.add(dto);

                this.resumenTotalPiezas += cantidad;
                totalVendidoAcc = totalVendidoAcc.add(monto);
            }

            this.resumenTotalVendido = totalVendidoAcc;

            calcular_venta(this.cajaCorte);
            this.resumenEfectivo = BigDecimal.valueOf(this.totalVentaEfectivo);

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar resumen del día", ee);
            this.lstResumenProductos = new ArrayList<>();
            this.resumenTotalPiezas = 0;
            this.resumenTotalVendido = BigDecimal.ZERO;
            this.resumenEfectivo = BigDecimal.ZERO;
        }
    }

    public void registrarTipoDispositivo(boolean movil) {
        this.esDispositivoMovil = movil;
        // Si es móvil, puedes activar opcionalmente el lector por defecto si lo deseas:
        // if(movil) { this.barcodeReader = true; }
    }

    public boolean validarHorarioOperacion() {
        try {
            if (configuracionBean != null && configuracionBean.getConfiguracion() != null) {
                Configuracion config = configuracionBean.getConfiguracion();

                // RECOMENDACIÓN: Si horaApertura o horaCierre son nulos, 
                // asumimos que la tienda no tiene restricciones horarias configuradas.
                if (config.getHoraApertura() == null || config.getHoraCierre() == null) {
                    return true;
                }

                LocalDateTime ahoraLDT = configuracionBean.getConfigurationDateTime();
                java.time.LocalTime horaActual = ahoraLDT.toLocalTime();

                java.time.LocalTime horaApertura = config.getHoraApertura()
                        .toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalTime();
                java.time.LocalTime horaCierre = config.getHoraCierre()
                        .toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalTime();

                boolean esAdmin = this.usuario != null && Boolean.TRUE.equals(this.usuario.getAdmin());

                if (!esAdmin && (horaActual.isBefore(horaApertura) || horaActual.isAfter(horaCierre))) {
                    String titulo = "Fuera de Horario de Operación";

                    String formatoApertura = horaApertura.toString().substring(0, 5);
                    String formatoCierre = horaCierre.toString().substring(0, 5);
                    String formatoActual = horaActual.toString().substring(0, 5);

                    StringBuilder contenidoHtml = new StringBuilder();
                    contenidoHtml.append("<p style=\"font-size: 16px !important; color: #333 !important;\">")
                            .append("No es posible iniciar el corte de caja en este momento.</p>")
                            .append("<p style=\"font-size: 14px !important; color: #666 !important;\">")
                            .append("<b>Hora actual:</b> ").append(formatoActual).append("<br/>")
                            .append("<b>Horario permitido:</b> ").append(formatoApertura).append(" hrs - ").append(formatoCierre).append(" hrs")
                            .append("</p>");

                    String escapedTitle = EscapeUtils.forJavaScript(titulo);
                    String escapedHtml = EscapeUtils.forJavaScript(contenidoHtml.toString());
                    String escapedPlainMessage = EscapeUtils.forJavaScript("Fuera del horario permitido (" + formatoApertura + " - " + formatoCierre + ")");

                    String script = String.format(
                            "setTimeout(function() { "
                            + "  if (typeof Swal !== 'undefined') { "
                            + "    Swal.fire({ "
                            + "      icon: 'warning', "
                            + "      title: '<span style=\"font-size: 24px !important;\">%s</span>', "
                            + "      html: '%s', "
                            + "      confirmButtonText: 'Aceptar', "
                            + "      confirmButtonColor: '#3085d6' "
                            + "    }); "
                            + "  } else { "
                            + "    alert('%s'); "
                            + "  } "
                            + "}, 30);",
                            escapedTitle, escapedHtml, escapedPlainMessage
                    );

                    PrimeFaces.current().executeScript(script);
                    return false;
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al validar el horario de operación", e);
        }
        return true;
    }
    
    // <editor-fold defaultstate="collapsed" desc="Actualizar caja">
    public void actualizar_saldo_caja() {
        try {
            Query q = em.createQuery("SELECT c FROM Caja c WHERE c.idCaja = :idCaja", Caja.class)
                    .setParameter("idCaja", this.cajaCorte.getIdCaja().getIdCaja());
            this.cajaCorte.setIdCaja((Caja) q.getSingleResult());
            this.caja = (Caja) q.getSingleResult();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al asignar la caja", e);
        }
    }
    // </editor-fold>

    // <editor-fold defaultstate="collapsed" desc="Cobro punto de venta">
    /**
     * MERCADO PAGO *
     */
    /**
     * Envía la solicitud de cobro por tarjeta a la terminal configurada
     * (Mercado Pago Point Smart).
     */
    public void enviarCobroTerminal() {
        try {
            // 1. Validaciones previas de la configuración de terminal
            if (this.ctp == null || !Boolean.TRUE.equals(this.ctp.getActivo())) {
                FacesUtil.addErrorMessage(null,
                        this.bundleLabel.getString("cobro_terminal"),
                        "No hay una terminal de pago configurada o activa para esta caja.");
                return;
            }

            if (this.ctp.getDeviceId() == null || this.ctp.getDeviceId().trim().isEmpty()) {
                FacesUtil.addErrorMessage(null,
                        this.bundleLabel.getString("cobro_terminal"),
                        "No se ha configurado el ID del dispositivo (Point Smart).");
                return;
            }

            // 2. Determinar el monto exacto a cobrar en la terminal
            double montoACobrar = 0.0;
            if (this.venta.getOtroMonto() != null && this.venta.getOtroMonto() > 0) {
                montoACobrar = this.venta.getOtroMonto();
            } else if (this.montoRestante > 0) {
                montoACobrar = this.montoRestante;
            } else {
                montoACobrar = this.venta.getTotal();
            }

            if (montoACobrar <= 0) {
                FacesUtil.addErrorMessage(null,
                        this.bundleLabel.getString("cobro_terminal"),
                        "El monto a cobrar debe ser mayor a cero.");
                return;
            }

            // Convertir monto a double con dos decimales (requerido por MercadoPagoPointService)
            // Si hay "otro monto" capturado se cobra con su comisión; si no, se respeta el monto calculado arriba
            if (this.venta.getOtroMonto() != null && this.venta.getOtroMonto() > 0 && this.valorComision > 0) {
                montoACobrar = this.valorComision;
            }
            BigDecimal amount = BigDecimal.valueOf(montoACobrar).setScale(2, java.math.RoundingMode.HALF_UP);
            String deviceId = this.ctp.getDeviceId();

            // 3. Invocación al servicio de Mercado Pago Point
            MercadoPagoPointService service = new MercadoPagoPointService();
            String reference = String.valueOf(this.venta.getConsecutivo()) + "_" + String.valueOf(this.venta.getAnio());
            PointOrderResponse intentId = service.crearOrdenCobroPoint(this.ctp.getAccessToken(), deviceId, String.valueOf(amount),
                    reference, this.tienda.getNombre(), this.ctp.getImprimeVoucher());

            if (intentId != null) {
                // Estado exitoso al enviar la orden a la terminal

                this.intentIdActual = intentId.getId();
                this.esperandoPagoTerminal = true;
                this.estadoPagoTerminal = "PENDIENTE";

                this.venta.setOrderMPId(this.intentIdActual);

                FacesUtil.addSuccessMessage(null,
                        this.bundleMessage.getString("registro_satisfactorio"),
                        "Solicitud enviada a la terminal de pago. Esperando confirmación...");
                PrimeFaces.current().executeScript("PF('pollTerminal').start();");
            } else {
                this.esperandoPagoTerminal = false;
                this.estadoPagoTerminal = "ERROR";
                FacesUtil.addErrorMessage(null,
                        this.bundleLabel.getString("cobro_terminal"),
                        "No se pudo crear el intento de pago en la terminal. Verifique la conexión.");
            }

        } catch (Exception ee) {
            this.esperandoPagoTerminal = false;
            this.estadoPagoTerminal = "ERROR";
            LOG.log(Level.SEVERE, "Error al enviar el cobro a la terminal: " + ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null,
                    this.bundleLabel.getString("cobro_terminal"),
                    "Ocurrió un error al procesar el cobro en la terminal: " + ee.getMessage());
        }
    }

    public void consultarEstadoPagoTerminal() {
        LOG.log(Level.INFO, "Verificando PAGO: {0}", this.intentIdActual);

        // Validación inicial del estado de espera
        if (!this.esperandoPagoTerminal || this.intentIdActual == null || this.intentIdActual.trim().isEmpty()) {
            PrimeFaces.current().executeScript("PF('pollTerminal').stop();");
            return;
        }

        try {
            MercadoPagoPointService mpService = new MercadoPagoPointService();
            PointOrderResponse jsonRespuesta = mpService.consultarEstadoOrden(this.intentIdActual, this.ctp);

            if (jsonRespuesta == null || jsonRespuesta.getStatus() == null) {
                return;
            }

            String status = jsonRespuesta.getStatus().toLowerCase();

            switch (status) {
                case "processed":
                    LOG.log(Level.INFO, "Pago procesado exitosamente: {0}", new Gson().toJson(jsonRespuesta));
                    this.esperandoPagoTerminal = false;
                    this.estadoPagoTerminal = "PAGO APROBADO";
                    // Extraer referencia del pago procesado si está disponible
                    if (jsonRespuesta.getTransactions() != null
                            && jsonRespuesta.getTransactions().getPayments() != null
                            && !jsonRespuesta.getTransactions().getPayments().isEmpty()) {

                        PaymentResponse payment = jsonRespuesta.getTransactions().getPayments().get(0);
                        this.venta.setNumReferencia(payment.getReferenceId());
                        /* Se establece el tipo de pago */
                        switch (payment.getPaymentMethod().getType()) {
                            case "credit_card":
                                FormaPago formaPagoTC = lstFormaPago.stream()
                                        .filter(fp -> fp.getDescripcion() != null && "Tarjeta Crédito".equalsIgnoreCase(fp.getDescripcion().trim()))
                                        .findFirst()
                                        .orElse(null);
                                this.venta.setIdFormaPago(formaPagoTC);
                                break;
                            case "debit_card":
                                FormaPago formaPagoTD = lstFormaPago.stream()
                                        .filter(fp -> fp.getDescripcion() != null && "Tarjeta Débito".equalsIgnoreCase(fp.getDescripcion().trim()))
                                        .findFirst()
                                        .orElse(null);
                                this.venta.setIdFormaPago(formaPagoTD);
                                break;
                            default:
                                break;
                        }
                    }

                    // Asignar monto pagado a la venta y guardar
                    if (this.venta.getOtroMonto() <= 0) {
                        this.venta.setOtroMonto(this.montoRestante);
                    }
                    restar_montos();
                    PrimeFaces.current().executeScript("PF('pollTerminal').stop();");
                    guardar_cobro();
                    FacesUtil.addSuccessMessage(null, "Pago recibido con éxito desde la terminal.", "");
                    // El poll solo refresca el estado; los componentes pesados se actualizan una vez, al aprobarse el pago
                    PrimeFaces.current().ajax().update("frmVenta:pnlVenta", "frmVenta:tbVentas", "frmVenta:d_preview",
                            "frmVenta:pnlResumenPago", "frmVenta:btnCobrar2", "frmVenta:btnCupon",
                            "frmVenta:pnlDescuento", "frmVenta:pnlTicket", "frmVenta:growl_venta");
                    break;

                case "canceled":
                    this.esperandoPagoTerminal = false;
                    this.estadoPagoTerminal = "CANCELADO";
                    this.intentIdActual = null;
                    PrimeFaces.current().executeScript("PF('pollTerminal').stop();");
                    FacesUtil.addErrorMessage(null, "El pago fue cancelado en la terminal.", "");
                    PrimeFaces.current().ajax().update("frmVenta:pnlStatusMP");
                    break;

                case "expired":
                    this.esperandoPagoTerminal = false;
                    this.estadoPagoTerminal = "EXPIRADO";
                    this.intentIdActual = null;
                    PrimeFaces.current().executeScript("PF('pollTerminal').stop();");
                    FacesUtil.addErrorMessage(null, "El tiempo para realizar el pago en la terminal ha expirado.", "");
                    PrimeFaces.current().ajax().update("frmVenta:pnlStatusMP");
                    break;

                case "failed":
                    this.esperandoPagoTerminal = false;
                    this.estadoPagoTerminal = "FALLIDO";
                    PrimeFaces.current().executeScript("PF('pollTerminal').stop();");
                    FacesUtil.addErrorMessage(null, "El procesamiento del pago en la terminal ha fallado.", "");
                    PrimeFaces.current().ajax().update("frmVenta:pnlStatusMP");
                    break;

                case "refunded":
                    this.esperandoPagoTerminal = false;
                    this.estadoPagoTerminal = "REEMBOLSADO";
                    PrimeFaces.current().executeScript("PF('pollTerminal').stop();");
                    FacesUtil.addWarningMessage(null, "El pago de la orden ha sido reembolsado.", "");
                    PrimeFaces.current().ajax().update("frmVenta:pnlStatusMP");
                    break;

                case "action_required":
                    // La terminal o cliente requiere realizar alguna acción (ej. insertar tarjeta, ingresar PIN)
                    this.estadoPagoTerminal = "ACCIÓN REQUERIDA";
                    LOG.log(Level.INFO, "Esperando acción del usuario en la terminal...");
                    // No se detiene el poll; continúa consultando en el siguiente intervalo
                    break;

                default:
                    // Estados transitorios como "opened" o "at_terminal" continúan en polling
                    LOG.log(Level.INFO, "Estado actual de la orden: {0}", status);
                    break;
            }

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al consultar estado de pago en la terminal", e);
        }
    }

    public void cancelarCobroTerminal() {
        MercadoPagoPointService service = new MercadoPagoPointService();
        PointOrderResponse cancelResponse = service.cancelarCobroPoint(this.ctp.getAccessToken(), this.intentIdActual);

        if (cancelResponse != null && "canceled".equalsIgnoreCase(cancelResponse.getStatus())) {
            this.esperandoPagoTerminal = false;
            this.estadoPagoTerminal = "CANCELADO";
            this.intentIdActual = null;
            FacesUtil.addSuccessMessage(null, "Cancelación", "La orden fue cancelada correctamente en la terminal.");
        }
    }

    public void copiarMontoAMercadoPago() {
        if (this.venta != null) {
            if (this.venta.getMontoEfectivo() != null && this.venta.getMontoEfectivo().doubleValue() > 0) {
                // Antes se ponía el efectivo en 0 y luego se copiaba ese 0 (se perdía el monto)
                double efectivoPrevio = this.venta.getMontoEfectivo();
                this.venta.setMontoEfectivo(0d);
                this.venta.setOtroMonto(efectivoPrevio);
            } else {
                this.venta.setOtroMonto(this.montoRestante);
            }
            calcular_comision_();
            restar_montos();
        }
    }

    public void cargar_terminales_pdv() {
        this.query = this.em.createQuery("SELECT c FROM ConfiguracionTerminalPago c WHERE c.activo = true AND c.baja = false AND c.idCaja = :caja", ConfiguracionTerminalPago.class)
                .setParameter("caja", this.cajaCorte.getIdCaja())
                .setMaxResults(1);
        this.ctp = (this.query.getResultList().isEmpty() ? null : (ConfiguracionTerminalPago) this.query.getSingleResult());
        if (this.ctp != null) {
            MercadoPagoPointService mpPointService = new MercadoPagoPointService();
            this.modoTerminal = mpPointService.obtenerModoOperacionTerminal(this.ctp);
            if (this.modoTerminal != null && this.modoTerminal.equals("STANDALONE")) {
                // Obtener las cadenas de los ResourceBundle
                String titulo = "Terminal Punto de Venta";
                String mensaje = "La terminal debe de estar en modo PDV para poder realizar el cobro desde sistema.";

                // Script seguro: Espera a que window.Swal esté disponible antes de ejecutar
                String script = String.format(
                        "setTimeout(function() { "
                        + "  if (typeof Swal !== 'undefined') { "
                        + "    Swal.fire({ "
                        + "      icon: 'warning', "
                        + "      title: '<span style=\"font-size: 26px !important;\">%s</span>', "
                        + "      html: '<p style=\"font-size: 18px !important; color: #333 !important;\">%s</p>', "
                        + "      confirmButtonText: 'Aceptar', "
                        + "      confirmButtonColor: '#3085d6' "
                        + "    }); "
                        + "  } else { "
                        + "    alert('%s'); "
                        + "  } "
                        + "}, 30);",
                        titulo, mensaje, mensaje
                );
                PrimeFaces.current().executeScript(script);
            }
        }
    }

    // </editor-fold>
    // <editor-fold defaultstate="collapsed" desc="Cotizaciones">
    /**
     * Cotizaciones *
     */
    /**
     * Consulta y despliega las cotizaciones activas (Pendientes o Aprobadas)
     */
    public void prepararCotizacionesVenta() {
        try {
            String jpql = "SELECT c FROM Cotizacion c WHERE c.baja = false "
                    + "AND c.idEstatusCotizacion.idEstatusCotizacion IN (1) " // 1: PENDIENTE, 2: APROBADA
                    + "ORDER BY c.anio DESC, c.consecutivo DESC";
            this.query = this.em.createQuery(jpql, Cotizacion.class);
            this.lstCotizacionesVigentes = this.query.getResultList();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error consultando cotizaciones para venta", e);
        }
    }

    /**
     * Carga las partidas de una cotización seleccionada en la venta actual
     */
    public void cargarCotizacionAVenta(Cotizacion cot) {
        try {
            if (cot == null) {
                return;
            }

            // 1. Asignar cliente de la cotización si existe
            if (cot.getIdCliente() != null) {
                this.venta.setIdCliente(cot.getIdCliente());
            }

            // 2. Obtener los detalles de la cotización
            Query qDet = this.em.createQuery("SELECT cd FROM CotizacionDetalle cd WHERE cd.baja = false AND cd.idCotizacion = :cot", CotizacionDetalle.class);
            qDet.setParameter("cot", cot);
            List<CotizacionDetalle> lstDet = qDet.getResultList();

            if (this.lstVentaProducto == null) {
                this.lstVentaProducto = new ArrayList<>();
            }

            // 3. Convertir partidas de cotización a VentaProducto
            for (CotizacionDetalle cd : lstDet) {
                if (cd.getIdProductoColorTipoMaterial() != null) {
                    VentaProducto vp = new VentaProducto();
                    vp.setIdVenta(this.venta);
                    vp.setIdEmpleadoTienda(this.empleadoTienda);
                    vp.setIdProductoColorTipoMaterial(cd.getIdProductoColorTipoMaterial());
                    vp.setIdAlmacenProducto(cd.getIdAlmacenProducto());
                    vp.setIdTalla(cd.getIdAlmacenProducto() != null ? cd.getIdAlmacenProducto().getIdTalla() : null);
                    vp.setCantidad(cd.getCantidad());
                    vp.setCostoProducto(cd.getPrecioUnitario());
                    vp.setCostoOriginal(cd.getPrecioUnitario());
                    vp.setOferta(Boolean.FALSE);
                    vp.setBaja(Boolean.FALSE);

                    this.lstVentaProducto.add(vp);
                }
            }

            // 4. Guardar Venta y Recalcular Totales y Promociones
            this.venta.setIdCajaCorte(this.cajaCorte);
            this.venta.setIdCotizacion(cot);
            this.venta.setMontoEfectivo(0d);
            guardar_venta();
            calcularTotal();

            FacesUtil.addSuccessMessage(null, "Cotización COT-" + cot.getAnio() + "-" + cot.getConsecutivo() + " cargada con éxito a la venta.", "");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al importar cotización a la venta", e);
            FacesUtil.addErrorMessage(null, "Error al cargar la cotización", e.getMessage());
        }
    }

    /**
     * Guarda los productos capturados en la pantalla de venta directamente como
     * Cotización
     */
    public void guardarCarritoComoCotizacion() {
        try {
            if (this.lstVentaProducto == null || this.lstVentaProducto.isEmpty()) {
                FacesUtil.addWarningMessage(null, "Agregue al menos un producto a la venta para cotizar.", "");
                return;
            }

            uTx.begin();

            Calendar cal = Calendar.getInstance();
            int anioActual = cal.get(Calendar.YEAR);

            Cotizacion novaCot = new Cotizacion();
            novaCot.setIdUsuario(this.usuario);
            novaCot.setIdTienda(this.tienda);
            novaCot.setIdCliente(this.venta.getIdCliente());
            novaCot.setFechaCotizacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            novaCot.setIdEstatusCotizacion(new EstatusCotizacion(1)); // PENDIENTE
            novaCot.setDescripcion("Cotización generada desde PV");
            novaCot.setAnio(anioActual);
            novaCot.setSubTotal(this.venta.getSubTotal());
            novaCot.setMontoIva(this.valorIva);
            novaCot.setPorcentajeIva(16);
            novaCot.setTotal(this.venta.getTotal());
            novaCot.setBaja(Boolean.FALSE);

            Query qConsecutivo = this.query = this.em.createQuery("SELECT COALESCE(MAX(c.consecutivo), 0) + 1 FROM Cotizacion c WHERE c.anio = :anio AND c.idTienda = :tienda")
                    .setParameter("anio", anioActual)
                    .setParameter("tienda", this.tienda);
            Number maxConsecutivo = (Number) qConsecutivo.getSingleResult();
            novaCot.setConsecutivo(maxConsecutivo != null ? maxConsecutivo.intValue() : 1);

            this.em.persist(novaCot);
            this.em.flush();

            for (VentaProducto vp : this.lstVentaProducto) {
                CotizacionDetalle cd = new CotizacionDetalle();
                cd.setIdCotizacion(novaCot);
                cd.setIdAlmacenProducto(vp.getIdAlmacenProducto());
                cd.setIdProductoColorTipoMaterial(vp.getIdProductoColorTipoMaterial());
                cd.setCantidad(vp.getCantidad());
                cd.setPrecioUnitario(vp.getCostoProducto());
                cd.setSubtotal(vp.getCostoProducto() * vp.getCantidad().doubleValue());
                cd.setBaja(Boolean.FALSE);

                this.em.persist(cd);
            }

            this.em.flush();
            uTx.commit();

            FacesUtil.addSuccessMessage(null, "Cotización COT-" + novaCot.getAnio() + "-" + String.format("%05d", novaCot.getConsecutivo()) + " guardada correctamente.", "");
            nueva_venta(); // Limpia la pantalla de venta tras cotizar
        } catch (Exception e) {
            try {
                uTx.rollback();
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, "Error guardando cotización desde venta", e);
        }
    }
// </editor-fold>
}
