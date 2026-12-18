package com.misistemavendemas.services;

import com.misistemavendemas.auditoria.AuditoriaUtil;
import com.misistemavendemas.auditoria.ContextoAuditoria;
import com.misistemavendemas.entities.Bitacora;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.MyUtil;
import java.util.Date;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Escribe en la tabla Bitacora quién hizo qué, cuándo y desde dónde.
 *
 * Dos formas de usarlo:
 *  - registrar(...)               Transacción propia (REQUIRES_NEW). Se llama DESPUÉS del commit del
 *                                 negocio. Nunca lanza excepción: si la bitácora falla, la operación
 *                                 (una venta, un corte) no se ve afectada; solo se escribe en el log.
 *  - registrarEnTransaccion(...)  Misma transacción del llamador. Para datos que deben quedar
 *                                 exactamente igual que la operación (movimientos de inventario).
 *
 * Usuario, empresa e IP salen de la sesión actual si no se indican. AMX_BITACORA=false la apaga.
 */
@Stateless
public class BitacoraService {

    private static final Logger LOG = Logger.getLogger(BitacoraService.class.getName());

    /** Tamaños de columna asumidos; si Bitacora usa otros, ajustarlos aquí. */
    static final int MAX_TIPO = 45;
    static final int MAX_TABLA = 45;
    static final int MAX_VALOR = 100;
    static final int MAX_IP = 45;

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void registrar(String tipo, String tabla, Integer referencia, String anterior, String nuevo) {
        try {
            escribir(tipo, tabla, referencia, anterior, nuevo, null);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo escribir en la bitácora (" + tipo + " " + tabla + "#" + referencia + ")", ex);
        }
    }

    /** Igual que registrar(...) pero con un usuario explícito (p. ej. inicio de sesión, aún sin sesión). */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void registrarComo(Usuario usuario, String tipo, String tabla, Integer referencia, String anterior, String nuevo) {
        try {
            escribir(tipo, tabla, referencia, anterior, nuevo, usuario);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo escribir en la bitácora (" + tipo + ")", ex);
        }
    }

    /** Registra los campos que cambiaron entre dos fotos de la misma entidad. No hace nada si no cambió nada. */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void registrarCambio(String tipo, String tabla, Integer referencia,
            Map<String, String> antes, Map<String, String> despues) {
        try {
            String[] d = AuditoriaUtil.diferencias(antes, despues);
            if (d != null) {
                escribir(tipo, tabla, referencia, d[0], d[1], null);
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo escribir en la bitácora (" + tipo + ")", ex);
        }
    }

    /** Altas y bajas: guarda los campos de la entidad como "campo=valor; ...". */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void registrarAlta(String tipo, String tabla, Integer referencia, Map<String, String> despues) {
        try {
            escribir(tipo, tabla, referencia, null, AuditoriaUtil.resumen(despues), null);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo escribir en la bitácora (" + tipo + ")", ex);
        }
    }

    /** Misma transacción del llamador: si la operación se revierte, este registro también. */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void registrarEnTransaccion(String tipo, String tabla, Integer referencia,
            String anterior, String nuevo, Usuario usuario) {
        escribir(tipo, tabla, referencia, anterior, nuevo, usuario);
    }

    /** Foto del renglón tal como está HOY en la base (para comparar antes de guardar un cambio). */
    public Map<String, String> fotoActual(Class<?> clase, Integer id) {
        try {
            return id == null ? new java.util.LinkedHashMap<String, String>() : AuditoriaUtil.foto(em.find(clase, id));
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo leer el estado anterior de " + clase.getSimpleName() + "#" + id, ex);
            return new java.util.LinkedHashMap<String, String>();
        }
    }

    private void escribir(String tipo, String tabla, Integer referencia, String anterior, String nuevo, Usuario usuario) {
        if ("false".equalsIgnoreCase(MyUtil.secreto("AMX_BITACORA", false))) {
            return;
        }
        Usuario u = usuario != null ? usuario : ContextoAuditoria.usuarioActual();
        Bitacora b = new Bitacora();
        b.setTipoMovimiento(AuditoriaUtil.recortar(tipo, MAX_TIPO));
        b.setTabla(AuditoriaUtil.recortar(tabla, MAX_TABLA));
        b.setReferencia(referencia);
        b.setValorAnterior(AuditoriaUtil.recortar(anterior, MAX_VALOR));
        b.setValorNuevo(AuditoriaUtil.recortar(nuevo, MAX_VALOR));
        b.setIp(AuditoriaUtil.recortar(ContextoAuditoria.ipActual(), MAX_IP));
        b.setFechaMovimiento(new Date());
        if (u != null) {
            b.setIdUsuario(u);
            Empresa e = u.getIdEmpresa();
            b.setIdEmpresa(e);
        }
        em.persist(b);
        em.flush();
    }
}
