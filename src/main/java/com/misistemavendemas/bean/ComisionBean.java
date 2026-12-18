package com.misistemavendemas.bean;

import com.misistemavendemas.clases.Comision;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.MyUtil;
import java.io.Serializable;
import java.math.BigDecimal;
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

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("comisionBean")
public class ComisionBean implements Serializable{
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject private ConfiguracionBean configuracionBean;
    ResourceBundle bundleMessage;
    ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(ComisionBean.class.getCanonicalName());
    private Query query = null;
    private Empresa empresa;
    private Usuario usuario;
    private Tienda tienda;
    private List<Date> lstRango;
    private Date fechaLimite;
    private boolean incluirOfertas;
    private boolean mostrarVentas;
    private double comisionXpar;
    List<Comision> lstComision = new ArrayList<>();

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }
    
    public List<Comision> getLstComision() {
        return lstComision;
    }

    public void setLstComision(List<Comision> lstComision) {
        this.lstComision = lstComision;
    }
    
    public double getComisionXpar() {
        return comisionXpar;
    }

    public void setComisionXpar(double comisionXpar) {
        this.comisionXpar = comisionXpar;
    }

    public boolean isMostrarVentas() {
        return mostrarVentas;
    }

    public void setMostrarVentas(boolean mostrarVentas) {
        this.mostrarVentas = mostrarVentas;
    }

    public boolean isIncluirOfertas() {
        return incluirOfertas;
    }

    public void setIncluirOfertas(boolean incluirOfertas) {
        this.incluirOfertas = incluirOfertas;
    }

    public Date getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(Date fechaLimite) {
        this.fechaLimite = fechaLimite;
    }
    
    public ComisionBean() {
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
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.usuario = usuario;
                this.empresa = usuario.getIdEmpresa();
                this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
                this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            }
            
            this.fechaLimite = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaLimite);
            cal.add(Calendar.DAY_OF_MONTH, -7);
            this.lstRango = new ArrayList<Date>();
            this.lstRango.add(cal.getTime());
            this.lstRango.add(fechaLimite);
            this.comisionXpar = 0;
            
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargar_comisiones(){
        try{
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(this.lstRango.get(0)).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(this.lstRango.get(1)).concat(" ").concat("23:59"));
            String sqlNative = "SELECT CONCAT(p.primerApellido,' ',p.segundoApellido,' ', p.nombre) as 'empleado', "
                    + "SUM(vp.cantidad) as 'cantidad', SUM(v.total) as 'total' " +
                                "FROM VentaProducto vp " +
                                "INNER JOIN Venta v ON vp.idVenta = v.idVenta " +
                                "INNER JOIN EmpleadoTienda et on et.idEmpleadoTienda = vp.idEmpleadoTienda " +
                                "INNER JOIN Empleado e ON e.idEmpleado = et.idEmpleado " +
                                "INNER JOIN Persona p ON p.idPersona = e.idPersona " +
                                "WHERE vp.baja = 0 AND v.baja = 0 " +
                                "AND v.idTienda = ? AND v.fechaVenta BETWEEN ? AND ? " +
                                "";
            
            if(!this.incluirOfertas){
                sqlNative = sqlNative.concat("AND vp.oferta = 0 ");
            }
            sqlNative = sqlNative.concat("GROUP BY vp.idEmpleadoTienda");
            
            this.query = this.em.createNativeQuery(sqlNative);
            this.query.setParameter(1, tienda.getIdTienda());
            this.query.setParameter(2, fecha1);
            this.query.setParameter(3, fecha2);
            
            this.lstComision = new ArrayList<>();
            List<Object[]> lstRows = new ArrayList<>();
            lstRows = this.query.getResultList();
            
            for(Object[] row : lstRows){
                Comision com = new Comision();
                com.setVendedor(String.valueOf(row[0]));
                com.setCantidad(Integer.valueOf(((BigDecimal)row[1]).intValue()));
                com.setTotal((double) row[2]);
                lstComision.add(com);
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
}