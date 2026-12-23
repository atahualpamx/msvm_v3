package com.misistemavendemas.bean;

import com.misistemavendemas.clases.TallaCustom;
import com.misistemavendemas.datamodel.EntradaLazyDataModel;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Banco;
import java.io.Serializable;
import java.util.List;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.EntradaAbono;
import com.misistemavendemas.entities.EntradaProducto;
import com.misistemavendemas.entities.FormaPago;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Producto;
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import com.misistemavendemas.entities.ProductoPrecio;
import com.misistemavendemas.entities.Proveedor;
import com.misistemavendemas.entities.Talla;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TipoDescuento;
import com.misistemavendemas.entities.TipoEntrada;
import com.misistemavendemas.entities.TipoMaterial;
import com.misistemavendemas.entities.TipoTalla;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.InventarioService;
import com.misistemavendemas.util.TxUtil;
import com.misistemavendemas.task.TaskResizeImages;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.apache.tika.mime.MimeType;
import org.apache.tika.mime.MimeTypes;
import org.primefaces.PrimeFaces;
import org.primefaces.component.inputnumber.InputNumber;
import org.primefaces.event.CellEditEvent;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.file.UploadedFile;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("entradaBean")
public class EntradaBean implements Serializable {
    @Inject
    private InventarioService inventarioService;
    @Inject
    private TiendaBean tiendaBean;
    @Inject
    private AlmacenBean almacenBean;
    @Inject
    private ProveedorBean proveedorBean;
    @Inject
    private FormaPagoBean formaPagoBean;
    @Inject
    private BancoBean bancoBean;
    @Inject
    private TipoTallaBean tipoTallaBean;
    @Inject
    private TipoDescuentoBean tipoDescuentoBean;
    @Inject
    private TipoEntradaBean tipoEntradaBean;
    @Inject
    private MarcaBean marcaBean;
    @Inject
    private TallaBean tallaBean;
    @Inject
    private ProductoBean productoBean;
    @Inject
    private ConfiguracionBean configuracionBean;

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    private static final Logger LOG = Logger.getLogger(EntradaBean.class.getCanonicalName());
    private Query query = null;
    private Empresa empresa;
    private Usuario usuario;
    private Producto producto;
    private Proveedor proveedor;
    private Marca marca;
    private Entrada entrada;
    private EntradaAbono entradaAbono;
    private Tienda tienda;
    private TipoTalla tipoTalla;
    private TipoMaterial tipoMaterial;
    private ProductoColorTipoMaterial productoColorTipoMaterial;
    private Date fechaActual;
    private double valorIva;
    private double valorDescuento;
    private double precioCompra;
    private double saldoPendiente;
    private int totalPorTalla;
    private int tabIndex;
    private int cantidad;
    private boolean omitirMediosPuntos;
    private String codigoEntrada;
    private String tmpFile;
    private String codigoBarras;
    private List<EntradaProducto> lstEntradaProducto;
    private List<EntradaProducto> lstEntradaProductoTmp;
    private List<EntradaAbono> lstEntradaAbono;
    private List<ProductoPrecio> lstProductoPrecio;
    private List<Talla> lstTalla;
    private List<TallaCustom> lstTallaCustom;
    private List<Almacen> lstAlmacen;
    private List<Proveedor> lstProveedor;
    private List<Banco> lstBanco;
    private List<FormaPago> lstFormaPago;
    private List<TipoDescuento> lstTipoDescuento;
    private List<TipoEntrada> lstTipoEntrada;
    private List<Tienda> lstTienda;
    private List<Marca> lstMarca;
    private List<TipoTalla> lstTipoTallas;
    private List<TipoMaterial> lstTipoMaterial;
    private List<ProductoColorTipoMaterial> lstProdColorTipoMaterial;
    private List<Producto> lstProducto;
    private List<Date> lstRango;
    private LazyDataModel<Entrada> lstEntrada;
    private ResourceBundle bundle;
    private ResourceBundle bundleLabel;
    private UploadedFile facturaImg;
    
    private BigDecimal cantidadGranel;
    private Talla tallaComodin; // Talla 'N/A' asignada para granel

    public BigDecimal getCantidadGranel() {
        return cantidadGranel;
    }

    public void setCantidadGranel(BigDecimal cantidadGranel) {
        this.cantidadGranel = cantidadGranel;
    }

    public Talla getTallaComodin() {
        return tallaComodin;
    }

    public void setTallaComodin(Talla tallaComodin) {
        this.tallaComodin = tallaComodin;
    }

    public double getSaldoPendiente() {
        return saldoPendiente;
    }

    public void setSaldoPendiente(double saldoPendiente) {
        this.saldoPendiente = saldoPendiente;
    }

    public EntradaAbono getEntradaAbono() {
        return entradaAbono;
    }

    public void setEntradaAbono(EntradaAbono entradaAbono) {
        this.entradaAbono = entradaAbono;
    }

    public List<EntradaAbono> getLstEntradaAbono() {
        return lstEntradaAbono;
    }

