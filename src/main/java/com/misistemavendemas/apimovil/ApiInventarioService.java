package com.misistemavendemas.apimovil;

import com.misistemavendemas.entities.AjusteAlmacen;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.BitacoraService;
import com.misistemavendemas.services.InventarioService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import jakarta.annotation.Resource;
import jakarta.ejb.SessionContext;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

/**
 * Escrituras de inventario desde la app. Usan el mismo InventarioService que la web (bloqueo de fila,
 * historial en AjusteAlmacen) en UNA transacción. Requieren que el perfil pueda ajustar inventario.
 */
@Stateless
public class ApiInventarioService {

    private static final BigDecimal MAX_CANTIDAD = new BigDecimal("1000000");
    private static final int MAX_ITEMS = 500;

    public static class ItemConteo {
        public Integer idAlmacenProducto;
        public BigDecimal cantidad;
    }

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private SessionContext ctx;
    @Inject
    private ApiSesionService sesion;
    @Inject
    private ApiConsultaService consulta;
    @Inject
    private InventarioService inventarioService;
    @Inject
    private BitacoraService bitacoraService;

    /** Deja la existencia en "nueva". Si se envía "esperada" y ya no coincide (alguien vendió/ajustó), responde 409 sin cambiar nada. */
    public Map<String, Object> ajustar(Usuario u, Integer idAlmacenProducto, BigDecimal nueva, BigDecimal esperada, String motivo) {
        try {
            return ajustarInterno(u, idAlmacenProducto, nueva, esperada, motivo);
        } catch (ApiException e) {
            ctx.setRollbackOnly();   // ApiException no revierte por sí sola: aquí sí, para no dejar cambios a medias
            throw e;
        }
    }

    private Map<String, Object> ajustarInterno(Usuario u, Integer idAlmacenProducto, BigDecimal nueva, BigDecimal esperada, String motivo) {
        exigirPermiso(u);
        String m = motivo(motivo);
        if (idAlmacenProducto == null) {
            throw new ApiException(400, "datos_invalidos", "Producto requerido");
        }
        AlmacenProducto ap = bloquearPropio(u, idAlmacenProducto);
        validarCantidad(ap, nueva);
        BigDecimal actual = ap.getExistencia() == null ? BigDecimal.ZERO : ap.getExistencia();
        if (esperada != null && esperada.compareTo(actual) != 0) {
            throw new ApiException(409, "conflicto", "La existencia cambió mientras capturaba: ahora es " + actual.stripTrailingZeros().toPlainString());
        }
        AjusteAlmacen aj = inventarioService.ajustarA(idAlmacenProducto, nueva, m, u, new Date());
        bitacoraService.registrarEnTransaccion("API_AJUSTE", "AlmacenProducto", idAlmacenProducto,
                "existencia=" + actual.stripTrailingZeros().toPlainString(), "existencia=" + nueva.stripTrailingZeros().toPlainString() + "; " + m, u);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("idAjuste", aj.getIdAjusteAlmacen());
        r.put("cantidadAnterior", actual);
        r.put("cantidadNueva", nueva);
        return r;
    }

    /** Conteo físico de un almacén: aplica todas las cantidades contadas o ninguna. Cada cambio queda en AjusteAlmacen. */
    public Map<String, Object> conteo(Usuario u, int idAlmacen, List<ItemConteo> items, String motivo) {
        try {
            return conteoInterno(u, idAlmacen, items, motivo);
        } catch (ApiException e) {
            ctx.setRollbackOnly();   // todo o nada
            throw e;
        }
    }

