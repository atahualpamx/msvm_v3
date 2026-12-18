package com.misistemavendemas.apimovil;

import com.misistemavendemas.entities.Usuario;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.ejb.EJBException;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** API móvil v1 (/resources/v1/...). Consultas y, con permiso, ajuste/conteo de inventario. Todo exige token de acceso. */
@Path("v1")
@RequestScoped
@Seguro
@Produces(MediaType.APPLICATION_JSON)
public class MovilResource {

    private static final Logger LOG = Logger.getLogger(MovilResource.class.getName());

    @Context
    private ContainerRequestContext rc;
    @Inject
    private ApiSesionService sesion;
    @Inject
    private ApiConsultaService consulta;
    @Inject
    private ApiAnalisisService analisis;
    @Inject
    private ApiInventarioService inventario;
    @Inject
    private ApiMediaService media;
    @Inject
    private ApiPushService push;

    private Usuario usuario() {
        return (Usuario) rc.getProperty(AutenticacionFilter.PROP_USUARIO);
    }

    static Response ejecutar(Callable<Object> accion) {
        try {
            return Respuestas.ok(accion.call());
        } catch (ApiException e) {
            return Respuestas.error(e.getEstado(), e.getCodigo(), e.getMessage());
        } catch (EJBException e) {
            Throwable c = e.getCause();
            if (c instanceof ApiException) {
                ApiException a = (ApiException) c;
                return Respuestas.error(a.getEstado(), a.getCodigo(), a.getMessage());
            }
            LOG.log(Level.SEVERE, "Error en API móvil", e);
            return Respuestas.error(500, "error_interno", "Error interno");
        } catch (Exception e) {
            Throwable c = e.getCause();
            if (c instanceof ApiException) {
                ApiException a = (ApiException) c;
                return Respuestas.error(a.getEstado(), a.getCodigo(), a.getMessage());
            }
            LOG.log(Level.SEVERE, "Error en API móvil", e);
            return Respuestas.error(500, "error_interno", "Error interno");
        }
    }

    // ---------------------------------------------------------------- consulta

    @GET
    @Path("me")
    public Response me() {
        return ejecutar(() -> sesion.perfil(usuario()));
    }

    @GET
    @Path("tiendas")
    public Response tiendas() {
        return ejecutar(() -> consulta.tiendas(usuario()));
    }

    @GET
    @Path("almacenes")
    public Response almacenes() {
        return ejecutar(() -> consulta.almacenes(usuario()));
    }

    @GET
    @Path("resumen")
    public Response resumen(@QueryParam("tienda") Integer tienda, @QueryParam("desde") String desde, @QueryParam("hasta") String hasta) {
        return ejecutar(() -> consulta.resumen(usuario(), tienda, desde, hasta));
    }

    @GET
    @Path("analisis")
    public Response analisis(@QueryParam("tienda") Integer tienda, @QueryParam("desde") String desde, @QueryParam("hasta") String hasta,
            @QueryParam("diasReposicion") @DefaultValue("15") int diasReposicion, @QueryParam("diasSeguridad") @DefaultValue("7") int diasSeguridad,
            @QueryParam("diasSinMovimiento") @DefaultValue("60") int diasSinMovimiento, @QueryParam("topN") @DefaultValue("10") int topN,
            @QueryParam("mesesHistoria") @DefaultValue("12") int mesesHistoria, @QueryParam("mesesProyectado") @DefaultValue("6") int mesesProyectado,
            @QueryParam("metrica") @DefaultValue("INGRESO") String metrica, @QueryParam("pc1") @DefaultValue("2") int pc1,
            @QueryParam("pc2") @DefaultValue("2") int pc2, @QueryParam("pc3") @DefaultValue("2") int pc3) {
        return ejecutar(() -> analisis.analisis(usuario(), tienda, desde, hasta, diasReposicion, diasSeguridad, diasSinMovimiento,
                topN, mesesHistoria, mesesProyectado, metrica, pc1, pc2, pc3));
    }

    @GET
    @Path("ventas")
    public Response ventas(@QueryParam("tienda") Integer tienda, @QueryParam("desde") String desde, @QueryParam("hasta") String hasta,
            @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tam") @DefaultValue("30") int tam) {
        return ejecutar(() -> consulta.ventas(usuario(), tienda, desde, hasta, pag(pagina), tam));
    }

    @GET
    @Path("ventas/{id}")
    public Response venta(@PathParam("id") int id) {
        return ejecutar(() -> consulta.venta(usuario(), id));
    }

    @GET
    @Path("almacenes/{id}/existencias")
    public Response existencias(@PathParam("id") int id, @QueryParam("q") String q,
            @QueryParam("bajoMinimo") @DefaultValue("false") boolean bajoMinimo,
            @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tam") @DefaultValue("30") int tam) {
        return ejecutar(() -> consulta.existencias(usuario(), id, q, bajoMinimo, pag(pagina), tam));
    }

    @GET
    @Path("almacenes/{id}/existencias/codigo/{codigo}")
    public Response porCodigo(@PathParam("id") int id, @PathParam("codigo") String codigo) {
        return ejecutar(() -> consulta.existenciaPorCodigo(usuario(), id, codigo));
    }

    @GET
    @Path("almacenes/{id}/ajustes")
    public Response ajustes(@PathParam("id") int id, @QueryParam("pagina") @DefaultValue("0") int pagina,
            @QueryParam("tam") @DefaultValue("30") int tam) {
        return ejecutar(() -> consulta.ajustes(usuario(), id, pag(pagina), tam));
    }