    public void setLstEntradaAbono(List<EntradaAbono> lstEntradaAbono) {
        this.lstEntradaAbono = lstEntradaAbono;
    }

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }

    public List<TallaCustom> getLstTallaCustom() {
        return lstTallaCustom;
    }

    public void setLstTallaCustom(List<TallaCustom> lstTallaCustom) {
        this.lstTallaCustom = lstTallaCustom;
    }

    public boolean isOmitirMediosPuntos() {
        return omitirMediosPuntos;
    }

    public void setOmitirMediosPuntos(boolean omitirMediosPuntos) {
        this.omitirMediosPuntos = omitirMediosPuntos;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public int getTabIndex() {
        return tabIndex;
    }

    public void setTabIndex(int tabIndex) {
        this.tabIndex = tabIndex;
    }

    public String getTmpFile() {
        return tmpFile;
    }

    public void setTmpFile(String tmpFile) {
        this.tmpFile = tmpFile;
    }

    public int getTotalPorTalla() {
        return totalPorTalla;
    }

    public void setTotalPorTalla(int totalPorTalla) {
        this.totalPorTalla = totalPorTalla;
    }

    public ProductoColorTipoMaterial getProductoColorTipoMaterial() {
        return productoColorTipoMaterial;
    }

    public void setProductoColorTipoMaterial(ProductoColorTipoMaterial productoColorTipoMaterial) {
        this.productoColorTipoMaterial = productoColorTipoMaterial;
    }

    public double getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(double precioCompra) {
        this.precioCompra = precioCompra;
    }

    public TipoMaterial getTipoMaterial() {
        return tipoMaterial;
    }

    public void setTipoMaterial(TipoMaterial tipoMaterial) {
        this.tipoMaterial = tipoMaterial;
    }

    public List<TipoMaterial> getLstTipoMaterial() {
        return lstTipoMaterial;
    }

    public void setLstTipoMaterial(List<TipoMaterial> lstTipoMaterial) {
        this.lstTipoMaterial = lstTipoMaterial;
    }

    public List<ProductoColorTipoMaterial> getLstProdColorTipoMaterial() {
        return lstProdColorTipoMaterial;
    }

    public void setLstProdColorTipoMaterial(List<ProductoColorTipoMaterial> lstProdColorTipoMaterial) {
        this.lstProdColorTipoMaterial = lstProdColorTipoMaterial;
    }

    public List<Producto> getLstProducto() {
        return lstProducto;
    }

    public void setLstProducto(List<Producto> lstProducto) {
        this.lstProducto = lstProducto;
    }

    public TipoTalla getTipoTalla() {
        return tipoTalla;
    }

    public void setTipoTalla(TipoTalla tipoTalla) {
        this.tipoTalla = tipoTalla;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public List<TipoTalla> getLstTipoTallas() {
        return lstTipoTallas;
    }

    public void setLstTipoTallas(List<TipoTalla> lstTipoTallas) {
        this.lstTipoTallas = lstTipoTallas;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public double getValorDescuento() {
        return valorDescuento;
    }

    public void setValorDescuento(double valorDescuento) {
        this.valorDescuento = valorDescuento;
    }

    public double getValorIva() {
        return valorIva;
    }

    public void setValorIva(double valorIva) {
        this.valorIva = valorIva;
    }

    public List<Tienda> getLstTienda() {
        return lstTienda;
    }

    public void setLstTienda(List<Tienda> lstTienda) {
        this.lstTienda = lstTienda;
    }

    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }

    public List<TipoEntrada> getLstTipoEntrada() {
        return lstTipoEntrada;
    }

    public String getCodigoEntrada() {
        return codigoEntrada;
    }

    public void setCodigoEntrada(String codigoEntrada) {
        this.codigoEntrada = codigoEntrada;
    }

    public void setLstTipoEntrada(List<TipoEntrada> lstTipoEntrada) {
        this.lstTipoEntrada = lstTipoEntrada;
    }

    public List<TipoDescuento> getLstTipoDescuento() {
        return lstTipoDescuento;
    }

    public void setLstTipoDescuento(List<TipoDescuento> lstTipoDescuento) {
        this.lstTipoDescuento = lstTipoDescuento;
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

    public List<Proveedor> getLstProveedor() {
        return lstProveedor;
    }

    public void setLstProveedor(List<Proveedor> lstProveedor) {
        this.lstProveedor = lstProveedor;
    }

    public List<Almacen> getLstAlmacen() {
        return lstAlmacen;
    }

    public void setLstAlmacen(List<Almacen> lstAlmacen) {
        this.lstAlmacen = lstAlmacen;
    }

    public LazyDataModel<Entrada> getLstEntrada() {
        return lstEntrada;
    }

    public void setLstEntrada(LazyDataModel<Entrada> lstEntrada) {
        this.lstEntrada = lstEntrada;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Entrada getEntrada() {
        return entrada;
    }

    public void setEntrada(Entrada entrada) {
        this.entrada = entrada;
    }

    public List<EntradaProducto> getLstEntradaProducto() {
        return lstEntradaProducto;
    }

    public void setLstEntradaProducto(List<EntradaProducto> lstEntradaProducto) {
        this.lstEntradaProducto = lstEntradaProducto;
    }

    public List<ProductoPrecio> getLstProductoPrecio() {
        return lstProductoPrecio;
    }

    public void setLstProductoPrecio(List<ProductoPrecio> lstProductoPrecio) {
        this.lstProductoPrecio = lstProductoPrecio;
    }

    public List<Talla> getLstTalla() {
        return lstTalla;
    }

    public void setLstTalla(List<Talla> lstTalla) {
        this.lstTalla = lstTalla;
    }

    public EntradaBean() {

    }

    @PostConstruct
    public void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            usuario = (Usuario) session.getAttribute("amxUsr");
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
                this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
                this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            }
            this.fechaActual = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaActual);
            cal.add(Calendar.DAY_OF_MONTH, -0);
            this.lstRango = new ArrayList<Date>();
            this.lstRango.add(cal.getTime());
            this.lstRango.add(fechaActual);
            this.lstProveedor = this.proveedorBean.cargarProveedorss();
            cargar_entradas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_entradas() {
        try {
            this.lstEntrada = new EntradaLazyDataModel(em, this.empresa, this.tienda, this.lstRango.get(0), this.lstRango.get(1), this.proveedor);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void editar_entrada(Entrada entrada) {
        PrimeFaces current = PrimeFaces.current();
        try {
            cargar_catalogos_factura();
            this.query = this.em.createQuery("SELECT e FROM Entrada e WHERE e.idEntrada = :idEntrada", Entrada.class);
            this.query.setParameter("idEntrada", entrada.getIdEntrada());
            this.entrada = (Entrada) this.query.getSingleResult();
            this.codigoEntrada = generarCodigoEntrada(this.entrada);
            this.tienda = this.entrada.getIdAlmacen().getIdTienda();
            this.tipoTalla = null;
            this.marca = null;
            this.producto = null;
            this.tipoMaterial = null;
            this.lstTalla = null;
            this.productoColorTipoMaterial = null;
            this.omitirMediosPuntos = false;
            this.precioCompra = 0d;
            this.cantidadGranel = BigDecimal.ZERO;
            cambiarTienda();
            calcularTotal();
            if (!entrada.getMigrado()) {
                cargar_catalogos_productos();
            }
            cargar_abonos();
            cargar_entrada_productos();
            this.lstEntradaProductoTmp = new ArrayList<>();
            current.executeScript("PF('popentrada').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_abonos() {
        try {
            this.lstEntradaAbono = this.em.createQuery("SELECT a FROM EntradaAbono a WHERE a.idEntrada = :entrada ORDER BY a.fechaPago DESC", EntradaAbono.class)
                    .setParameter("entrada", this.entrada)
                    .getResultList();
        } catch (Exception ee) {
        }
    }

    public void borrar_entrada(Entrada entrada) {
        try {
            /**
             * Se da de baja la entrada *
             */
            uTx.begin();
            entrada.setBaja(true);
            this.em.merge(entrada);
            this.em.flush();

            /**
             * Se dan de baja los registros relacionados a la entrada *
             */
            this.em.createNativeQuery("UPDATE EntradaProducto SET baja = 1 WHERE idEntrada = ?")
                    .setParameter(1, entrada.getIdEntrada()).executeUpdate();
            uTx.commit();
            cargar_entradas();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nueva_entrada() {
        PrimeFaces current = PrimeFaces.current();
        try {
            this.lstTienda = null;
            this.codigoEntrada = "";
            this.tienda = null;
            this.tipoTalla = null;
            this.entrada = new Entrada();
            this.entrada.setIdEmpresa(this.empresa);
            this.entrada.setIncluyeDescuento(false);
            this.entrada.setACredito(false);
            this.entrada.setIncluyeIVA(false);
            this.entrada.setBaja(false);
            this.valorIva = 0;
            this.valorDescuento = 0;
            this.lstEntradaProducto = new ArrayList<>();
            this.tipoTalla = null;
            this.marca = null;
            this.producto = null;
            this.tipoMaterial = null;
            this.lstTalla = null;
            this.productoColorTipoMaterial = null;
            this.omitirMediosPuntos = false;
            this.precioCompra = 0d;
            this.cantidadGranel = BigDecimal.ZERO;
            cargar_catalogos_factura();
            this.tabIndex = 0;
            current.executeScript("PF('popentrada').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_catalogos_factura() {
        try {
            this.lstTienda = this.tiendaBean.cargarTiendass();
            this.lstTipoDescuento = this.tipoDescuentoBean.cargarTipoDescuentoes();
            this.lstFormaPago = this.formaPagoBean.cargarFormaPagoes();
            this.lstBanco = this.bancoBean.cargarBancoes();
            this.lstTipoEntrada = this.tipoEntradaBean.cargarTipoEntradaes();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void generarCodigoEntrada() {
        this.codigoEntrada = "";
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy");
            Date fa = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            String year = sdf.format(fa);
            String consecutivo = "";
            Entrada ent = new Entrada();
            this.query = this.em.createQuery("SELECT e FROM Entrada e WHERE e.baja = false "
                    + "AND e.idEmpresa = :idEmpresa AND e.idTipoEntrada = :idTipoEntrada "
                    + "AND e.anio = :anio ORDER BY e.idEntrada DESC", Entrada.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.query.setParameter("idTipoEntrada", this.entrada.getIdTipoEntrada());
            this.query.setParameter("anio", Integer.parseInt(year));
            try {
                ent = (Entrada) this.query.setMaxResults(1).getResultList().get(0);
            } catch (Exception ee) {
            }

            if (ent.getIdEntrada() == null) {
                consecutivo = String.format("%04d", 1);
            } else {
                consecutivo = String.valueOf(ent.getConsecutivo() + 1);
                consecutivo = String.format("%04d", Integer.parseInt(consecutivo));
            }

            StringBuilder builder = new StringBuilder();
            builder.append(this.entrada.getIdTipoEntrada().getCodigo());
            builder.append("-");
            builder.append(consecutivo);
            builder.append("-").append(year);
            this.codigoEntrada = builder.toString();
            this.entrada.setAnio(Integer.parseInt(year));
            this.entrada.setConsecutivo(Integer.parseInt(consecutivo));
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public String generarCodigoEntrada(Entrada entrada) {
        String codigoEntrada = "";
        String consecutivo = String.format("%04d", entrada.getConsecutivo());
        try {
            StringBuilder builder = new StringBuilder();
            builder.append(entrada.getIdTipoEntrada().getCodigo());
            builder.append("-");
            builder.append(consecutivo);
            builder.append("-").append(entrada.getAnio());
            codigoEntrada = builder.toString();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return codigoEntrada;
    }

    public void guardar() {
        PrimeFaces current = PrimeFaces.current();
        try {
            if (this.entrada.getIdEntrada() == null) {
                crear();
                cargar_catalogos_productos();
            } else {
                actualizar();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        this.lstEntradaProductoTmp = new ArrayList<>();

        current.executeScript("PF('popentrada').show();");
    }

    private void crear() {
        try {
            uTx.begin();
            this.entrada.setFechaMovimiento(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.entrada.setBaja(Boolean.FALSE);
            this.entrada.setIdUsuario(this.usuario);
            this.em.persist(this.entrada);
            this.em.flush();
            uTx.commit();
            this.tabIndex = 1;
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException | SecurityException | SystemException ex) {
                Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.entrada);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException | SecurityException | SystemException ex) {
                Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void cambiarTienda() {
        try {
            this.lstAlmacen = this.almacenBean.cargarAlmaceness(this.tienda);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void calcularTotal() {
        try {
            double operacion1 = 0;
            double porcentaje = 0;
            this.entrada.setMontoTotal(0.0);
            if (this.entrada.getMontoSubtotal() != null) {
                if (this.entrada.getIncluyeDescuento()) {
                    if (this.entrada.getIdTipoDescuento().getSimbolo().equals("$")) {
                        if (operacion1 != 0) {
                            operacion1 = operacion1 - this.entrada.getMontoDescuento();
                            this.valorDescuento = this.entrada.getMontoDescuento();
                        } else {
                            operacion1 = this.entrada.getMontoSubtotal() - this.entrada.getMontoDescuento();
                            this.valorDescuento = this.entrada.getMontoDescuento();
                        }

                    } else {
                        if (operacion1 != 0) {
                            porcentaje = (this.entrada.getMontoSubtotal() * this.entrada.getMontoDescuento()) / 100;
                            operacion1 = operacion1 - porcentaje;
                            this.valorDescuento = porcentaje;
                        } else {
                            porcentaje = (this.entrada.getMontoSubtotal() * this.entrada.getMontoDescuento()) / 100;
                            operacion1 = this.entrada.getMontoSubtotal() - porcentaje;
                            this.valorDescuento = porcentaje;
                        }
                    }
                } else {
                    this.valorDescuento = 0;
                    if (operacion1 == 0) {
                        operacion1 = this.entrada.getMontoSubtotal();
                    }
                }

                if (this.entrada.getIncluyeIVA()) {
                    porcentaje = ((this.entrada.getMontoSubtotal() - this.valorDescuento) * this.entrada.getIva()) / 100;
                    this.valorIva = porcentaje;
                    operacion1 = (this.entrada.getMontoSubtotal() - this.valorDescuento) + porcentaje;
                } else {
                    this.valorIva = 0;
                }
                this.entrada.setMontoTotal(operacion1);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_tiendas() {
        try {
            this.lstTienda = this.tiendaBean.cargarTiendass();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_almacenes() {
        try {
            cambiarTienda();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_proveedores() {
        try {
            this.lstProveedor = this.proveedorBean.cargarProveedorss();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_proveedor_post_cerrar() {
        try {
            this.lstProveedor = this.proveedorBean.cargarProveedorss();
            this.query = this.em.createQuery("SELECT m FROM Proveedor m "
                    + "WHERE m.baja = false AND m.idEmpresa = :idEmpresa "
                    + "ORDER BY m.idProveedor DESC", Proveedor.class)
                    .setParameter("idEmpresa", this.empresa);
            Proveedor proveedor = (Proveedor) this.query.setMaxResults(1).getSingleResult();
            this.entrada.setIdProveedor(proveedor);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_marcas() {
        try {
            this.marca = this.marcaBean.getMarca();
            this.lstMarca = new ArrayList<>();
            this.lstMarca = this.marcaBean.cargarMarcas(this.entrada.getIdProveedor());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_catalogos_productos() {
        try {
            this.lstMarca = new ArrayList<>();
            this.lstMarca = this.marcaBean.cargarMarcas(this.entrada.getIdProveedor());
            this.lstTipoTallas = new ArrayList<>();
            this.lstTipoTallas = this.tipoTallaBean.cargarTiposTalla();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_catalogos_productos_post_cerrar() {
        try {
            this.lstMarca = new ArrayList<>();
            this.lstMarca = this.marcaBean.cargarMarcas(this.entrada.getIdProveedor());
            this.lstTipoTallas = new ArrayList<>();
            this.lstTipoTallas = this.tipoTallaBean.cargarTiposTalla();

            this.query = this.em.createQuery("SELECT m.idMarca FROM ProveedorMarca m "
                    + "WHERE m.baja = false AND m.idProveedor = :idProveedor "
                    + "ORDER BY m.idProveedorMarca DESC", Marca.class);
            this.query.setParameter("idProveedor", this.entrada.getIdProveedor());
            this.marca = (Marca) this.query.setMaxResults(1).getSingleResult();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nueva_marca() {
        try {
            this.marcaBean.setProveedor(this.entrada.getIdProveedor());
            this.marcaBean.nuevo_marca();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cambio_tipo_talla() {
        try {
            this.lstEntradaProductoTmp = new ArrayList<>();
            this.lstTallaCustom = tallaBean.cargarTallasCustom(this.tipoTalla, this.omitirMediosPuntos);
            this.totalPorTalla = 0;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cambio_marca() {
        try {
            this.lstProducto = this.productoBean.cargarProductos(this.marca);
            ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
            Producto prod = (Producto) session.getAttribute("amxproducto");
            session.removeAttribute("amxproducto");
            if (prod != null) {
                this.producto = prod;
                cambio_producto();
            } else {
                this.tipoMaterial = new TipoMaterial();
                this.lstTipoMaterial = new ArrayList<>();
                this.productoColorTipoMaterial = new ProductoColorTipoMaterial();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cambio_marca_cerrar() {
        try {
            this.lstProducto = this.productoBean.cargarProductos(this.marca);
            this.producto = new Producto();
            ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
            Producto prod = (Producto) session.getAttribute("amxproducto");
            session.removeAttribute("amxproducto");
            if (prod != null) {
                this.producto = prod;
                cambio_producto();
            } else {
                this.tipoMaterial = new TipoMaterial();
                this.lstTipoMaterial = new ArrayList<>();
                this.productoColorTipoMaterial = new ProductoColorTipoMaterial();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private Talla obtenerTallaComodin() {
        try {
            Query q = this.em.createQuery("SELECT t FROM Talla t WHERE t.mex = 'N/A' AND t.baja = false", Talla.class);
            List<Talla> res = q.getResultList();
            if (!res.isEmpty()) {
                return res.get(0);
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al consultar la Talla Comodin: " + e.getMessage(), e);
        }
        return null;
    }

    public void cambio_producto() {
        try {
            this.tipoMaterial = new TipoMaterial();
            this.productoColorTipoMaterial = new ProductoColorTipoMaterial();
            this.lstTipoMaterial = this.productoBean.cargarTipoMaterial(this.producto);
            this.lstProdColorTipoMaterial = new ArrayList<>();
            
            if (this.producto != null && this.producto.getIdUnidadMedida() != null 
                    && Boolean.TRUE.equals(this.producto.getIdUnidadMedida().getPermiteDecimales())) {
                this.tallaComodin = obtenerTallaComodin();
                this.cantidadGranel = BigDecimal.ZERO;
            } else {
                this.cantidadGranel = BigDecimal.ZERO;
                this.tallaComodin = null;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cambio_tipo_material() {
        try {
            this.lstProdColorTipoMaterial = this.productoBean.cargarProductoColorTipoMaterial(this.tipoMaterial, this.producto);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevo_producto() {
        try {
            PrimeFaces current = PrimeFaces.current();
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            this.productoBean.cargar_catalogos();
            this.productoBean.nuevo_producto_iframe();
            this.productoBean.getProducto().setIdMarca(marca);
            HttpSession session = (HttpSession) ec.getSession(false);
            session.setAttribute("marca", this.marca);
            current.executeScript("PF('popproducto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_entrada_productos() {
        try {
            this.lstEntradaProducto = new ArrayList<>();
            this.query = this.em.createQuery("SELECT p FROM EntradaProducto p WHERE p.baja = false AND p.idEntrada = :idEntrada "
                    + "ORDER BY p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, p.idProductoColorTipoMaterial.idProducto.clave, "
                    + "p.idProductoColorTipoMaterial.idColor.nombre, p.idTalla.idTipoTalla, p.idTalla.mex ", EntradaProducto.class);
            this.query.setParameter("idEntrada", this.entrada);
            this.lstEntradaProducto = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void regenerar_codigo(EntradaProducto ep) {
        try {
            String codigo_barras = MyUtil.generarCodigoBarras(ep, em);
            uTx.begin();
            ep.setCodigoBarras(codigo_barras);
            this.em.merge(ep);
            this.em.flush();
            uTx.commit();
            cargar_entrada_productos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, "", ee.getMessage());
        }
    }

    public void quitar_entrada_producto(EntradaProducto entradaP) {
        try {
            uTx.begin();
            entradaP.setBaja(true);
            this.em.merge(entradaP);
            this.em.flush();
            uTx.commit();
            cargar_entrada_productos();
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, ee.getMessage());
            } catch (IllegalStateException | SecurityException | SystemException ex) {
                Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void buscar_producto() {
        try {
            if (!this.codigoBarras.equals("")) {
                this.query = this.em.createQuery("SELECT p FROM AlmacenProducto p "
                        + "WHERE p.baja = false AND p.codigoBarras = :codigoBarras "
                        + "AND p.idAlmacen.idTienda = :idTienda", AlmacenProducto.class);
                this.query.setParameter("idTienda", this.tienda);
                this.query.setParameter("codigoBarras", this.codigoBarras);
                if (this.query.getResultList().isEmpty()) {
                    this.codigoBarras = "";
                    this.cantidad = 0;
                    FacesUtil.addErrorMessage(null, this.bundle.getString("producto_inexistente"), this.bundle.getString("producto_inexistente"));
                } else {
                    AlmacenProducto ap = (AlmacenProducto) this.query.setMaxResults(1).getSingleResult();
                    try {
                        this.productoColorTipoMaterial = ap.getIdProductoColorTipoMaterial();
                        this.producto = ap.getIdProductoColorTipoMaterial().getIdProducto();

                        if (this.producto != null && this.producto.getIdUnidadMedida() != null 
                                && Boolean.TRUE.equals(this.producto.getIdUnidadMedida().getPermiteDecimales())) {
                            this.cantidadGranel = BigDecimal.valueOf(this.cantidad);
                            this.tallaComodin = ap.getIdTalla();
                        } else {
                            this.lstTallaCustom = new ArrayList<>();
                            TallaCustom tc = new TallaCustom();
                            tc.setTalla(ap.getIdTalla());
                            tc.setCantidad(this.cantidad);
                            this.lstTallaCustom.add(tc);
                        }

                        this.codigoBarras = "";
                        this.cantidad = 0;
                        agregar_producto();
                    } catch (Exception ee) {
                        LOG.log(Level.SEVERE, ee.getMessage());
                    }
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void agregar_producto() {
        try {
            boolean esGranel = (this.producto != null && this.producto.getIdUnidadMedida() != null 
                                && Boolean.TRUE.equals(this.producto.getIdUnidadMedida().getPermiteDecimales()));

            Map<String, EntradaProducto> mapEntradaProducto = new HashMap<>();
            for (EntradaProducto e : this.lstEntradaProducto) {
                String claveUnica = e.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getIdMarca() + "_"
                        + e.getIdProductoColorTipoMaterial().getIdProducto().getIdProducto() + "_"
                        + e.getIdProductoColorTipoMaterial().getIdTipoMaterial().getIdTipoMaterial() + "_"
                        + e.getIdProductoColorTipoMaterial().getIdColor().getIdColor() + "_"
                        + e.getIdTalla().getIdTalla();
                mapEntradaProducto.put(claveUnica, e);
            }

            if (esGranel) {
                if (this.cantidadGranel != null && this.cantidadGranel.compareTo(BigDecimal.ZERO) > 0) {
                    if (this.tallaComodin == null) {
                        this.tallaComodin = obtenerTallaComodin();
                    }
                    
                    EntradaProducto ep = new EntradaProducto();
                    ep.setCostoProducto(this.precioCompra);
                    ep.setIdProductoColorTipoMaterial(this.productoColorTipoMaterial);
                    ep.setIdEntrada(this.entrada);
                    ep.setCantidad(this.cantidadGranel);
                    ep.setIdTalla(this.tallaComodin);

                    String nuevaClave = ep.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getIdMarca() + "_"
                            + ep.getIdProductoColorTipoMaterial().getIdProducto().getIdProducto() + "_"
                            + ep.getIdProductoColorTipoMaterial().getIdTipoMaterial().getIdTipoMaterial() + "_"
                            + ep.getIdProductoColorTipoMaterial().getIdColor().getIdColor() + "_"
                            + ep.getIdTalla().getIdTalla();

                    String cb = getCodigoBarrasForProducto(this.tallaComodin, ep);
                    ep.setCodigoBarras(cb);

                    if (mapEntradaProducto.containsKey(nuevaClave)) {
                        EntradaProducto productoExistente = mapEntradaProducto.get(nuevaClave);
                        this.lstEntradaProducto.remove(productoExistente);
                        BigDecimal cantSum = ep.getCantidad().add(productoExistente.getCantidad());
                        ep.setCantidad(cantSum);
                    }
                    this.lstEntradaProducto.add(ep);
                }
            } else if (this.lstTallaCustom != null) {
                for (TallaCustom tc : this.lstTallaCustom) {
                    if (tc.getCantidad() != null) {
                        BigDecimal cant = BigDecimal.valueOf(tc.getCantidad());
                        EntradaProducto ep = new EntradaProducto();
                        ep.setCostoProducto(this.precioCompra);
                        ep.setIdProductoColorTipoMaterial(this.productoColorTipoMaterial);
                        ep.setIdEntrada(this.entrada);
                        ep.setCantidad(cant);
                        ep.setIdTalla(tc.getTalla());

                        String nuevaClave = ep.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getIdMarca() + "_"
                                + ep.getIdProductoColorTipoMaterial().getIdProducto().getIdProducto() + "_"
                                + ep.getIdProductoColorTipoMaterial().getIdTipoMaterial().getIdTipoMaterial() + "_"
                                + ep.getIdProductoColorTipoMaterial().getIdColor().getIdColor() + "_"
                                + ep.getIdTalla().getIdTalla();

                        String cb = getCodigoBarrasForProducto(tc.getTalla(), ep);
                        ep.setCodigoBarras(cb);

                        if (mapEntradaProducto.containsKey(nuevaClave)) {
                            EntradaProducto productoExistente = mapEntradaProducto.get(nuevaClave);
                            if (cant.compareTo(BigDecimal.ZERO) > 0) {
                                this.lstEntradaProducto.remove(productoExistente);
                                BigDecimal cantSum = ep.getCantidad().add(productoExistente.getCantidad());
                                ep.setCantidad(cantSum);
                                this.lstEntradaProducto.add(ep);
                            } else {
                                this.lstEntradaProducto.remove(productoExistente);
                            }
                        } else if (cant.compareTo(BigDecimal.ZERO) > 0) {
                            this.lstEntradaProducto.add(ep);
                        }
                    }
                }
            }

            if (this.lstEntradaProducto == null || this.lstEntradaProducto.isEmpty()) {
                FacesUtil.addErrorMessage(null, this.bundle.getString("error_producto"), "");
            } else {
                uTx.begin();
                for (EntradaProducto ep : this.lstEntradaProducto) {
                    EntradaProducto entradaP = existeEntradaProducto(ep);
                    if (entradaP != null && entradaP.getIdEntradaProducto() != null) {
                        entradaP.setCantidad(ep.getCantidad());
                        if (ep.getCostoProducto() != entradaP.getCostoProducto()) {
                            FacesUtil.addErrorMessage(null, this.bundle.getString("error_precio"), "");
                            uTx.rollback();
                            return;
                        }
                        ep = entradaP;
                    }
                    ep.setBaja(Boolean.FALSE);
                    if (ep.getIdEntradaProducto() != null) {
                        this.em.merge(ep);
                    } else {
                        this.em.persist(ep);
                    }
                }
                this.em.flush();
                uTx.commit();

                if (!esGranel && this.lstTallaCustom != null) {
                    for (TallaCustom tc : this.lstTallaCustom) {
                        tc.setCantidad(null);
                    }
                    cambio_tipo_talla();
                } else {
                    this.cantidadGranel = BigDecimal.ZERO;
                }

                cargar_entrada_productos();
                this.totalPorTalla = 0;
                this.precioCompra = 0d;
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            }
        } catch (Exception ee) {
            try {
                if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
                FacesUtil.addErrorMessage(null, "No se agregó el producto", ee.getMessage());
            } catch (Exception ex) {
                Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void remove_inputnumbers() {
        try {
            PrimeFaces.current().resetInputs("frmEntradaProducto:tabEntrada:myRep");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private EntradaProducto existeEntradaProducto(EntradaProducto ep) {
        EntradaProducto entProd = new EntradaProducto();
        try {
            this.query = this.em.createQuery("SELECT e FROM EntradaProducto e WHERE e.baja = false "
                    + "AND e.idProductoColorTipoMaterial.idProductoColorTipoMaterial = :idProductoColorTipoMaterial AND e.idTalla.idTalla = :idTalla "
                    + "AND e.idEntrada.idEntrada = :idEntrada", EntradaProducto.class);
            this.query.setParameter("idProductoColorTipoMaterial", ep.getIdProductoColorTipoMaterial().getIdProductoColorTipoMaterial());
            this.query.setParameter("idTalla", ep.getIdTalla().getIdTalla());
            this.query.setParameter("idEntrada", ep.getIdEntrada().getIdEntrada());
            List<EntradaProducto> resultados = this.query.getResultList();
            entProd = resultados.isEmpty() ? null : resultados.get(0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        return entProd;
    }

    public void onCellEditEntradaProducto(CellEditEvent event) {
        Object newValue = event.getNewValue();
        EntradaProducto select = lstEntradaProducto.get(event.getRowIndex());
        if (newValue != null) {
            try {
                uTx.begin();
                this.em.merge(select);
                this.em.flush();
                uTx.commit();
                cargar_entrada_productos();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
            } catch (Exception ex) {
                try {
                    uTx.rollback();
                } catch (IllegalStateException | SecurityException | SystemException ex1) {
                    Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex1);
                }
            }
        }
    }

    public int getTotalProductos() {
        BigDecimal total = BigDecimal.ZERO;
        try {
            for (EntradaProducto ep : this.lstEntradaProducto) {
                total = total.add(ep.getCantidad());
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al calcular el total de productos (getTotalProductos(): " + ee.getMessage(), ee);
        }

        return total.intValue();
    }

    public String getTotalProductos(Entrada entrada) {
        if (entrada == null) {
            return "0";
        }

        BigDecimal total = BigDecimal.ZERO;
        try {
            this.query = this.em.createQuery("SELECT SUM(e.cantidad) FROM EntradaProducto e "
                    + "WHERE e.baja = false AND e.idEntrada = :idEntrada");
            this.query.setParameter("idEntrada", entrada);

            Object result = this.query.getSingleResult();
            if (result != null) {
                total = new BigDecimal(result.toString());
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al calcular el total de productos en getTotalProductos(Entrada entrada): " + ee.getMessage(), ee);
        }

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }

        boolean tieneDecimales = total.stripTrailingZeros().scale() > 0;

        if (!tieneDecimales) {
            return String.valueOf(total.longValue());
        } else {
            DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
            DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
            return df.format(total);
        }
    }

    public double getTotalCosto() {
        BigDecimal totalBD = BigDecimal.ZERO;
        try {
            if (this.lstEntradaProducto != null) {
                for (EntradaProducto ep : this.lstEntradaProducto) {
                    if (ep != null && ep.getCantidad() != null) {
                        BigDecimal costo = BigDecimal.valueOf(ep.getCostoProducto());
                        BigDecimal subtotal = costo.multiply(ep.getCantidad());
                        totalBD = totalBD.add(subtotal);
                    }
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al calcular el total del costo: " + ee.getMessage(), ee);
        }
        return totalBD.setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    private Talla getTallaById(int idTalla) {
        Query q = this.em.createNamedQuery("Talla.findByIdTalla", Talla.class);
        q.setParameter("idTalla", idTalla);
        return (Talla) query.getSingleResult();
    }

    private String getCodigoBarrasForProducto(Talla talla, EntradaProducto ep) {
        int idTalla = talla.getIdTalla();

        Query q = this.em.createQuery("SELECT a FROM AlmacenProducto a "
                + "WHERE a.baja = false AND a.idProductoColorTipoMaterial = :idProductoColorTipoMaterial "
                + "AND a.idTalla.idTalla = :idTalla", AlmacenProducto.class);
        q.setParameter("idProductoColorTipoMaterial", this.productoColorTipoMaterial);
        q.setParameter("idTalla", idTalla);
        q.setMaxResults(1);

        List<AlmacenProducto> resultados = q.getResultList();
        AlmacenProducto ap = resultados.isEmpty() ? null : resultados.get(0);

        if (ap != null) {
            return ap.getCodigoBarras().trim();
        } else {
            return MyUtil.generarCodigoBarras(ep, em);
        }
    }

    public void asignarPrecio(AjaxBehaviorEvent event) {
        try {
            InputNumber in = (InputNumber) event.getComponent();
            this.precioCompra = (double) in.getValue();
        } catch (Exception ee) {
        }
    }

    public void tomarValor(AjaxBehaviorEvent event) {
        try {
            if (event == null || event.getComponent() == null) {
                return;
            }

            if (this.lstEntradaProductoTmp == null) {
                this.lstEntradaProductoTmp = new ArrayList<>();
            }

            InputNumber in = (InputNumber) event.getComponent();
            Talla talla = (Talla) in.getAttributes().get("talla");

            if (talla == null) {
                return;
            }

            Object rawValue = in.getValue();

            if (rawValue != null && !rawValue.toString().trim().isEmpty()) {
                BigDecimal cantBD = BigDecimal.ZERO;
                if (rawValue instanceof BigDecimal) {
                    cantBD = (BigDecimal) rawValue;
                } else if (rawValue instanceof Number) {
                    cantBD = BigDecimal.valueOf(((Number) rawValue).doubleValue());
                } else {
                    try {
                        cantBD = new BigDecimal(rawValue.toString().trim());
                    } catch (NumberFormatException e) {
                        cantBD = BigDecimal.ZERO;
                    }
                }

                EntradaProducto ep = new EntradaProducto();
                ep.setCostoProducto(this.precioCompra);
                ep.setIdProductoColorTipoMaterial(this.productoColorTipoMaterial);
                ep.setIdEntrada(this.entrada);
                ep.setCantidad(cantBD);
                ep.setIdTalla(talla);

                String cb = getCodigoBarrasForProducto(talla, ep);
                ep.setCodigoBarras(cb);

                Map<Integer, EntradaProducto> mapEntradaProducto = new HashMap<>();
                for (EntradaProducto e : this.lstEntradaProductoTmp) {
                    if (e != null && e.getIdTalla() != null && e.getIdTalla().getIdTalla() != null) {
                        mapEntradaProducto.put(e.getIdTalla().getIdTalla(), e);
                    }
                }

                boolean esMayorAZero = cantBD.compareTo(BigDecimal.ZERO) > 0;
                Integer idTallaActual = talla.getIdTalla();

                if (idTallaActual != null && mapEntradaProducto.containsKey(idTallaActual)) {
                    EntradaProducto productoExistente = mapEntradaProducto.get(idTallaActual);
                    this.lstEntradaProductoTmp.remove(productoExistente);
                    if (esMayorAZero) {
                        this.lstEntradaProductoTmp.add(ep);
                    }
                } else if (esMayorAZero) {
                    this.lstEntradaProductoTmp.add(ep);
                }
            }

            double acumulado = 0.0;
            for (EntradaProducto ent : this.lstEntradaProductoTmp) {
                if (ent != null && ent.getCantidad() != null) {
                    acumulado += ent.getCantidad().doubleValue();
                }
            }

            this.totalPorTalla = (int) acumulado;

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error en tomarValor: " + e.getMessage(), e);
        }
    }

    public void verificar_monto() {
        try {
            if (this.lstEntradaProducto == null || this.lstEntradaProducto.isEmpty()) {
                cargar_entrada_productos();
            }

            BigDecimal sumCostoBD = BigDecimal.ZERO;

            if (this.lstEntradaProducto != null) {
                for (EntradaProducto ep : this.lstEntradaProducto) {
                    if (ep != null && ep.getCantidad() != null) {
                        BigDecimal costo = BigDecimal.valueOf(ep.getCostoProducto());
                        BigDecimal subtotalItem = costo.multiply(ep.getCantidad());
                        sumCostoBD = sumCostoBD.add(subtotalItem);
                    }
                }
            }

            sumCostoBD = sumCostoBD.setScale(2, java.math.RoundingMode.HALF_UP);

            double subtotalEntradaVal = (this.entrada != null && this.entrada.getMontoSubtotal() != null)
                    ? this.entrada.getMontoSubtotal()
                    : 0.0;

            BigDecimal subtotalEntradaBD = BigDecimal.valueOf(subtotalEntradaVal)
                    .setScale(2, java.math.RoundingMode.HALF_UP);

            if (sumCostoBD.compareTo(subtotalEntradaBD) == 0) {
                FacesUtil.addSuccessMessage(null, this.bundle.getString("monto_correcto"), "");
            } else {
                String mensaje = String.format("%s ($%.2f / $%.2f)",
                        this.bundle.getString("monto_incorrecto"),
                        subtotalEntradaBD.doubleValue(),
                        sumCostoBD.doubleValue());

                FacesUtil.addErrorMessage(null, mensaje, "");
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error al verificar el monto de la entrada: " + ex.getMessage(), ex);
        }
    }

    public boolean monto_correcto() {
        try {
            if (this.lstEntradaProducto == null || this.lstEntradaProducto.isEmpty()) {
                cargar_entrada_productos();
            }

            BigDecimal sumCostoBD = BigDecimal.ZERO;

            if (this.lstEntradaProducto != null) {
                for (EntradaProducto ep : this.lstEntradaProducto) {
                    if (ep != null && ep.getCantidad() != null) {
                        BigDecimal costo = BigDecimal.valueOf(ep.getCostoProducto());
                        BigDecimal subtotalItem = costo.multiply(ep.getCantidad());
                        sumCostoBD = sumCostoBD.add(subtotalItem);
                    }
                }
            }

            sumCostoBD = sumCostoBD.setScale(2, java.math.RoundingMode.HALF_UP);

            double subtotalEntradaVal = (this.entrada != null && this.entrada.getMontoSubtotal() != null)
                    ? this.entrada.getMontoSubtotal()
                    : 0.0;

            BigDecimal subtotalEntradaBD = BigDecimal.valueOf(subtotalEntradaVal)
                    .setScale(2, java.math.RoundingMode.HALF_UP);

            return sumCostoBD.compareTo(subtotalEntradaBD) == 0;

        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error al validar monto correcto: " + ex.getMessage(), ex);
            return false;
        }
    }

    public void uploadFactura(FileUploadEvent event) {
        PrimeFaces current = PrimeFaces.current();
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();

        try {
            this.facturaImg = event.getFile();
            if (this.facturaImg != null) {
                byte[] bytesBinarios = event.getFile().getContent();
                // Validar por contenido (no por el MIME que declara el cliente) y limitar tamaño
                String tipoReal = MyUtil.detectarTipo(bytesBinarios);
                boolean permitido = "application/pdf".equals(tipoReal) || "image/jpeg".equals(tipoReal) || "image/png".equals(tipoReal);
                if (!permitido || bytesBinarios.length > 10 * 1024 * 1024) {
                    this.facturaImg = null;
                    FacesUtil.addErrorMessage(null, "Archivo no permitido. Solo PDF, JPG o PNG de hasta 10 MB.", "");
                    return;
                }
                this.entrada.setImgFactura(bytesBinarios);
                this.entrada.setMimetype(tipoReal);

                FacesUtil.addSuccessMessage(null, this.facturaImg.getFileName() + " " + bundle.getString("archivo_cargado"), "");

                if (MyUtil.validarTipoArchivoSoloImagen(this.facturaImg)) {
                    TaskResizeImages tri = new TaskResizeImages();
                    tri.TaskResizeImagesNoDb(ec, this.producto);
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, null, ex);
        }
        current.executeScript("PF('popfactura').hide();");
        current.executeScript("PF('popentrada').show();");
    }

    public void mostrarFactura() {
        mostrarFactura(this.entrada);
    }

    public void mostrarFactura(Entrada ent) {
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            String fileName = "";

            byte[] bytesBinarios = ent.getImgFactura();

            if (bytesBinarios != null) {
                MimeTypes allTypes = MimeTypes.getDefaultMimeTypes();
                MimeType ext = allTypes.forName(ent.getMimetype());
                path = path.concat("/tmp/");

                String name = "temp".concat(String.valueOf(ent.getIdEntrada())).concat(ext.getExtension());
                fileName = path.concat(name);

                try (OutputStream stream = new FileOutputStream(fileName)) {
                    stream.write(bytesBinarios);
                }

                this.tmpFile = name;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void enviarAlAlmacen() {
        try {
            if (!monto_correcto()) {
                FacesUtil.addErrorMessage(null, this.bundle.getString("monto_incorrecto"), "");
                return;
            }

            if (this.lstEntradaProducto.isEmpty()) {
                cargar_entrada_productos();
            }

            if (this.entrada.getMigrado()) {
                FacesUtil.addErrorMessage(null, "Esta entrada ya fue enviada al almacén", "");
                return;
            }

            if (!this.lstEntradaProducto.isEmpty()) {
                // Una sola transacción: la existencia y la marca "migrada" se guardan juntas o no se guarda nada
                uTx.begin();
                this.inventarioService.ingresarPorEntrada(this.entrada, this.lstEntradaProducto, this.usuario);
                this.entrada.setMigrado(true);
                this.em.merge(this.entrada);
                this.em.flush();
                uTx.commit();
            }

            PrimeFaces.current().executeScript("PF('popentrada').hide();");
            FacesUtil.addSuccessMessage(null, bundle.getString("info_migrada"), "");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, null, ee);
            FacesUtil.addErrorMessage(null, "No se pudo enviar la entrada al almacén. No se modificó la existencia.", "");
        }
    }

    public void borrar_archivo_temporal() {
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat("tmp/").concat(this.tmpFile);
            File file = new File(path);
            file.delete();
        } catch (Exception ee) {
        }
    }

    public TipoEntrada buscar_tipo_entrada(String nombre) {
        return tipoEntradaBean.buscarTipoEntrada(nombre, empresa);
    }

    public void nuevo_abono() {
        this.entradaAbono = new EntradaAbono();
        this.entradaAbono.setIdEntrada(this.entrada);
        this.entradaAbono.setIdUsuario(this.usuario);
        PrimeFaces.current().executeScript("PF('popabono').show();");
    }

    public void guardar_abono() {
        try {
            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("es", "MX"));
            String saldoFormateado = formatter.format(getTotalRestante());
            uTx.begin();
            this.em.merge(this.entradaAbono);
            this.em.flush();
            uTx.commit();
            cargar_abonos();
            FacesUtil.addSuccessMessage(null, bundleLabel.getString("restante") + ": " + saldoFormateado, bundleLabel.getString("abono"));
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_satisfactorio"), "");
            PrimeFaces.current().executeScript("PF('popabono').hide();");
        } catch (Exception ee) {

        }
    }

    public Double getTotalAbonado() {
        if (this.lstEntradaAbono == null) {
            return 0.0;
        }
        return this.lstEntradaAbono.stream()
                .mapToDouble(abono -> abono.getMonto())
                .sum();
    }

    public Double getTotalRestante() {
        if (this.entrada.getMontoTotal() == null) {
            return 0.0;
        }

        if (this.lstEntradaAbono == null) {
            return this.entrada.getMontoTotal();
        }

        return (this.entrada.getMontoTotal() - this.lstEntradaAbono.stream()
                .mapToDouble(abono -> abono.getMonto())
                .sum());
    }
}