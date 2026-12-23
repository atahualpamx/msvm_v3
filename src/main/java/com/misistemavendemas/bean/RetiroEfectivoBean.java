/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.CajaCorte;
import com.misistemavendemas.entities.CajaMovimiento;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.RetiroEfectivo;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TipoMovimiento;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.util.PasswordUtil;
import java.util.Calendar;
import org.primefaces.PrimeFaces;

/**
 *
 * @author AtahualpaMx
 */
@Named(value = "retiroEfectivoBean")
@ViewScoped
public class RetiroEfectivoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(RetiroEfectivoBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
@Inject private ConfiguracionBean configuracionBean;
    private Query query;
    private RetiroEfectivo retiroEfectivo;
    private Empresa empresa;
    private Usuario usuario;
    private Tienda tienda;
    private String userName;
    private String password;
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
    private List<Caja> lstCajas;

    public EntityManager getEm() {
        return em;
    }

    public void setEm(EntityManager em) {
        this.em = em;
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
    

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public List<Caja> getLstCajas() {
        return lstCajas;
    }

    public void setLstCajas(List<Caja> lstCajas) {
        this.lstCajas = lstCajas;
    }

    public RetiroEfectivo getRetiroEfectivo() {
        return retiroEfectivo;
    }

    public void setRetiroEfectivo(RetiroEfectivo retiroEfectivo) {
        this.retiroEfectivo = retiroEfectivo;
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public RetiroEfectivoBean() {
    }

    private void cargar_catalogos() {
        try {
            this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                    + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
            this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
            this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            
            this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false "
                    + "AND c.idTienda = :idTienda AND c.idTipoCaja.nombre = :nombre "
                    + "ORDER BY c.numeroCaja", Caja.class);
            this.query.setParameter("idTienda", this.tienda);
            this.query.setParameter("nombre", "Venta");
            this.lstCajas = new ArrayList<>();
            this.lstCajas = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevo_retiroEfectivo(Caja caja) {
        try {
            PrimeFaces current = PrimeFaces.current();
            //cargar_catalogos();
            this.retiroEfectivo = new RetiroEfectivo();
            this.retiroEfectivo.setIdCaja(caja);
            this.retiroEfectivo.setIdEmpresa(this.empresa);
            this.retiroEfectivo.setFechaRetivo(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.userName = "";
            this.password = "";
            current.executeScript("PF('popretiroEfectivo').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_retiroEfectivo() {
        try {
            /** TODO: Verificar en los lugares donde se usa la encriptación por MD5 y actualizar */
            String clave = this.password;
            this.query = this.em.createQuery("SELECT u FROM Usuario u WHERE u.nombreUsuario = :login "
                    + "AND u.baja = false AND u.idEmpresa = :empresa", Usuario.class)
                    .setParameter("login", this.userName)
                    .setParameter("empresa", this.empresa);
            if (!this.query.getResultList().isEmpty() && PasswordUtil.verificar(clave, usuario.getPassword())) {
                Usuario usrR = new Usuario();
                usrR = (Usuario) this.query.setMaxResults(1).getSingleResult();
                PrimeFaces current = PrimeFaces.current();
                uTx.begin();
                this.retiroEfectivo.setIdUsuario(usrR);
                this.em.persist(this.retiroEfectivo);
               
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
                current.executeScript("PF('popretiroEfectivo').hide();");

                /**
                 * Se resta el monto de caja *
                 */
                Caja caja = new Caja();
                caja = this.retiroEfectivo.getIdCaja();
                double saldoAnterior = caja.getSaldo();
                double saldoNuevo = (caja.getSaldo() - retiroEfectivo.getMonto());
                caja.setSaldo(saldoNuevo);
                caja.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                caja.setIdUsuario(this.usuario);
               
                this.em.merge(caja);
                
                /**
                 * Se registra el movimiento de caja, es este caso, siempre será
                 * 1 (Ingreso) *
                 */
                this.query = em.createNamedQuery("TipoMovimiento.findByIdTipoMovimiento", TipoMovimiento.class);
                this.query.setParameter("idTipoMovimiento", 3);
                
                TipoMovimiento tm = new TipoMovimiento();
                tm = (TipoMovimiento) this.query.getSingleResult();

                CajaMovimiento cm = new CajaMovimiento();
                cm.setFechaMovimiento(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                cm.setIdUsuario(this.usuario);
                cm.setIdTipoMovimiento(tm);
                cm.setSaldoAnterior(saldoAnterior);
                cm.setSaldoNuevo(saldoNuevo);
                cm.setIdCaja(caja);
                
                em.persist(cm);
                
                 Calendar calendar = Calendar.getInstance();
                calendar.setTime(cm.getFechaMovimiento());
                int anio = calendar.get(Calendar.YEAR);
                /** Se registra el movimiento en el corte de caja **/
                CajaCorte cc = em.createQuery("SELECT c FROM CajaCorte c WHERE c.idCaja = :idCaja AND c.anio = :anio ORDER BY c.idCajaCorte DESC", CajaCorte.class)
                        .setParameter("idCaja", caja)
                        .setParameter("anio", anio)
                        .setMaxResults(1)
                        .getSingleResult();
                
                if(cc != null)
                {
                    double sum = cc.getRetiroDeCaja() + retiroEfectivo.getMonto();
                    cc.setRetiroDeCaja(sum);
                    em.merge(cc);
                }
                
                em.flush();                
                uTx.commit();
                this.bitacoraService.registrar("RETIRO_EFECTIVO", "RetiroEfectivo", this.retiroEfectivo.getIdRetiroEfectivo(), null,
                        "monto=" + this.retiroEfectivo.getMonto());
                
                this.userName = "";
                this.password = "";
                
            } else {
                FacesUtil.addErrorMessage(null, this.bundle.getString("usr_pass_err"), "");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
}
