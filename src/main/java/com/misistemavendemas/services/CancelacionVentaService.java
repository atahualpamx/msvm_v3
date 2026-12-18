package com.misistemavendemas.services;

import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.Devolucion;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaCancelada;
import com.misistemavendemas.entities.VentaProducto;
import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Cancela una venta en UNA sola transacción (la del llamador): da de baja la venta y sus
 * renglones, reactiva el cupón de devolución, resta el efectivo de la caja y regresa la
 * existencia. Antes lo hacía un Timer en otro hilo: si algo fallaba a medias, la venta quedaba
 * cancelada sin regresar el producto o sin ajustar la caja.
 */
@Stateless
public class CancelacionVentaService {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    @Inject
    private InventarioService inventarioService;

    public void cancelar(VentaCancelada ventaCancelada, Usuario usuario) {
        Venta v = ventaCancelada.getIdVenta();
        v.setBaja(true);
        em.merge(v);

        List<VentaProducto> productos = em.createQuery("SELECT v FROM VentaProducto v "
                + "WHERE v.idVenta = :idVenta AND v.baja = false", VentaProducto.class)
                .setParameter("idVenta", v).getResultList();
        for (VentaProducto vp : productos) {
            vp.setBaja(true);
            em.merge(vp);
        }

        if (Boolean.TRUE.equals(v.getCuponDevolucion()) && v.getIdDevolucion() != null) {
            Devolucion d = v.getIdDevolucion();
            d.setAplicado(Boolean.FALSE);
            d.setFechaCobro(null);
            em.merge(d);
        }

        Caja caja = v.getIdCajaCorte().getIdCaja();
        double om = v.getOtroMonto() == null ? 0d : v.getOtroMonto();
        double me = v.getMontoEfectivo() == null ? 0d : v.getMontoEfectivo();
        double montoEfectivo = 0d;
        if (om == 0 && me > 0) {
            montoEfectivo = v.getTotal();
        } else if (om > 0 && me > 0) {
            montoEfectivo = v.getMontoEfectivo();
        }
        caja.setSaldo(caja.getSaldo() - montoEfectivo);
        em.merge(caja);

        inventarioService.reintegrarPorVenta(v, productos, usuario);
    }
}
