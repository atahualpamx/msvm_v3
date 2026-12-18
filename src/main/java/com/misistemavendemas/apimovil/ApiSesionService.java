package com.misistemavendemas.apimovil;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.BitacoraService;
import com.misistemavendemas.services.SuscripcionService;
import com.misistemavendemas.util.PasswordUtil;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Autenticación del API móvil: login con las credenciales del sistema, token de acceso corto (JWT)
 * y token de renovación opaco, de un solo uso (rotación), guardado como hash en ApiRefreshToken.
 * Si un token de renovación ya usado se presenta otra vez (robo/clon), se revoca toda su familia.
 */
@Stateless
public class ApiSesionService {

    /** Hash bcrypt de relleno: se verifica aunque el usuario no exista, para que el tiempo de respuesta no delate cuentas. */
    private static final String HASH_RELLENO = PasswordUtil.hash("relleno-" + UUID.randomUUID());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    private BitacoraService bitacoraService;

    // ------------------------------------------------------------------ login / refresh / logout

    public Map<String, Object> login(Integer idEmpresa, String nombre, String clave, String dispositivo, String ip) {
        if (idEmpresa == null || nombre == null || nombre.trim().isEmpty() || clave == null || clave.isEmpty()
                || nombre.length() > 60 || clave.length() > 200) {
            throw new ApiException(400, "datos_invalidos", "Empresa, usuario y contraseña son obligatorios");
        }
        String cuenta = "c:" + idEmpresa + ":" + nombre.trim().toLowerCase();
        String porIp = "i:" + ip;
        if (LimitadorIntentos.bloqueadoMs(cuenta, ApiConfig.MAX_FALLOS) > 0
                || LimitadorIntentos.bloqueadoMs(porIp, ApiConfig.MAX_FALLOS * 4) > 0) {
            throw new ApiException(429, "demasiados_intentos", "Demasiados intentos fallidos. Intente más tarde.");
        }

        List<Usuario> r = em.createQuery("SELECT u FROM Usuario u WHERE u.nombreUsuario = :n "
                + "AND u.idEmpresa.idEmpresa = :e AND u.baja = false", Usuario.class)
                .setParameter("n", nombre.trim()).setParameter("e", idEmpresa).setMaxResults(1).getResultList();
        Usuario u = r.isEmpty() ? null : r.get(0);
        boolean ok = PasswordUtil.verificar(clave, u != null ? u.getPassword() : HASH_RELLENO) && u != null;
        if (!ok || Boolean.TRUE.equals(u.getSuper1())) {   // los superusuarios no usan el API móvil
            LimitadorIntentos.fallo(cuenta);
            LimitadorIntentos.fallo(porIp);
            throw new ApiException(401, "credenciales", "Empresa, usuario o contraseña incorrectos");
        }
        validarEmpresa(u);
        LimitadorIntentos.exito(cuenta);

        String familia = UUID.randomUUID().toString();
        String refresh = emitirRefresh(u.getIdUsuario(), familia, dispositivo, ip);
        bitacoraService.registrarComo(u, "API_LOGIN", "Usuario", u.getIdUsuario(), null, "dispositivo=" + recortar(dispositivo, 60));
        return respuestaSesion(u, refresh);
    }

