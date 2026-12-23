package com.misistemavendemas.bean;

import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.CajaCorte;
import com.misistemavendemas.entities.Cliente;
import com.misistemavendemas.entities.Cotizacion;
import com.misistemavendemas.entities.CotizacionDetalle;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.EstatusCotizacion;
import com.misistemavendemas.entities.ProductoPrecio;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.UnidadMedida;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaProducto;
import com.misistemavendemas.entities.VentaPromocion;
import com.misistemavendemas.services.PromocionService;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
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
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;

import org.primefaces.PrimeFaces;

@ViewScoped
@Named("cotizacionBean")
public class CotizacionBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(CotizacionBean.class.getCanonicalName());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    @Resource
    private UserTransaction uTx;

    @Inject
    private ConfiguracionBean configuracionBean;
    @Inject
    private PromocionService promocionService;

    private ResourceBundle bundle;
    private Query query = null;

    private Empresa empresa;
    private Usuario usuario;
    private Tienda tienda;
    
    private String tmpFile;
    private String title;

    private Cotizacion cotizacion;
    private Cotizacion cotizacionSel;
    private CotizacionDetalle detalleTmp;

    private List<Cotizacion> lstCotizaciones;
    private List<CotizacionDetalle> lstDetalle;
    private List<Cliente> lstClientes;
    private List<AlmacenProducto> lstAlmacenProducto;
    private double valorDescuentoPromocion;
    private List<VentaPromocion> lstCotizacionPromocion;

    private String filtroBusqueda;
    
    // Getters y Setters
    public List<VentaPromocion> getLstCotizacionPromocion() {
        return lstCotizacionPromocion;
    }

    public void setLstCotizacionPromocion(List<VentaPromocion> lstCotizacionPromocion) {    
        this.lstCotizacionPromocion = lstCotizacionPromocion;
    }

    public Cotizacion getCotizacion() {
        return cotizacion;
    }

    public void setCotizacion(Cotizacion cotizacion) {
        this.cotizacion = cotizacion;
    }

    public String getTmpFile() {
        return tmpFile;
    }

    public void setTmpFile(String tmpFile) {
        this.tmpFile = tmpFile;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Cotizacion getCotizacionSel() {
        return cotizacionSel;
    }

    public void setCotizacionSel(Cotizacion cotizacionSel) {
        this.cotizacionSel = cotizacionSel;
    }

    public CotizacionDetalle getDetalleTmp() {
        return detalleTmp;
    }

    public void setDetalleTmp(CotizacionDetalle detalleTmp) {
        this.detalleTmp = detalleTmp;
    }

    public List<Cotizacion> getLstCotizaciones() {
        return lstCotizaciones;
    }

    public void setLstCotizaciones(List<Cotizacion> lstCotizaciones) {
        this.lstCotizaciones = lstCotizaciones;
    }

    public List<CotizacionDetalle> getLstDetalle() {
        return lstDetalle;
    }

    public void setLstDetalle(List<CotizacionDetalle> lstDetalle) {
        this.lstDetalle = lstDetalle;
    }

    public List<Cliente> getLstClientes() {
        return lstClientes;
    }

    public void setLstClientes(List<Cliente> lstClientes) {
        this.lstClientes = lstClientes;
    }

    public List<AlmacenProducto> getLstAlmacenProducto() {
        return lstAlmacenProducto;
    }

    public void setLstAlmacenProducto(List<AlmacenProducto> lstAlmacenProducto) {
        this.lstAlmacenProducto = lstAlmacenProducto;
    }

    public String getFiltroBusqueda() {
        return filtroBusqueda;
    }

    public void setFiltroBusqueda(String filtroBusqueda) {
        this.filtroBusqueda = filtroBusqueda;
    }

    public CotizacionBean() {
        this.cotizacion = new Cotizacion();
        this.detalleTmp = new CotizacionDetalle();
        this.lstCotizaciones = new ArrayList<>();
        this.lstDetalle = new ArrayList<>();
    }

    @PostConstruct
    void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());

            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            if (this.usuario != null) {
                this.empresa = this.usuario.getIdEmpresa();
                Query query = this.em.createQuery("SELECT e FROM EmpleadoTienda e WHERE e.idEmpleado = :empleado", EmpleadoTienda.class)
                        .setParameter("empleado", this.usuario.getIdEmpleado());
                if(!query.getResultList().isEmpty()){
                    this.tienda = ((EmpleadoTienda) query.getResultList().get(0)).getIdTienda();
                }
            }

            buscarCotizaciones();
            cargarCatalogos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void buscarCotizaciones() {
        try {
            StringBuilder jpql = new StringBuilder("SELECT c FROM Cotizacion c WHERE c.baja = false ");
            if (this.empresa != null) {
                jpql.append("AND c.idUsuario.idEmpresa = :empresa ");
            }
            if (this.filtroBusqueda != null && !this.filtroBusqueda.trim().isEmpty()) {
                jpql.append("AND (LOWER(c.descripcion) LIKE :filtro OR LOWER(c.idCliente.idPersona.nombre) LIKE :filtro) ");
            }
            jpql.append("ORDER BY c.anio DESC, c.consecutivo DESC");

            this.query = this.em.createQuery(jpql.toString(), Cotizacion.class);
            if (this.empresa != null) {
                this.query.setParameter("empresa", this.empresa);
            }
            if (this.filtroBusqueda != null && !this.filtroBusqueda.trim().isEmpty()) {
                this.query.setParameter("filtro", "%" + this.filtroBusqueda.trim().toLowerCase() + "%");
            }

            this.lstCotizaciones = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    /**
     * Carga catálogo de Clientes y AlmacenProducto disponible en la empresa
     */
    private void cargarCatalogos() {
        try {
            this.query = this.em.createQuery("SELECT c FROM Cliente c WHERE c.baja = false AND c.idEmpresa = :empresa ORDER BY c.idPersona.nombre", Cliente.class);
            this.query.setParameter("empresa", this.empresa);
            this.lstClientes = this.query.getResultList();

            this.query = this.em.createQuery(
                    "SELECT ap FROM AlmacenProducto ap "
                    + "JOIN FETCH ap.idProductoColorTipoMaterial pctm "
                    + "JOIN FETCH pctm.idProducto prod "
                    + "LEFT JOIN FETCH prod.idMarca "
                    + "LEFT JOIN FETCH pctm.idColor "
                    + "LEFT JOIN FETCH ap.idTalla t "
                    + "WHERE ap.baja = false AND pctm.baja = false AND prod.baja = false AND prod.idEmpresa = :empresa "
                    + "ORDER BY prod.clave, t.mex",
                    AlmacenProducto.class);
            this.query.setParameter("empresa", this.empresa);
            this.lstAlmacenProducto = this.query.getResultList();

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void nuevaCotizacion() {
        this.cotizacion = new Cotizacion();
        this.cotizacion.setIdUsuario(this.usuario);
        this.cotizacion.setIdTienda(this.tienda);
        this.cotizacion.setFechaCotizacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
        this.cotizacion.setIdEstatusCotizacion(new EstatusCotizacion(1));
        this.cotizacion.setBaja(Boolean.FALSE);

        this.lstDetalle = new ArrayList<>();
        resetDetalleTmp();
    }

    private void resetDetalleTmp() {
        this.detalleTmp = new CotizacionDetalle();
        this.detalleTmp.setCantidad(BigDecimal.ONE);
        this.detalleTmp.setPrecioUnitario(0.0);
        this.detalleTmp.setSubtotal(0.0);
        this.detalleTmp.setBaja(Boolean.FALSE);
    }

    /**
     * Al seleccionar AlmacenProducto, obtiene su idProductoColorTipoMaterial y
     * consulta el precio
     */
    public void alSeleccionarAlmacenProducto() {
        if (this.detalleTmp != null && this.detalleTmp.getIdAlmacenProducto() != null) {
            AlmacenProducto ap = this.detalleTmp.getIdAlmacenProducto();
            this.detalleTmp.setIdProductoColorTipoMaterial(ap.getIdProductoColorTipoMaterial());

            try {
                this.query = this.em.createQuery(
                        "SELECT pp FROM ProductoPrecio pp WHERE pp.baja = false AND pp.idProducto = :prod ORDER BY pp.idProductoPrecio DESC",
                        ProductoPrecio.class);
                this.query.setParameter("prod", ap.getIdProductoColorTipoMaterial().getIdProducto());
                this.query.setMaxResults(1);

                List<ProductoPrecio> precios = this.query.getResultList();
                if (!precios.isEmpty()) {
                    ProductoPrecio pp = precios.get(0);
                    double precio = (pp.getEnOferta() != null && pp.getEnOferta() && pp.getPrecioOferta() != null && pp.getPrecioOferta() > 0)
                            ? pp.getPrecioOferta()
                            : (pp.getPrecioRegular() != null ? pp.getPrecioRegular() : 0.0);

                    this.detalleTmp.setPrecioUnitario(precio);
                }
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Error consultando precio de producto", e);
            }
        }
        calcularSubtotalDetalle();
    }

    public void calcularSubtotalDetalle() {
        if (this.detalleTmp != null) {
            BigDecimal precio = BigDecimal.valueOf(this.detalleTmp.getPrecioUnitario());
            BigDecimal cantidad = (this.detalleTmp.getCantidad() != null) ? this.detalleTmp.getCantidad() : BigDecimal.ZERO;

            // Multiplicación precisa con BigDecimal
            BigDecimal subtotal = precio.multiply(cantidad);
            this.detalleTmp.setSubtotal(subtotal.doubleValue());
        }
    }

    public void agregarPartida() {
        if (this.detalleTmp.getIdAlmacenProducto() == null && this.detalleTmp.getIdProductoColorTipoMaterial() == null && this.detalleTmp.getPrecioUnitario() <= 0) {
            FacesUtil.addWarningMessage(null, "Debe seleccionar un producto o ingresar un precio válido.", "");
            return;
        }

        if (this.detalleTmp.getCantidad() == null) {
            this.detalleTmp.setCantidad(BigDecimal.ONE);
        }

        if (this.detalleTmp.getIdAlmacenProducto() != null) {
            double existenciaActual = this.detalleTmp.getIdAlmacenProducto().getExistencia() != null ? this.detalleTmp.getIdAlmacenProducto().getExistencia().doubleValue() : 0.0;
            
            // Convertir la existencia actual a BigDecimal para realizar una comparación segura
            BigDecimal stockDisponible = BigDecimal.valueOf(existenciaActual);
            BigDecimal cantidadIngresada = this.detalleTmp.getCantidad() != null ? this.detalleTmp.getCantidad() : BigDecimal.ZERO;

            // compareTo() > 0 significa que cantidadIngresada es mayor que stockDisponible
            if (cantidadIngresada.compareTo(stockDisponible) > 0) {
                FacesUtil.addWarningMessage(null, "Atención: La cantidad a cotizar (" + cantidadIngresada + ") supera el stock disponible en almacén (" + (int) existenciaActual + ").", "");
            }
        }

        calcularSubtotalDetalle();
        this.lstDetalle.add(this.detalleTmp);        
        // Se ejecutan y aplican las reglas de promoción vigentes automáticamente
        aplicarPromocionesCotizacion();        
        resetDetalleTmp();
    }

    public void eliminarPartida(CotizacionDetalle det) {
        this.lstDetalle.remove(det);
        recalcularTotalesGenerales();
    }

    private void recalcularTotalesGenerales() {
        double subtotal = 0.0;
        for (CotizacionDetalle det : this.lstDetalle) {
            subtotal += det.getSubtotal();
        }
        double iva = subtotal * 0.16;
        double total = subtotal + iva;

        this.cotizacion.setSubTotal(subtotal);
        this.cotizacion.setMontoIva(iva);
        if(this.cotizacion.getIncluirIva()){
            this.cotizacion.setPorcentajeIva(16);
        }else{
            this.cotizacion.setPorcentajeIva(0);
        }
        
        this.cotizacion.setTotal(total);
    }

    public void guardarCotizacion() {
        try {
            if (this.lstDetalle == null || this.lstDetalle.isEmpty()) {
                FacesUtil.addWarningMessage(null, "Debe agregar al menos una partida a la cotización.", "");
                return;
            }

            uTx.begin();

            boolean esNueva = (this.cotizacion.getIdCotizacion() == null);

            if (esNueva) {
                Calendar cal = Calendar.getInstance();
                int anioActual = cal.get(Calendar.YEAR);
                this.cotizacion.setAnio(anioActual);
                cal.add(Calendar.DAY_OF_MONTH, 15);
                this.cotizacion.setFechaVencimiento(cal.getTime());

                this.query = this.em.createQuery("SELECT COALESCE(MAX(c.consecutivo), 0) + 1 FROM Cotizacion c WHERE c.anio = :anio AND c.idTienda = :tienda");
                this.query.setParameter("anio", anioActual)
                        .setParameter("tienda", this.tienda);
                Number maxConsecutivo = (Number) this.query.getSingleResult();
                Integer siguienteConsecutivo = maxConsecutivo != null ? maxConsecutivo.intValue() : 1;
                this.cotizacion.setConsecutivo(siguienteConsecutivo);

                this.em.persist(this.cotizacion);
            } else {
                // Actualizar cabecera de cotización existente
                this.em.merge(this.cotizacion);
                
                // Marcar como baja lógica los detalles anteriores para reemplazarlos o actualizarlos limpiamente
                this.em.createQuery("UPDATE CotizacionDetalle cd SET cd.baja = true WHERE cd.idCotizacion = :cot")
                       .setParameter("cot", this.cotizacion)
                       .executeUpdate();
            }
            
            this.em.flush();

            // Guardar o reinsertar las partidas del detalle
            for (CotizacionDetalle det : this.lstDetalle) {
                det.setIdCotizacion(this.cotizacion);
                det.setBaja(Boolean.FALSE);
                if (det.getIdCotizacionDetalle() == null || !esNueva) {
                    det.setIdCotizacionDetalle(null); // Forzar inserción limpia de partidas actualizadas
                    this.em.persist(det);
                } else {
                    this.em.merge(det);
                }
            }

            this.em.flush();
            uTx.commit();

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            PrimeFaces.current().executeScript("PF('popCotizacion').hide();");
            buscarCotizaciones();

        } catch (Exception ee) {
            try {
                if (uTx != null && uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, "Error al guardar/actualizar cotización", ee);
            FacesUtil.addErrorMessage(null, "Error al guardar la cotización", ee.getMessage());
        }
    }

    public void cancelarCotizacion(Cotizacion cot) {
        try {
            uTx.begin();
            cot.setIdEstatusCotizacion(new EstatusCotizacion(3));
            cot.setBaja(Boolean.TRUE);
            this.em.merge(cot);
            uTx.commit();

            buscarCotizaciones();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
        }
    }

    public void prepararConvertirAVenta(Cotizacion cot) {
        this.cotizacionSel = cot;
        PrimeFaces.current().executeScript("PF('popConvertirVenta').show();");
    }

    public void procesarVentaDesdeCotizacion() {
        try {
            if (this.cotizacionSel == null) {
                return;
            }

            uTx.begin();

            Calendar cal = Calendar.getInstance();
            int anioActual = cal.get(Calendar.YEAR);

            this.query = this.em.createQuery("SELECT cd FROM CotizacionDetalle cd WHERE cd.baja = false AND cd.idCotizacion = :cot", CotizacionDetalle.class);
            this.query.setParameter("cot", this.cotizacionSel);
            List<CotizacionDetalle> detallesCot = this.query.getResultList();

            this.query = this.em.createQuery("SELECT e FROM EmpleadoTienda e WHERE e.baja = false AND e.idEmpleado = :idEmp", EmpleadoTienda.class);
            this.query.setParameter("idEmp", this.usuario.getIdEmpleado());
            this.query.setMaxResults(1);
            EmpleadoTienda empTienda = (EmpleadoTienda) this.query.getSingleResult();

            /**
             * Buscamos el último corte de caja activo *
             */
            boolean existeCorte = false;
            CajaCorte cajaCorte = null;
             Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int year = calendar.get(Calendar.YEAR);
            try {
               
                SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
                SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                LOG.log(Level.INFO, "==> FECHA ACTUAL: " + fecha.toString() + " <==");

                Date fecha1 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("00:00"));
                //                Date fecha2 = sdf2.parse(sdf1.format(fecha).concat(" ").concat("23:59"));
                this.query = this.em.createQuery("SELECT c FROM CajaCorte c WHERE c.anio = :anio "
                        + "AND c.idCaja.idTienda = :idTienda "
                        + "AND (c.fechaInicioCorte > :fecha_inicial) AND c.corteFinalizado = false "
                        //+ "AND c.idUsuarioInicia = :idUsuario "
                        + "ORDER BY c.idCajaCorte DESC", CajaCorte.class);
                this.query.setParameter("anio", year);
                this.query.setParameter("fecha_inicial", fecha1);
                this.query.setParameter("idTienda", empTienda.getIdTienda());
                //this.query.setParameter("idUsuario", this.usuario);
                switch (this.query.getResultList().size()) {
                    case 0:
                        existeCorte = false;
                        break;
                    case 1:
                        existeCorte = true;
                        cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        break;
                    default:
                        cajaCorte = (CajaCorte) this.query.setMaxResults(1).getSingleResult();
                        existeCorte = true;
                        break;
                }
            } catch (ParseException ee) {
                LOG.log(Level.SEVERE, ee.getMessage());
            }
            /**
             * Fin busqueda corte *
             */
            if (existeCorte) {
                Venta venta = new Venta();
                venta.setIdCajaCorte(cajaCorte);
                venta.setIdTienda(empTienda.getIdTienda());
                venta.setIdCliente(this.cotizacionSel.getIdCliente());
                venta.setIdUsuario(this.usuario);
                venta.setAnio(anioActual);
                venta.setFechaVenta(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                venta.setMontoEfectivo(0d);
                venta.setSubTotal(this.cotizacionSel.getSubTotal());
                venta.setPorcentajeIva(this.cotizacionSel.getPorcentajeIva());
                venta.setTotal(this.cotizacionSel.getTotal());
                venta.setMontoVenta(this.cotizacionSel.getTotal());
                venta.setIdCotizacion(this.cotizacionSel);
                venta.setCompraFinalizada(Boolean.FALSE);
                venta.setMarcarComoApartado(Boolean.FALSE);
                venta.setBaja(Boolean.FALSE);
                
                this.query = this.em.createQuery("SELECT v FROM Venta v "
                        + "WHERE v.idTienda = :idTienda AND v.anio = :year "
                        + "AND v.idCajaCorte.idCaja = :idCaja ORDER BY v.idVenta DESC", Venta.class);
                this.query.setParameter("idCaja", cajaCorte.getIdCaja());
                this.query.setParameter("idTienda",  empTienda.getIdTienda());
                this.query.setParameter("year", year);
                
                if (this.query.getResultList().size() > 0) {
                    Venta ventaTmp = (Venta) this.query.setMaxResults(1).getSingleResult();
                    venta.setConsecutivo(ventaTmp.getConsecutivo() + 1);
                } else {
                    venta.setConsecutivo(1);
                }

                this.em.persist(venta);
                this.em.flush();

                for (CotizacionDetalle cd : detallesCot) {
                    if (cd.getIdProductoColorTipoMaterial() != null) {
                        VentaProducto vp = new VentaProducto();
                        vp.setIdVenta(venta);
                        vp.setIdEmpleadoTienda(empTienda);
                        vp.setIdAlmacenProducto(cd.getIdAlmacenProducto());
                        vp.setIdTalla(cd.getIdAlmacenProducto().getIdTalla());
                        vp.setIdProductoColorTipoMaterial(cd.getIdProductoColorTipoMaterial());
                        vp.setCantidad(cd.getCantidad());
                        vp.setCostoProducto(cd.getPrecioUnitario());
                        vp.setCostoOriginal(cd.getPrecioUnitario());
                        vp.setDescuentoPromocion(cd.getDescuentoPromocion()); // <-- Transferir descuento de promoción
                        vp.setOferta(Boolean.FALSE);
                        vp.setBaja(Boolean.FALSE);

                        this.em.persist(vp);
                    }
                }

                this.cotizacionSel.setIdEstatusCotizacion(new EstatusCotizacion(2));
                this.em.merge(this.cotizacionSel);

                uTx.commit();

                FacesUtil.addSuccessMessage(null, "Venta registrada con éxito desde la Cotización.", "");
            } else {
                FacesUtil.addErrorMessage(null, "No existe un corte activo para asignar la venta", "");
            }

            buscarCotizaciones();

        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
        }
    }

    public void imprimirCotizacion(Cotizacion cot) {
        try {
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombreReporte = "&reportUnit=/reportes/cotizacion&ID_COTIZACION=" + cot.getIdCotizacion();
            String fullUrl = host + ":" + port + "/" + url + nombreReporte;
            this.title = "COT-"+String.valueOf(cot.getAnio())+"-"+String.format("%05d",cot.getConsecutivo());
            String fileName = this.title.concat(".pdf");
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            InputStream in = new URL(fullUrl).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
            
            this.tmpFile = "/tmp/" + fileName;
            PrimeFaces.current().executeScript("PF('poppreview').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    /**
     * Formatea la existencia respetando la unidad de medida del producto
     */
    public String formatearStock(AlmacenProducto ap) {
        if (ap == null || ap.getExistencia() == null) {
            return "0";
        }

        double val = ap.getExistencia().doubleValue();

        try {
            if (ap.getIdProductoColorTipoMaterial() != null
                    && ap.getIdProductoColorTipoMaterial().getIdProducto() != null
                    && ap.getIdProductoColorTipoMaterial().getIdProducto().getIdUnidadMedida() != null) {

                UnidadMedida um = ap.getIdProductoColorTipoMaterial().getIdProducto().getIdUnidadMedida();

                // Al ser tipos primitivos (boolean e int), se evalúan directamente sin comparar contra null
                if (um.getPermiteDecimales() && um.getDecimalesMostrados() > 0) {
                    return String.format(java.util.Locale.US, "%." + um.getDecimalesMostrados() + "f", val);
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al formatear stock por unidad de medida", e);
        }

        // Por defecto para productos enteros (ej. Pares de calzado)
        return String.format("%d", (long) val);
    }
    
    public void borrar_archivo_temporal() {
        try {
            this.title = "";
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat(this.tmpFile);
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ee) {
        }
    }
    
   /**
     * Aplica las promociones vigentes a la lista de detalles de la cotización
     * utilizando el servicio centralizado PromocionService (replicando la lógica de VentaBean).
     */
    public void aplicarPromocionesCotizacion() {
        try {
            this.valorDescuentoPromocion = 0.0;
            
            // 1. Convertir temporalmente los detalles de cotización a VentaProducto para reutilizar PromocionService
            List<VentaProducto> lstVpTemp = new ArrayList<>();
            for (CotizacionDetalle det : this.lstDetalle) {
                VentaProducto vp = new VentaProducto();
                vp.setIdAlmacenProducto(det.getIdAlmacenProducto());
                vp.setIdProductoColorTipoMaterial(det.getIdProductoColorTipoMaterial());
                vp.setCantidad(det.getCantidad() != null ? det.getCantidad() : BigDecimal.ONE);
                vp.setCostoProducto(det.getPrecioUnitario());
                vp.setCostoOriginal(det.getPrecioUnitario());
                vp.setDescuentoPromocion(det.getDescuentoPromocion());
                vp.setPromocionYaAplicada(false);
                lstVpTemp.add(vp);
            }

            // 2. Invocar el servicio de promociones tal como se hace en VentaBean
            this.lstCotizacionPromocion = promocionService.aplicarPromociones(lstVpTemp, this.empresa);

            // 3. Sincronizar los resultados calculados de vuelta a cada CotizacionDetalle
            for (int i = 0; i < this.lstDetalle.size(); i++) {
                CotizacionDetalle det = this.lstDetalle.get(i);
                VentaProducto vp = lstVpTemp.get(i);
                
                det.setDescuentoPromocion(vp.getDescuentoPromocion());
                det.setIdPromocion(vp.getIdPromocion());
                
                BigDecimal cantidadBD = det.getCantidad() != null ? det.getCantidad() : BigDecimal.ZERO;
                double subtotalPartida = cantidadBD.multiply(BigDecimal.valueOf(det.getPrecioUnitario())).doubleValue();
                double descPromo = det.getDescuentoPromocion() != null ? det.getDescuentoPromocion() : 0.0;
                
                this.valorDescuentoPromocion += descPromo;
                det.setSubtotal(subtotalPartida - descPromo);
            }

            recalcularTotalesGeneralesConPromocion();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al aplicar promociones en cotización", e);
        }
    }

    private void recalcularTotalesGeneralesConPromocion() {
        double subtotal = 0.0;
        for (CotizacionDetalle det : this.lstDetalle) {
            subtotal += det.getSubtotal();
        }
        
        double porcentajeIva = (this.cotizacion.getPorcentajeIva() != null) ? this.cotizacion.getPorcentajeIva() : 16;
        double iva = Boolean.TRUE.equals(this.cotizacion.getIncluirIva()) ? (subtotal * (porcentajeIva / 100.0)) : 0.0;
        
        
        // El total refleja el subtotal menos descuentos de promoción más IVA
        double total = subtotal + iva;

        this.cotizacion.setSubTotal(subtotal);
        this.cotizacion.setMontoIva(iva);
        this.cotizacion.setMontoDescuento(this.valorDescuentoPromocion);
        this.cotizacion.setPorcentajeIva((int) porcentajeIva);
        this.cotizacion.setTotal(total);
    }
    
    /**
     * Prepara una cotización existente para su edición, cargando sus partidas
     */
    public void prepararEditarCotizacion(Cotizacion cot) {
        try {
            this.cotizacion = cot;
            
            // Cargar los detalles activos de la cotización seleccionada
            this.query = this.em.createQuery(
                    "SELECT cd FROM CotizacionDetalle cd " +
                    "JOIN FETCH cd.idAlmacenProducto ap " +
                    "JOIN FETCH ap.idProductoColorTipoMaterial pctm " +
                    "JOIN FETCH pctm.idProducto prod " +
                    "WHERE cd.baja = false AND cd.idCotizacion = :cot", 
                    CotizacionDetalle.class);
            this.query.setParameter("cot", cot);
            this.lstDetalle = this.query.getResultList();

            resetDetalleTmp();
            
            // Si la cotización ya estaba aprobada o convertida a venta, puedes decidir si permites editarla o solo verla.
            // Aquí se permite abrir el modal con la información cargada.
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al preparar la cotización para edición", e);
            FacesUtil.addErrorMessage(null, "Error al cargar la cotización para editar", e.getMessage());
        }
    }
    
    public int getDecimalesPermitidos() {
        try {
            if (this.detalleTmp != null && 
                this.detalleTmp.getIdAlmacenProducto() != null && 
                this.detalleTmp.getIdAlmacenProducto().getIdProductoColorTipoMaterial() != null &&
                this.detalleTmp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto() != null &&
                this.detalleTmp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto().getIdUnidadMedida() != null) {
                
                UnidadMedida um = this.detalleTmp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto().getIdUnidadMedida();
                
                // Se evalúa directamente um.getDecimalesMostrados() sin comparar con null al ser tipo int
                if (Boolean.TRUE.equals(um.getPermiteDecimales()) && um.getDecimalesMostrados() > 0) {
                    return um.getDecimalesMostrados();
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al obtener decimales permitidos", e);
        }
        return 2; // Por defecto entero
    }
}