    @GET
    @Path("entradas")
    public Response entradas(@QueryParam("desde") String desde, @QueryParam("hasta") String hasta,
            @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tam") @DefaultValue("30") int tam) {
        return ejecutar(() -> consulta.entradas(usuario(), desde, hasta, pag(pagina), tam));
    }

    @GET
    @Path("transferencias")
    public Response transferencias(@QueryParam("desde") String desde, @QueryParam("hasta") String hasta,
            @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tam") @DefaultValue("30") int tam) {
        return ejecutar(() -> consulta.transferencias(usuario(), desde, hasta, pag(pagina), tam));
    }

    @GET
    @Path("cortes")
    public Response cortes(@QueryParam("tienda") Integer tienda, @QueryParam("desde") String desde, @QueryParam("hasta") String hasta,
            @QueryParam("pagina") @DefaultValue("0") int pagina, @QueryParam("tam") @DefaultValue("30") int tam) {
        return ejecutar(() -> consulta.cortes(usuario(), tienda, desde, hasta, pag(pagina), tam));
    }

    // ---------------------------------------------------------------- inventario (requiere permiso)

    public static class AjusteIn {
        public Integer idAlmacenProducto;
        public BigDecimal cantidadNueva;
        public BigDecimal cantidadEsperada;   // opcional: la que vio la app; si ya no coincide → 409
        public String motivo;
    }

    public static class ConteoIn {
        public String motivo;
        public List<ApiInventarioService.ItemConteo> items = new ArrayList<>();
    }

    @POST
    @Path("inventario/ajuste")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response ajustar(String cuerpo) {
        return ejecutar(() -> {
            AjusteIn in = Respuestas.leer(cuerpo, AjusteIn.class);
            return inventario.ajustar(usuario(), in.idAlmacenProducto, in.cantidadNueva, in.cantidadEsperada, in.motivo);
        });
    }

    @POST
    @Path("almacenes/{id}/conteo")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response conteo(@PathParam("id") int id, String cuerpo) {
        return ejecutar(() -> {
            ConteoIn in = Respuestas.leer(cuerpo, ConteoIn.class);
            return inventario.conteo(usuario(), id, in.items, in.motivo);
        });
    }

    private static int pag(int p) {
        return Math.min(Math.max(p, 0), 10_000);
    }

    // ---------------------------------------------------------------- notificaciones push

    public static class PushIn {
        public String token;
        public String dispositivo;
        public Boolean venta;
        public Boolean corte;
    }

    @POST
    @Path("push/registro")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response pushRegistro(String cuerpo) {
        return ejecutar(() -> {
            PushIn in = Respuestas.leer(cuerpo, PushIn.class);
            push.registrar(usuario(), in.token, in.dispositivo);
            return push.preferencias(usuario(), in.token);
        });
    }

    @POST
    @Path("push/baja")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response pushBaja(String cuerpo) {
        return ejecutar(() -> {
            PushIn in = Respuestas.leer(cuerpo, PushIn.class);
            push.baja(usuario(), in.token);
            return java.util.Collections.singletonMap("ok", true);
        });
    }

    @GET
    @Path("push/preferencias")
    public Response pushPreferencias(@QueryParam("token") String token) {
        return ejecutar(() -> push.preferencias(usuario(), token));
    }

    @POST
    @Path("push/preferencias")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response pushGuardar(String cuerpo) {
        return ejecutar(() -> {
            PushIn in = Respuestas.leer(cuerpo, PushIn.class);
            return push.guardarPreferencias(usuario(), in.token, in.venta, in.corte);
        });
    }

    // ---------------------------------------------------------------- imágenes

    @GET
    @Path("productos/{id}/imagen")
    @Produces("image/*")
    public Response imagenProducto(@PathParam("id") int id, @QueryParam("px") @DefaultValue("320") int px,
            @HeaderParam("If-None-Match") String inm) {
        return imagen(() -> media.productoImagen(usuario(), id, px), inm);
    }

    @GET
    @Path("empresa/logo")
    @Produces("image/*")
    public Response logoEmpresa(@QueryParam("px") @DefaultValue("512") int px, @HeaderParam("If-None-Match") String inm) {
        return imagen(() -> media.logoEmpresa(usuario(), px), inm);
    }

    private static Response imagen(Callable<ApiMediaService.Imagen> origen, String inm) {
        try {
            ApiMediaService.Imagen im = origen.call();
            jakarta.ws.rs.core.CacheControl cc = new jakarta.ws.rs.core.CacheControl();
            cc.setPrivate(true);
            cc.setMaxAge(86400);
            if (inm != null && inm.contains(im.etag)) {
                return Response.notModified(new jakarta.ws.rs.core.EntityTag(im.etag)).cacheControl(cc).build();
            }
            return Response.ok(im.datos, im.tipo).tag(new jakarta.ws.rs.core.EntityTag(im.etag)).cacheControl(cc).build();
        } catch (Exception e) {
            Throwable c = e instanceof EJBException && e.getCause() != null ? e.getCause() : e;
            if (c instanceof ApiException) {
                ApiException a = (ApiException) c;
                return Respuestas.error(a.getEstado(), a.getCodigo(), a.getMessage());
            }
            LOG.log(Level.SEVERE, "Error al entregar imagen", e);
            return Respuestas.error(500, "error_interno", "Error interno");
        }
    }
}
