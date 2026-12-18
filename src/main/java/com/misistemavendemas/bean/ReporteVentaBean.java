/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.datamodel.VentaProductoLazyDataModel;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.entities.VentaProducto;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import javax.sql.DataSource;
import com.misistemavendemas.entities.Gasto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Venta;
import java.util.Calendar;
import org.primefaces.PrimeFaces;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.component.export.ExcelOptions;
import org.primefaces.model.LazyDataModel;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("reporteVentaBean")
public class ReporteVentaBean implements Serializable {
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource(mappedName = "jdbc/amx")
    DataSource datasource;
    @Inject
    private TiendaBean tiendaBean;
    ResourceBundle bundleMessage;
    ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(ReporteVentaBean.class.getCanonicalName());
    private Query query = null;
    private Empresa empresa;
    private Usuario usuario;
    private Tienda tienda;
    private LazyDataModel<VentaProducto> lstReporteVenta;
    private List<VentaProducto> lstFiltroReporteVenta;
    private List<Gasto> lstReporteGasto;
    private List<Gasto> lstFiltroReporteGasto;
    private List<Tienda> lstTiendas;
    private double repSumTotalVenta;
    private double repSumTotalVentaCalculado;    
    private double repSumSutotalVenta;
    private double repSumEfectivo;
    private double repSumOtrosPagos;
    private double repSumMonto;
    private double repSumTotalGasto;
    private int sumCantidad;
    private int idVenta;
    private List<Date> lstRango;
    private Date fechaActual;
    private DataTable reporteVentasDt = new DataTable();
    private ExcelOptions excelOptions;

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }

    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }
    
    public double getRepSumTotalVentaCalculado() {
        return repSumTotalVentaCalculado;
    }

    public void setRepSumTotalVentaCalculado(double repSumTotalVentaCalculado) {
        this.repSumTotalVentaCalculado = repSumTotalVentaCalculado;
    }

    public double getRepSumTotalGasto() {
        return repSumTotalGasto;
    }

    public void setRepSumTotalGasto(double repSumTotalGasto) {
        this.repSumTotalGasto = repSumTotalGasto;
    }

    public List<Gasto> getLstReporteGasto() {
        return lstReporteGasto;
    }

    public void setLstReporteGasto(List<Gasto> lstReporteGasto) {
        this.lstReporteGasto = lstReporteGasto;
    }

    public List<Gasto> getLstFiltroReporteGasto() {
        return lstFiltroReporteGasto;
    }

    public void setLstFiltroReporteGasto(List<Gasto> lstFiltroReporteGasto) {
        this.lstFiltroReporteGasto = lstFiltroReporteGasto;
    }

    public double getRepSumEfectivo() {
        return repSumEfectivo;
    }

    public void setRepSumEfectivo(double repSumEfectivo) {
        this.repSumEfectivo = repSumEfectivo;
    }

    public double getRepSumOtrosPagos() {
        return repSumOtrosPagos;
    }

    public void setRepSumOtrosPagos(double repSumOtrosPagos) {
        this.repSumOtrosPagos = repSumOtrosPagos;
    }

    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
    }

    public List<Tienda> getLstTiendas() {
        return lstTiendas;
    }

    public void setLstTiendas(List<Tienda> lstTiendas) {
        this.lstTiendas = lstTiendas;
    }

    public int getIdVenta() {
        return idVenta;
    }

    public void setIdVenta(int idVenta) {
        this.idVenta = idVenta;
    }
    
    public ExcelOptions getExcelOptions() {
        return excelOptions;
    }    

    public ReporteVentaBean(int idVenta) {
        this.idVenta = idVenta;
    }

    public int getSumCantidad() {
        return sumCantidad;
    }

    public void setSumCantidad(int sumCantidad) {
        this.sumCantidad = sumCantidad;
    }
    
    public List<VentaProducto> getLstFiltroReporteVenta() {
        return lstFiltroReporteVenta;
    }

    public void setLstFiltroReporteVenta(List<VentaProducto> lstFiltroReporteVenta) {
        this.lstFiltroReporteVenta = lstFiltroReporteVenta;
    }

    public DataTable getReporteVentasDt() {
        return reporteVentasDt;
    }

    public void setReporteVentasDt(DataTable reporteVentasDt) {
        this.reporteVentasDt = reporteVentasDt;
    }
    
    public double getRepSumSutotalVenta() {
        return repSumSutotalVenta;
    }

    public void setRepSumSutotalVenta(double repSumSutotalVenta) {
        this.repSumSutotalVenta = repSumSutotalVenta;
    }

    public double getRepSumMonto() {
        return repSumMonto;
    }

    public void setRepSumMonto(double repSumMonto) {
        this.repSumMonto = repSumMonto;
    }

    public double getRepSumTotalVenta() {
        return repSumTotalVenta;
    }

    public void setRepSumTotalVenta(double repSumTotalVenta) {
        this.repSumTotalVenta = repSumTotalVenta;
    }

    public LazyDataModel<VentaProducto> getLstReporteVenta() {
        return lstReporteVenta;
    }

    public void setLstReporteVenta(LazyDataModel<VentaProducto> lstReporteVenta) {
        this.lstReporteVenta = lstReporteVenta;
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

    public ReporteVentaBean() {
        this.fechaActual = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(this.fechaActual);
        //cal.add(Calendar.DAY_OF_MONTH, -1);
        this.lstRango = new ArrayList<Date>();
        this.lstRango.add(cal.getTime());
        this.lstRango.add(fechaActual);
        this.lstFiltroReporteVenta = new ArrayList<>();
        this.lstReporteVenta = new VentaProductoLazyDataModel(em, empresa, tienda, lstRango);
        this.lstReporteGasto = new ArrayList<>();
        this.lstFiltroReporteGasto = new ArrayList<>();
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();  
            } 

            /** Opciones para exportar a excel **/
            excelOptions = new ExcelOptions();
            excelOptions.setFacetBgColor("#1E90FF");
            excelOptions.setFacetFontSize("10");
            excelOptions.setFacetFontColor("#ffffff");
            excelOptions.setFacetFontStyle("BOLD");
            excelOptions.setCellFontColor("#000000");
            excelOptions.setCellFontSize("8");
            
            this.lstTiendas = new ArrayList<>();
            this.lstTiendas =  this.tiendaBean.cargarTiendass();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void consultar_ventas() {
        try {
            this.idVenta = 0;
            PrimeFaces pf = PrimeFaces.current();
            pf.executeScript("PF('reporteTable').clearFilters();");
            this.lstReporteVenta = new VentaProductoLazyDataModel(em, empresa, tienda, lstRango);
            pf.executeScript("updateFooter();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void consultar_gastos(){
        try{
            this.idVenta = 0;
            PrimeFaces.current().executeScript("PF('reporteGastoTable').clearFilters();");
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(this.lstRango.get(0)).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(this.lstRango.get(1)).concat(" ").concat("23:59"));
            this.query = this.em.createQuery("SELECT g FROM Gasto g WHERE g.idEmpresa = :idEmpresa "
                    + "AND (:idTienda IS NULL OR g.idCaja.idTienda = :idTienda) "
                    + "AND g.fechaMovimiento BETWEEN :fecha1 AND :fecha2 "
                    + "ORDER BY g.fechaMovimiento", Gasto.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.query.setParameter("fecha1", fecha1);
            this.query.setParameter("fecha2", fecha2);
            this.query.setParameter("idTienda", this.tienda);
            this.lstReporteGasto = this.query.getResultList();
            PrimeFaces.current().executeScript("updateFooterGasto();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void reporteCalcularTotales() {
        try {
            int idV = 0;
            repSumMonto = 0;
            sumCantidad = 0;
            repSumSutotalVenta = 0;
            repSumTotalVenta = 0;
            repSumOtrosPagos = 0;
            repSumEfectivo = 0;
            repSumTotalVentaCalculado = 0;

            Iterable<VentaProducto> coleccionVentas = (this.lstFiltroReporteVenta != null && !this.lstFiltroReporteVenta.isEmpty())
                    ? this.lstFiltroReporteVenta
                    : this.lstReporteVenta;

            if (coleccionVentas != null) {
                for (VentaProducto vp : coleccionVentas) {
                    if (vp == null) continue;

                    double cantVal = (vp.getCantidad() != null) ? vp.getCantidad().doubleValue() : 0.0;
                    int cantInt = (vp.getCantidad() != null) ? vp.getCantidad().intValue() : 0;

                    repSumMonto += (cantVal * vp.getCostoProducto());
                    sumCantidad += cantInt;

                    if (vp.getIdVenta() != null && vp.getIdVenta().getIdVenta() != idV) {
                        repSumSutotalVenta += vp.getIdVenta().getSubTotal();
                        repSumTotalVenta += vp.getIdVenta().getTotal();
                        idV = vp.getIdVenta().getIdVenta();

                        double om = vp.getIdVenta().getOtroMonto() == null ? 0d : vp.getIdVenta().getOtroMonto();
                        double me = vp.getIdVenta().getMontoEfectivo() == null ? 0d : vp.getIdVenta().getMontoEfectivo();

                        if (om == 0 && me > 0) {
                            repSumEfectivo += vp.getIdVenta().getTotal();
                        } else if (om > 0 && me > 0) {
                            repSumEfectivo += vp.getIdVenta().getMontoEfectivo();
                            repSumOtrosPagos += vp.getIdVenta().getOtroMonto();
                        } else {
                            repSumOtrosPagos += vp.getIdVenta().getOtroMonto();
                        }
                    }

                    if (vp.getOferta()) {
                        this.repSumTotalVentaCalculado += Math.round(vp.getCostoProducto() * cantVal);
                    } else if (!vp.getOferta() && vp.getIdVenta() != null && vp.getIdVenta().getAplicaDescuento()) {
                        if (vp.getIdVenta().getIdTipoDescuento() != null) {
                            if (vp.getIdVenta().getIdTipoDescuento().getSimbolo().equals("$")) {
                                Object resQuery = this.em.createNativeQuery("SELECT SUM(vp.cantidad) FROM VentaProducto vp "
                                        + "WHERE vp.idVenta = ? AND vp.baja = 0")
                                        .setParameter("1", vp.getIdVenta().getIdVenta()).getSingleResult();

                                double totProdsVal = 1.0;
                                if (resQuery instanceof Number) {
                                    totProdsVal = ((Number) resQuery).doubleValue();
                                }

                                double monto_dcto = Math.round(vp.getIdVenta().getMontoDescuento() / (totProdsVal > 0 ? totProdsVal : 1.0));
                                double costo_prod = (vp.getCostoProducto() - monto_dcto);
                                this.repSumTotalVentaCalculado += Math.round(costo_prod * cantVal);
                            } else {
                                double descuento = vp.getIdVenta().getMontoDescuento();
                                double precioprod = vp.getCostoProducto();
                                double calc_desc = (precioprod - (precioprod * (descuento / 100)));
                                this.repSumTotalVentaCalculado += Math.round(calc_desc * cantVal);
                            }
                        }
                    } else {
                        this.repSumTotalVentaCalculado += Math.round(vp.getCostoProducto() * cantVal);
                    }
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public boolean mostrarRepetido(VentaProducto vp){
        if(vp.getIdVenta().getIdVenta().equals(this.idVenta)){
            return false;
        }else{
            this.idVenta = vp.getIdVenta().getIdVenta();
            return true;
        }
    }
    
    public double montoEnEfectivo(Venta v) {
        double montoAgregado = 0d;
        if (this.idVenta != v.getIdVenta()) {
            double om = v.getOtroMonto() == null ? 0d : v.getOtroMonto();
            double me = v.getMontoEfectivo() == null ? 0d : v.getMontoEfectivo();

            if (om == 0 && me > 0) {
                montoAgregado = v.getTotal();
            } else if (om > 0 && me > 0) {
                montoAgregado = v.getMontoEfectivo();
            }
            this.idVenta = v.getIdVenta();
        }
        return montoAgregado;
    }
    
    public boolean isMontoEnEfectivo(Venta v) {
        boolean mostrar = false;
        if (this.idVenta != v.getIdVenta()) {
            mostrar = true;
            this.idVenta = v.getIdVenta();
        }
        return mostrar;
    }
    
    public double calcularVentaTotal(VentaProducto vp) {
        double calcTotal = 0d;
        try {
            if (vp == null) return 0d;

            double cantVal = (vp.getCantidad() != null) ? vp.getCantidad().doubleValue() : 0.0;

            if (vp.getOferta()) {
                calcTotal = vp.getCostoProducto() * cantVal;
            } else if (!vp.getOferta() && vp.getIdVenta() != null && vp.getIdVenta().getAplicaDescuento()) {
                if (vp.getIdVenta().getIdTipoDescuento() != null) {
                    if (vp.getIdVenta().getIdTipoDescuento().getSimbolo().equals("$")) {
                        Object resQuery = this.em.createNativeQuery("SELECT SUM(vp.cantidad) FROM VentaProducto vp "
                                + "WHERE vp.idVenta = ? AND vp.baja = 0")
                                .setParameter("1", vp.getIdVenta().getIdVenta()).getSingleResult();

                        double totProdsVal = 1.0;
                        if (resQuery instanceof Number) {
                            totProdsVal = ((Number) resQuery).doubleValue();
                        }

                        double monto_dcto = Math.round(vp.getIdVenta().getMontoDescuento() / (totProdsVal > 0 ? totProdsVal : 1.0));
                        double costo_prod = Math.round(vp.getCostoProducto() - monto_dcto);
                        calcTotal = costo_prod * cantVal;
                    } else {
                        double descuento = vp.getIdVenta().getMontoDescuento();
                        double precioprod = vp.getCostoProducto();
                        double calc_desc = Math.round(precioprod - (precioprod * (descuento / 100)));
                        calcTotal = calc_desc * cantVal;
                    }
                }
            } else {
                calcTotal = vp.getCostoProducto() * cantVal;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
        return Math.round(calcTotal);
    }
    
    public void reporteCalcularTotalesGasto() {
        try {
            repSumTotalGasto = 0;
            if (this.lstFiltroReporteGasto != null && !this.lstFiltroReporteGasto.isEmpty()) {
                for (Gasto vp : this.lstFiltroReporteGasto) {
                    repSumTotalGasto += vp.getMonto();
                }
            } else {
                for (Gasto vp : this.lstReporteGasto) {
                    repSumTotalGasto += vp.getMonto();
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
}