    private Map<String, Object> conteoInterno(Usuario u, int idAlmacen, List<ItemConteo> items, String motivo) {
        exigirPermiso(u);
        Almacen alm = consulta.almacenPermitido(u, idAlmacen);
        if (items == null || items.isEmpty() || items.size() > MAX_ITEMS) {
            throw new ApiException(400, "datos_invalidos", "Envíe entre 1 y " + MAX_ITEMS + " renglones");
        }
        String m = motivo == null || motivo.trim().isEmpty() ? "Conteo físico (app móvil)" : motivo(motivo);
        Map<Integer, BigDecimal> porId = new TreeMap<>();      // orden por id: evita interbloqueos entre conteos simultáneos
        for (ItemConteo it : items) {
            if (it == null || it.idAlmacenProducto == null || it.cantidad == null) {
                throw new ApiException(400, "datos_invalidos", "Renglón incompleto en el conteo");
            }
            if (porId.put(it.idAlmacenProducto, it.cantidad) != null) {
                throw new ApiException(400, "datos_invalidos", "Producto repetido en el conteo (id " + it.idAlmacenProducto + ")");
            }
        }
        int aplicados = 0;
        int sinCambio = 0;
        List<Map<String, Object>> cambios = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> e : porId.entrySet()) {
            AlmacenProducto ap = bloquearPropio(u, e.getKey());
            if (!ap.getIdAlmacen().getIdAlmacen().equals(alm.getIdAlmacen())) {
                throw new ApiException(400, "datos_invalidos", "El producto " + e.getKey() + " no es de este almacén");
            }
            validarCantidad(ap, e.getValue());
            BigDecimal actual = ap.getExistencia() == null ? BigDecimal.ZERO : ap.getExistencia();
            if (actual.compareTo(e.getValue()) == 0) {
                sinCambio++;
                continue;
            }
            inventarioService.ajustarA(e.getKey(), e.getValue(), m, u, new Date());
            aplicados++;
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("idAlmacenProducto", e.getKey());
            c.put("anterior", actual);
            c.put("nueva", e.getValue());
            cambios.add(c);
        }
        bitacoraService.registrarEnTransaccion("API_CONTEO", "Almacen", idAlmacen, null,
                "renglones=" + porId.size() + "; ajustados=" + aplicados + "; sinCambio=" + sinCambio, u);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ajustados", aplicados);
        r.put("sinCambio", sinCambio);
        r.put("cambios", cambios);
        return r;
    }

    // ------------------------------------------------------------------ validaciones

    private void exigirPermiso(Usuario u) {
        if (!sesion.puedeAjustarInventario(u)) {
            throw new ApiException(403, "sin_permiso", "Su perfil no puede ajustar inventario");
        }
    }

    private static String motivo(String motivo) {
        String m = motivo == null ? "" : motivo.replaceAll("[\\r\\n\\t]", " ").trim();
        if (m.length() < 3) {
            throw new ApiException(400, "datos_invalidos", "Escriba el motivo (mínimo 3 caracteres)");
        }
        return m.length() > 100 ? m.substring(0, 100) : m;   // AjusteAlmacen.motivoAjuste es varchar(100)
    }

    /** Lee el renglón con bloqueo de escritura y confirma que pertenece a un almacén que el usuario puede ver. */
    private AlmacenProducto bloquearPropio(Usuario u, Integer id) {
        AlmacenProducto ap = em.find(AlmacenProducto.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (ap == null || ap.getBaja() || ap.getIdAlmacen() == null) {
            throw new ApiException(404, "no_encontrado", "Producto de almacén no encontrado");
        }
        consulta.almacenPermitido(u, ap.getIdAlmacen().getIdAlmacen());   // 404 si es de otra tienda/empresa
        em.refresh(ap, LockModeType.PESSIMISTIC_WRITE);                    // existencia real, no la de caché
        return ap;
    }

    private static void validarCantidad(AlmacenProducto ap, BigDecimal q) {
        if (q == null || q.signum() < 0 || q.compareTo(MAX_CANTIDAD) > 0 || q.stripTrailingZeros().scale() > 3) {
            throw new ApiException(422, "cantidad_invalida", "Cantidad inválida (0 a 1,000,000, máximo 3 decimales)");
        }
        boolean granel = ap.getIdProductoColorTipoMaterial() != null && ap.getIdProductoColorTipoMaterial().getIdProducto() != null
                && ap.getIdProductoColorTipoMaterial().getIdProducto().getEsGranel();
        if (!granel && q.stripTrailingZeros().scale() > 0) {
            throw new ApiException(422, "cantidad_invalida", "Este producto solo admite cantidades enteras");
        }
        if (ap.getCantidadMaxima() != null && ap.getCantidadMaxima().signum() > 0 && q.compareTo(ap.getCantidadMaxima()) > 0) {
            throw new ApiException(422, "supera_maximo", "La cantidad supera el máximo permitido (" + ap.getCantidadMaxima().stripTrailingZeros().toPlainString() + ")");
        }
    }
}