    /** Fecha de una consulta nativa: según versión del driver puede llegar como Timestamp, Date o LocalDateTime. */
    private static long milis(Object o) {
        if (o instanceof java.util.Date) {
            return ((java.util.Date) o).getTime();
        }
        if (o instanceof java.time.LocalDateTime) {
            return ((java.time.LocalDateTime) o).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        if (o instanceof java.time.Instant) {
            return ((java.time.Instant) o).toEpochMilli();
        }
        if (o instanceof Number) {
            return ((Number) o).longValue();
        }
        return 0L; // desconocido: se trata como vencido
    }

    /** Booleano de una consulta nativa: Boolean, número o bit (byte[]). */
    private static boolean verdadero(Object o) {
        if (o == null) {
            return false;
        }
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        if (o instanceof Number) {
            return ((Number) o).intValue() != 0;
        }
        if (o instanceof byte[]) {
            byte[] a = (byte[]) o;
            return a.length > 0 && a[a.length - 1] != 0;
        }
        return "1".equals(String.valueOf(o)) || "true".equalsIgnoreCase(String.valueOf(o));
    }

    public Map<String, Object> renovar(String refreshRecibido, String dispositivo, String ip) {
        if (refreshRecibido == null || refreshRecibido.length() < 20 || refreshRecibido.length() > 100) {
            throw new ApiException(401, "refresh_invalido", "Sesión no válida");
        }
        String hash = TokensJwt.hash(refreshRecibido);
        List<?> filas = em.createNativeQuery("SELECT idApiRefreshToken, idUsuario, familia, expira, usado, revocado "
                + "FROM ApiRefreshToken WHERE tokenHash = ? FOR UPDATE").setParameter(1, hash).getResultList();
        if (filas.isEmpty()) {
            throw new ApiException(401, "refresh_invalido", "Sesión no válida");
        }
        Object[] f = (Object[]) filas.get(0);
        Integer idUsuario = ((Number) f[1]).intValue();
        String familia = String.valueOf(f[2]);
        boolean vencido = milis(f[3]) < System.currentTimeMillis();
        boolean yaUsado = f[4] != null;
        boolean revocado = verdadero(f[5]);
        if (yaUsado || revocado) {
            // Reutilización de un token ya rotado: se asume robo y se cierra toda la familia
            revocarFamilia(familia);
            throw new ApiException(401, "refresh_reutilizado", "Sesión no válida; inicie sesión de nuevo");
        }
        if (vencido) {
            throw new ApiException(401, "refresh_vencido", "La sesión expiró; inicie sesión de nuevo");
        }
        Usuario u = em.find(Usuario.class, idUsuario);
        if (u == null || u.getBaja()) {
            revocarFamilia(familia);
            throw new ApiException(401, "usuario_inactivo", "Usuario inactivo");
        }
        validarEmpresa(u);
        em.createNativeQuery("UPDATE ApiRefreshToken SET usado = ? WHERE idApiRefreshToken = ?")
                .setParameter(1, new Timestamp(System.currentTimeMillis())).setParameter(2, ((Number) f[0]).intValue())
                .executeUpdate();
        String nuevo = emitirRefresh(idUsuario, familia, dispositivo, ip);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("accessToken", TokensJwt.acceso(u.getIdUsuario(), u.getIdEmpresa().getIdEmpresa()));
        m.put("expiresIn", ApiConfig.accesoMinutos() * 60);
        m.put("refreshToken", nuevo);
        return m;
    }

    public void cerrarSesion(String refreshRecibido, Usuario u) {
        if (refreshRecibido != null && refreshRecibido.length() >= 20 && refreshRecibido.length() <= 100) {
            List<?> filas = em.createNativeQuery("SELECT familia FROM ApiRefreshToken WHERE tokenHash = ? AND idUsuario = ?")
                    .setParameter(1, TokensJwt.hash(refreshRecibido)).setParameter(2, u.getIdUsuario()).getResultList();
            if (!filas.isEmpty()) {
                revocarFamilia(String.valueOf(filas.get(0)));
            }
        }
        bitacoraService.registrarComo(u, "API_LOGOUT", "Usuario", u.getIdUsuario(), null, null);
    }

    // ------------------------------------------------------------------ usuario por petición

    /** Usuario activo de la empresa indicada en el token, o null (usuario dado de baja, empresa sin suscripción, etc.). */
    public Usuario usuarioActivo(int idUsuario, int idEmpresa) {
        Usuario u = em.find(Usuario.class, idUsuario);
        if (u == null || u.getBaja() || Boolean.TRUE.equals(u.getSuper1()) || u.getIdEmpresa() == null
                || u.getIdEmpresa().getIdEmpresa() != idEmpresa) {
            return null;
        }
        try {
            validarEmpresa(u);
        } catch (ApiException e) {
            return null;
        }
        return u;
    }

    /** Tiendas a las que puede acceder: todas las de su empresa si es admin; si no, las asignadas a su empleado. */
    public List<Tienda> tiendasPermitidas(Usuario u) {
        List<Tienda> l;
        if (Boolean.TRUE.equals(u.getAdmin())) {
            l = em.createQuery("SELECT t FROM Tienda t WHERE t.idEmpresa = :e AND (t.baja = false OR t.baja IS NULL) ORDER BY t.numeroTienda",
                    Tienda.class).setParameter("e", u.getIdEmpresa()).getResultList();
        } else if (u.getIdEmpleado() == null) {
            l = new ArrayList<>();
        } else {
            l = em.createQuery("SELECT DISTINCT et.idTienda FROM EmpleadoTienda et WHERE et.idEmpleado = :emp AND et.baja = false "
                    + "AND et.idTienda.idEmpresa = :e AND (et.idTienda.baja = false OR et.idTienda.baja IS NULL)", Tienda.class)
                    .setParameter("emp", u.getIdEmpleado()).setParameter("e", u.getIdEmpresa()).getResultList();
        }
        return l;
    }

    /** Puede ajustar/contar inventario: administrador, o su perfil incluye un menú de almacén. */
    public boolean puedeAjustarInventario(Usuario u) {
        if (Boolean.TRUE.equals(u.getAdmin())) {
            return true;
        }
        if (u.getIdPerfil() == null) {
            return false;
        }
        Long n = em.createQuery("SELECT COUNT(m) FROM Menu m JOIN m.perfilList p WHERE p = :p AND m.baja = false "
                + "AND LOWER(m.url) LIKE '%almacen%'", Long.class).setParameter("p", u.getIdPerfil()).getSingleResult();
        return n != null && n > 0;
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Object> respuestaSesion(Usuario u, String refresh) {
        Empresa e = u.getIdEmpresa();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("accessToken", TokensJwt.acceso(u.getIdUsuario(), e.getIdEmpresa()));
        m.put("expiresIn", ApiConfig.accesoMinutos() * 60);
        m.put("refreshToken", refresh);
        m.put("usuario", perfil(u));
        return m;
    }

    public Map<String, Object> perfil(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("idUsuario", u.getIdUsuario());
        m.put("nombreUsuario", u.getNombreUsuario());
        m.put("idEmpresa", u.getIdEmpresa().getIdEmpresa());
        m.put("empresa", u.getIdEmpresa().getRazonSocial());
        m.put("admin", Boolean.TRUE.equals(u.getAdmin()));
        m.put("perfil", u.getIdPerfil() != null ? u.getIdPerfil().getDescripcion() : null);
        m.put("puedeAjustarInventario", puedeAjustarInventario(u));
        List<Map<String, Object>> ts = new ArrayList<>();
        for (Tienda t : tiendasPermitidas(u)) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("idTienda", t.getIdTienda());
            x.put("nombre", t.getNombre());
            ts.add(x);
        }
        m.put("tiendas", ts);
        m.put("suscripcion", suscripcion(u));
        m.put("pushDisponible", FcmCliente.configurado());
        return m;
    }

    /** Estado de la suscripción para el banner de la app: {estado, vence, diasRestantes, nivel, mensaje} (nivel/mensaje null si no hay aviso). */
    private Map<String, Object> suscripcion(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        try {
            com.misistemavendemas.entities.EmpresaSuscripcion s = em.createQuery(
                    "SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :e ORDER BY s.idSuscripcion DESC",
                    com.misistemavendemas.entities.EmpresaSuscripcion.class)
                    .setParameter("e", u.getIdEmpresa()).setMaxResults(1).getResultList().stream().findFirst().orElse(null);
            SuscripcionService.Aviso a = SuscripcionService.aviso(s);
            m.put("estado", SuscripcionService.estado(s).name());
            m.put("vence", s != null && s.getFechaVencimiento() != null
                    ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(s.getFechaVencimiento()) : null);
            m.put("diasRestantes", SuscripcionService.diasRestantes(s));
            m.put("nivel", a != null ? a.getNivel() : null);
            m.put("mensaje", a != null ? a.getMensaje() : null);
        } catch (Exception e) {
            m.put("estado", null);
        }
        return m;
    }

    private void validarEmpresa(Usuario u) {
        Empresa e = u.getIdEmpresa();
        if (e == null || e.getBaja()) {
            throw new ApiException(403, "empresa_inactiva", "Empresa inactiva");
        }
        // Misma regla que el login web (vigencia, gracia y, si está activada, estatus)
        if (!SuscripcionService.permiteAcceso(em.createQuery(
                "SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :e ORDER BY s.idSuscripcion DESC",
                com.misistemavendemas.entities.EmpresaSuscripcion.class)
                .setParameter("e", e).setMaxResults(1).getResultList().stream().findFirst().orElse(null))) {
            throw new ApiException(403, "suscripcion", "La suscripción de la empresa no está vigente");
        }
    }

    private String emitirRefresh(int idUsuario, String familia, String dispositivo, String ip) {
        String token = TokensJwt.nuevoRefresh();
        long ahora = System.currentTimeMillis();
        em.createNativeQuery("INSERT INTO ApiRefreshToken (idUsuario, familia, tokenHash, dispositivo, ip, creado, expira, revocado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 0)")
                .setParameter(1, idUsuario).setParameter(2, familia).setParameter(3, TokensJwt.hash(token))
                .setParameter(4, recortar(dispositivo, 100)).setParameter(5, recortar(ip, 45))
                .setParameter(6, new Timestamp(ahora))
                .setParameter(7, new Timestamp(ahora + ApiConfig.refreshDias() * 86_400_000L))
                .executeUpdate();
        // limpieza oportunista de tokens ya vencidos hace más de 30 días
        em.createNativeQuery("DELETE FROM ApiRefreshToken WHERE expira < ?")
                .setParameter(1, new Timestamp(ahora - 30L * 86_400_000L)).executeUpdate();
        return token;
    }

    private void revocarFamilia(String familia) {
        em.createNativeQuery("UPDATE ApiRefreshToken SET revocado = 1 WHERE familia = ?").setParameter(1, familia).executeUpdate();
    }

    private static String recortar(String s, int max) {
        if (s == null) {
            return null;
        }
        String t = s.replaceAll("[\\r\\n\\t]", " ").trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
