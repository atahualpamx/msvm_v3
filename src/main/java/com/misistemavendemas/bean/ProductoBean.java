package com.misistemavendemas.bean;

import com.misistemavendemas.datamodel.ProductoLazyDataModel;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Catalogo;
import com.misistemavendemas.entities.Color;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.EntradaProducto;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Producto;
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import com.misistemavendemas.entities.ProductoPrecio;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TipoAcabado;
import com.misistemavendemas.entities.TipoMaterial;
import com.misistemavendemas.entities.TipoSuela;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.task.TaskResizeImages;
import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.apache.commons.codec.binary.Base64;
import org.primefaces.PrimeFaces;
import org.primefaces.component.api.UIColumn;
import org.primefaces.event.ColumnToggleEvent;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.Visibility;
import org.primefaces.model.file.UploadedFile;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("productoBean")
public class ProductoBean implements Serializable {

    @Inject
    private TipoAcabadoBean tipoAcabadoBean;
    @Inject
    private ColorBean colorBean;
    @Inject
    private TipoSuelaBean tipoSuelaBean;
    @Inject
    private MarcaBean marcaBean;
    @Inject
    private LineaBean lineaBean;
    @Inject
    private TipoMaterialBean tipoMaterialBean;
    @Inject
    private ConfiguracionBean configuracionBean;
    @Inject
    private UnidadMedidaBean unidadMedidaBean;
    @Inject
    private EntradaBean entradaBean;
    private static final Logger LOG = Logger.getLogger(ProductoBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    private ResourceBundle bundleLabel;
    private ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Producto producto;
    private ProductoPrecio productoPrecio;
    private Marca marca;
    private Linea linea;
    private Tienda tienda;
    private boolean mostrarColorMaterial;
    private boolean soloSinPrecio;
    private boolean catalogoExclusivo;
    private boolean catalogoOferta;
    private TipoMaterial tipoMaterial;
    private UploadedFile imagen;
    private List<TipoAcabado> lstTipoAcabado;
    private List<TipoSuela> lstTipoSuela;
    private List<Marca> lstMarca;
    private List<TipoMaterial> lstTipoMaterial;
    private List<ProductoColorTipoMaterial> lstProductoColorTipoMaterial;
    private List<Linea> lstLinea;
    private List<Color> lstColores;
    private List<Color> lstColorSeleccionados;
    private List<Color> lstColoresEnBD;
    private List<SelectItem> lstUnidadMedida;
    private List<String> tags;
    private LazyDataModel<Producto> lazyModelProducto;
    private String imagenBase64;
    private String modelo;
    private String titulo;

    public boolean isCatalogoOferta() {
        return catalogoOferta;
    }

    public void setCatalogoOferta(boolean catalogoOferta) {
        this.catalogoOferta = catalogoOferta;
    }

    public boolean isCatalogoExclusivo() {
        return catalogoExclusivo;
    }

    public void setCatalogoExclusivo(boolean catalogoExclusivo) {
        this.catalogoExclusivo = catalogoExclusivo;
    }

    public List<SelectItem> getLstUnidadMedida() {
        return lstUnidadMedida;
    }

    public void setLstUnidadMedida(List<SelectItem> lstUnidadMedida) {
        this.lstUnidadMedida = lstUnidadMedida;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public List<Color> getLstColoresEnBD() {
        return lstColoresEnBD;
    }

    public void setLstColoresEnBD(List<Color> lstColoresEnBD) {
        this.lstColoresEnBD = lstColoresEnBD;
    }

    public List<Color> getLstColorSeleccionados() {
        return lstColorSeleccionados;
    }

    public void setLstColorSeleccionados(List<Color> lstColorSeleccionados) {
        this.lstColorSeleccionados = lstColorSeleccionados;
    }

    public LazyDataModel<Producto> getLazyModelProducto() {
        return lazyModelProducto;
    }

    public void setLazyModelProducto(LazyDataModel<Producto> lazyModelProducto) {
        this.lazyModelProducto = lazyModelProducto;
    }

    public List<Color> getLstColores() {
        return lstColores;
    }

    public void setLstColores(List<Color> lstColores) {
        this.lstColores = lstColores;
    }

    public boolean isSoloSinPrecio() {
        return soloSinPrecio;
    }

    public void setSoloSinPrecio(boolean soloSinPrecio) {
        this.soloSinPrecio = soloSinPrecio;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public Linea getLinea() {
        return linea;
    }

    public void setLinea(Linea linea) {
        this.linea = linea;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public ProductoPrecio getProductoPrecio() {
        return productoPrecio;
    }

    public void setProductoPrecio(ProductoPrecio productoPrecio) {
        this.productoPrecio = productoPrecio;
    }

    public String getImagenBase64() {
        return imagenBase64;
    }

    public void setImagenBase64(String imagenBase64) {
        this.imagenBase64 = imagenBase64;
    }

    public List<Linea> getLstLinea() {
        return lstLinea;
    }

    public void setLstLinea(List<Linea> lstLinea) {
        this.lstLinea = lstLinea;
    }

    public boolean isMostrarColorMaterial() {
        return mostrarColorMaterial;
    }

    public void setMostrarColorMaterial(boolean mostrarColorMaterial) {
        this.mostrarColorMaterial = mostrarColorMaterial;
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

    public List<ProductoColorTipoMaterial> getLstProductoColorTipoMaterial() {
        return lstProductoColorTipoMaterial;
    }

    public void setLstProductoColorTipoMaterial(List<ProductoColorTipoMaterial> lstProductoColorTipoMaterial) {
        this.lstProductoColorTipoMaterial = lstProductoColorTipoMaterial;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public List<TipoSuela> getLstTipoSuela() {
        return lstTipoSuela;
    }

    public void setLstTipoSuela(List<TipoSuela> lstTipoSuela) {
        this.lstTipoSuela = lstTipoSuela;
    }

    public List<TipoAcabado> getLstTipoAcabado() {
        return lstTipoAcabado;
    }

    public void setLstTipoAcabado(List<TipoAcabado> lstTipoAcabado) {
        this.lstTipoAcabado = lstTipoAcabado;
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

    public ProductoBean() {
        producto = new Producto();
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
            ExternalContext ec = fc.getExternalContext();
            this.tags = new ArrayList<>();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
                this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                this.query.setParameter("idEmpleado", usuario.getIdEmpleado());
                this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            }
            if (fc.getViewRoot().getViewId().contains("productos.xhtml")) {
                catalogos_busqueda();
            } else if (fc.getViewRoot().getViewId().contains("productos_frame.xhtml")) {
                //Marca marc = (Marca) session.getAttribute("marca");
                Marca marc = (Marca) fc.getExternalContext().getRequestMap().get("p_marca");
                this.producto = new Producto();
                this.producto.setIdEmpresa(this.empresa);
                this.lstProductoColorTipoMaterial = new ArrayList<>();
                cargar_catalogos();
                if (marc != null) {
                    this.marca = marc;
                    this.producto.setIdMarca(this.marca);
                }
                session.removeAttribute("marca");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void catalogos_busqueda() {
        try {
            this.lstMarca = this.marcaBean.cargarMarcass();
            this.lstLinea = this.lineaBean.cargarLineass();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargarProductos() {
        this.lazyModelProducto = new ProductoLazyDataModel(this.em, this.empresa, this.marca, this.linea, this.modelo, this.soloSinPrecio, this.tags);
    }

    public List<Producto> cargarProductos(Marca marca) {
        List<Producto> lstProd = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT p FROM Producto p WHERE p.baja = false "
                    + "AND p.idMarca = :idMarca ORDER BY p.clave", Producto.class);
            this.query.setParameter("idMarca", marca);
            lstProd = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return lstProd;
    }

    public void guardar() {
        if (this.producto.getIdProducto() == null) {
            crear();
        } else {
            actualizar();
        }

        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        HttpSession session = (HttpSession) ec.getSession(false);
        session.setAttribute("amxproducto", this.producto);
    }

    private void crear() {
        try {
            uTx.begin();
            this.producto.setIdEmpresa(this.empresa);
            this.producto.setBaja(Boolean.FALSE);
            this.producto.setFechaRegistro(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.persist(this.producto);
            this.em.flush();
            uTx.commit();
            this.bitacoraService.registrarAlta("PRODUCTO_ALTA", "Producto", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.producto), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.producto));
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            java.util.Map<String, String> antesAud = this.bitacoraService.fotoActual(com.misistemavendemas.entities.Producto.class, com.misistemavendemas.auditoria.AuditoriaUtil.id(this.producto));
            uTx.begin();
            this.em.merge(this.producto);
            uTx.commit();
            this.bitacoraService.registrarCambio("PRODUCTO_MODIFICADO", "Producto", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.producto), antesAud, com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.producto));
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void mostrarAgregarColorMaterial() {
        this.mostrarColorMaterial = true;
    }

    public void nuevo_producto() {
        this.producto = new Producto();
        this.producto.setIdEmpresa(this.empresa);
        this.lstProductoColorTipoMaterial = new ArrayList<>();
        cargar_catalogos();
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popproducto').show();");
    }

    public void nuevo_producto_iframe() {
        this.producto = new Producto();
        this.producto.setIdEmpresa(this.empresa);
        this.lstProductoColorTipoMaterial = new ArrayList<>();
        cargar_catalogos();
    }

    public void editar_producto(Producto prod) {
        try {
            this.producto = prod;
            this.lstProductoColorTipoMaterial = new ArrayList<>();
            cargar_catalogos();
            PrimeFaces current = PrimeFaces.current();
            cargarProductoColorTipoMaterial();
            current.executeScript("PF('popproducto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void editar_producto_id(int idProd) {
        try {
            this.query = this.em.createNamedQuery("Producto.findByIdProducto", Producto.class);
            this.query.setParameter("idProducto", idProd);
            this.producto = (Producto) this.query.getSingleResult();
            cargar_catalogos();
            PrimeFaces current = PrimeFaces.current();
            cargarProductoColorTipoMaterial();
            current.executeScript("PF('popproducto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void borrar_producto(Producto producto) {
        try {
            if (is_en_uso(producto)) {
                FacesUtil.addWarningMessage(null, this.bundle.getString("prod_warn_baja"), "");
            } else {
                uTx.begin();
                producto.setBaja(Boolean.TRUE);
                this.em.merge(producto);
                uTx.commit();
                this.bitacoraService.registrar("PRODUCTO_BAJA", "Producto", com.misistemavendemas.auditoria.AuditoriaUtil.id(producto), "baja=false", "baja=true");
                cargarProductos();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void limpiarProducto() {
        this.producto = null;
    }

    private Boolean is_en_uso(Producto producto) {
        try {
            this.query = this.em.createQuery("SELECT a FROM AlmacenProducto a WHERE a.baja = 0 "
                    + "AND a.idProductoColorTipoMaterial.idProducto = :idProducto "
                    + "AND a.existencia > 0", AlmacenProducto.class);
            this.query.setParameter("idProducto", producto);
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }

    public void cargar_catalogos() {
        try {
            cargar_catalogo_linea();
            cargar_catalogo_marca();
            cargar_catalogo_suela();
            cargar_catalogo_tipoacabado();
            cargar_catalogo_tipomaterial();
            cargar_catalogo_colores();
            cargar_catalogo_unidades();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_unidades() {
        try {
            this.lstUnidadMedida = new ArrayList<>();
            this.lstUnidadMedida = this.unidadMedidaBean.cargarUnidadesAgrupadas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_colores() {
        try {
            this.lstColores = new ArrayList<>();
            this.lstColores = this.colorBean.cargarColores();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_tipoacabado() {
        try {
            this.lstTipoAcabado = new ArrayList<>();
            this.lstTipoAcabado = this.tipoAcabadoBean.cargarTiposAcabados();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_marca() {
        try {
            this.lstMarca = new ArrayList<>();
            this.lstMarca = this.marcaBean.cargarMarcass();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_linea() {
        try {
            this.lstLinea = new ArrayList<>();
            this.lstLinea = this.lineaBean.cargarLineass();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_suela() {
        try {
            this.lstTipoSuela = new ArrayList<>();
            this.lstTipoSuela = this.tipoSuelaBean.cargarTiposSuelas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_catalogo_tipomaterial() {
        try {
            this.lstTipoMaterial = new ArrayList<>();
            this.lstTipoMaterial = this.tipoMaterialBean.cargarTiposMaterials();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_colores() {
        try {
            this.lstColores = colorBean.cargarColores();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nuevo_tipo_acabado() {
        try {
//            this.tipoAcabadoBean.nuevo_tipoAcabado();
            TipoAcabado tipoAcabado = new TipoAcabado();
            this.tipoAcabadoBean.nuevo_tipoAcabado(tipoAcabado);
            this.producto.setIdTipoAcabado(tipoAcabado);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('poptipoacabado').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nuevo_color() {
        try {
            PrimeFaces current = PrimeFaces.current();
            colorBean.setEmpresa(this.empresa);
            colorBean.nuevo_color();
            this.lstColorSeleccionados = new ArrayList<>();
            //this.lstColorSeleccionados = this.dlmColor.getSeleccionados();
            current.executeScript("PF('popcolor').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nuevo_tipo_material() {
        try {
            TipoMaterial tm = new TipoMaterial();
            this.tipoMaterialBean.nuevo_tipoMaterial(tm);
            this.tipoMaterial = tm;
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popmaterial').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nueva_suela() {
        try {
            TipoSuela suela = new TipoSuela();
            this.tipoSuelaBean.nuevo_tipoSuela(suela);
            this.producto.setIdTipoSuela(suela);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('poptiposuela').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nueva_marca() {
        try {
            Marca marca = new Marca();
            this.marcaBean.nuevo_marca(marca);
            this.producto.setIdMarca(marca);

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nueva_linea() {
        try {
            Linea linea = new Linea();
            this.lineaBean.nuevo_linea(linea);
            this.producto.setIdLinea(linea);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('poplinea').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public String getImageString() {
        String strLogo = "";
        try {
            String path_file = ""; //MyUtil.getVariableAmbiente("path_file");
            Path path = Path.of(path_file, String.valueOf(this.producto.getIdEmpresa().getIdEmpresa()), "productos", this.producto.getImagenArchivo());
            String img = EncryptDecryptUtil.encriptar(path.toString());
            strLogo = "/foto?imagepath=" + img;
        } catch (Exception ee) {
        }
        return strLogo;
    }

    public void upload_picture(FileUploadEvent event) {
        PrimeFaces current = PrimeFaces.current();
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();

        try {
            this.imagen = event.getFile();
            if (this.imagen != null && MyUtil.validarTipoArchivoSoloImagen(this.imagen)) {
                // 1. Obtener bytes del archivo subido
                byte[] bytesOriginales = event.getFile().getContent();

                // 2. Redimensionar y comprimir de manera síncrona
                byte[] bytesOptimizados = TaskResizeImages.optimizarImagen(bytesOriginales, 1024, 1024, 0.75f, this.imagen.getContentType());

                // 3. Renombrar archivo local
                String pathFile = MyUtil.getVariableAmbiente("path_file");
                Path path = Path.of(pathFile, String.valueOf(this.producto.getIdEmpresa().getIdEmpresa()), "productos", MyUtil.renombrarArchivoConUUID(this.imagen.getFileName()));
                Path nombreArchivo = MyUtil.renameIfExists(path);

                // 4. Asignar los bytes optimizados directamente a la entidad
                this.producto.setImagenArchivo(nombreArchivo.getFileName().toString());
                this.producto.setImagen(bytesOptimizados);
                this.producto.setMimetype("image/jpeg");

                // 5. Escribir archivo físico local reducido
                if (Files.notExists(path.getParent())) {
                    Files.createDirectories(path.getParent());
                }

                try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(nombreArchivo.toFile()))) {
                    writer.write(bytesOptimizados);
                    writer.flush();
                }

                FacesUtil.addSuccessMessage(null, imagen.getFileName() + " " + bundle.getString("archivo_cargado"), "");
            } else {
                FacesUtil.addErrorMessage(null, bundle.getString("archivo_incorrecto"), bundle.getString("extension_inv"));
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, null, ex);
        }

        current.executeScript("PF('popimagen').hide();");
        current.executeScript("PF('popproducto').show();");
    }

    public String mostrarImagen(Producto prod) {
        String strLogo = "";
        try {
            String path_file = ""; //MyUtil.getVariableAmbiente("path_file");
            Path path = Path.of(path_file, String.valueOf(prod.getIdEmpresa().getIdEmpresa()), "productos", prod.getImagenArchivo() == null ? "" : prod.getImagenArchivo());
            String img = EncryptDecryptUtil.encriptar(path.toString());
            strLogo = "/foto?imagepath=" + img;
        } catch (Exception ee) {
        }
        return strLogo;
    }

    public void mostrarImagenDiag(Producto prod) {
        PrimeFaces current = PrimeFaces.current();
        String strImgProd = "";
        try {
            String path_file = ""; //MyUtil.getVariableAmbiente("path_file");
            Path path = Path.of(path_file, String.valueOf(prod.getIdEmpresa().getIdEmpresa()), "productos", prod.getImagenArchivo() == null ? "" : prod.getImagenArchivo());
            String img = EncryptDecryptUtil.encriptar(path.toString());
            strImgProd = "/foto?imagepath=" + img;
        } catch (Exception ee) {
        }
        this.titulo = (prod.getIdMarca().getNombre() + " - " + prod.getClave()).toUpperCase();
        this.imagenBase64 = strImgProd;
        current.executeScript("PF('popfoto').show();");
    }

    public void agregar_material_color() {
        try {
            PrimeFaces current = PrimeFaces.current();
            if (this.producto != null) {
                this.query = this.em.createQuery("SELECT p.idColor FROM ProductoColorTipoMaterial p "
                        + "WHERE p.baja = false AND p.idProducto = :idProducto "
                        + "AND p.idTipoMaterial = :idTipoMaterial", ProductoColorTipoMaterial.class);
                this.query.setParameter("idProducto", this.producto);
                this.query.setParameter("idTipoMaterial", this.tipoMaterial);
                List<Color> lstColorExistente = this.query.getResultList();
                List<Color> lstParaBaja = new ArrayList<>();
                List<Color> lstParaAgregar = new ArrayList<>();

                /* Se recorre la lista "target" en caso de que no exista el color, se añade a la lista de Guardar */
                for (Color color : this.lstColorSeleccionados) {
                    if (!lstColorExistente.contains(color)) {
                        lstParaAgregar.add(color);
                    }
                }

                /* Verificamos si hay elementos que se quitaron */
 /* Se recorre la lista "source" en caso de que no exista el color, se añade a la lista de Baja */
                if (this.lstColoresEnBD != null) {
                    for (Color color : this.lstColoresEnBD) {
                        if (!this.lstColorSeleccionados.contains(color)) {
                            lstParaBaja.add(color);
                        }
                    }
                }

                /**
                 * Se dan de baja las colores del listado Baja
                 */
                uTx.begin();
                if (!lstParaBaja.isEmpty()) {
                    for (Color color : lstParaBaja) {
                        ProductoColorTipoMaterial pm = new ProductoColorTipoMaterial();
                        this.query = this.em.createQuery("SELECT p FROM ProductoColorTipoMaterial p "
                                + "WHERE p.baja = false AND p.idColor = :idColor AND p.idTipoMaterial = :idTipoMaterial "
                                + "AND p.idProducto = :idProducto", ProductoColorTipoMaterial.class);
                        this.query.setParameter("idColor", color);
                        this.query.setParameter("idProducto", this.producto);
                        this.query.setParameter("idTipoMaterial", this.tipoMaterial);
                        if (!this.query.getResultList().isEmpty()) {
                            pm = (ProductoColorTipoMaterial) this.query.getSingleResult();
                            pm.setBaja(Boolean.TRUE);
                            this.em.merge(pm);
                        }
                    }
                }
//
                /**
                 * Se añaden las colors del listado Agregar
                 */
                for (Color m : lstParaAgregar) {
                    ProductoColorTipoMaterial pm = new ProductoColorTipoMaterial();
                    pm.setIdTipoMaterial(this.tipoMaterial);
                    pm.setIdProducto(this.producto);
                    pm.setBaja(Boolean.FALSE);
                    pm.setIdColor(m);
                    this.em.persist(pm);
                }

                this.em.flush();
                uTx.commit();
            }
            current.executeScript("PF('popmaterialcolor').hide();");
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void nuevo_material_color() {
        try {
            if (this.producto != null) {
                this.tipoMaterial = null;
                this.lstColores = colorBean.cargarColores();
                this.lstColorSeleccionados = new ArrayList<>();
                PrimeFaces.current().executeScript("PF('popmaterialcolor').show();");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void editar_material_color(ProductoColorTipoMaterial pctm) {
        try {
            if (this.producto != null) {
                this.tipoMaterial = pctm.getIdTipoMaterial();
                /*  Se cargan los colores registrados */
                this.lstColores = colorBean.cargarColores();

                /* Se cargan los colores asignados al tipo de material */
                this.query = this.em.createQuery("SELECT p.idColor FROM ProductoColorTipoMaterial p "
                        + "WHERE p.baja = false AND p.idProducto = :idProducto AND p.idTipoMaterial = :idTipoMaterial", Color.class);
                this.query.setParameter("idProducto", pctm.getIdProducto());
                this.query.setParameter("idTipoMaterial", pctm.getIdTipoMaterial());
                this.lstColorSeleccionados = this.query.getResultList();
                this.lstColoresEnBD = this.query.getResultList();

                ordenar_lista();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void ordenar_lista() {
        Collections.sort(this.lstColores, new Comparator<Color>() {
            @Override
            public int compare(Color col1, Color col2) {
                if (lstColorSeleccionados.contains(col1) && !lstColorSeleccionados.contains(col2)) {
                    return -1;
                } else if (!lstColorSeleccionados.contains(col1) && lstColorSeleccionados.contains(col2)) {
                    return 1;
                }
                return 0;
            }
        });
    }

    public void cargarProductoColorTipoMaterial() {
        try {
            this.lstProductoColorTipoMaterial = new ArrayList<>();
            this.query = this.em.createQuery("SELECT p FROM ProductoColorTipoMaterial p "
                    + "WHERE p.baja = false AND p.idProducto = :idProducto", ProductoColorTipoMaterial.class);
            this.query.setParameter("idProducto", this.producto);
            this.lstProductoColorTipoMaterial = this.query.getResultList();
            this.lstColorSeleccionados = null;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public List<ProductoColorTipoMaterial> cargaProductoColorTipoMaterial(Producto producto) {
        List<ProductoColorTipoMaterial> miLista = new ArrayList<>();
        try {
            miLista = new ArrayList<>();
            this.query = this.em.createQuery("SELECT p FROM ProductoColorTipoMaterial p "
                    + "WHERE p.baja = false AND p.idProducto = :idProducto", ProductoColorTipoMaterial.class);
            this.query.setParameter("idProducto", producto);
            miLista = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return miLista;
    }

    public void agregar_editar_precio(Producto prod) {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.query = this.em.createQuery("SELECT p FROM ProductoPrecio p "
                    + "WHERE p.baja = false AND p.idProducto = :idProducto", ProductoPrecio.class);
            this.query.setParameter("idProducto", prod);
            if (!this.query.getResultList().isEmpty()) {
                this.productoPrecio = (ProductoPrecio) this.query.getSingleResult();
            } else {
                this.productoPrecio = new ProductoPrecio();
                this.productoPrecio.setIdProducto(prod);
            }
            current.executeScript("PF('popprecio').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void guardar_precio() {
        try {
            if (this.productoPrecio.getIdProductoPrecio() != null) {
                actualizar_precio();
            } else {
                crear_precio();
            }

            PrimeFaces.current().executeScript("PF('popprecio').hide();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void crear_precio() {
        try {
            uTx.begin();
            this.productoPrecio.setBaja(Boolean.FALSE);
            this.productoPrecio.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.persist(this.productoPrecio);
            this.em.flush();
            uTx.commit();
            this.bitacoraService.registrarAlta("PRECIO_ALTA", "ProductoPrecio", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.productoPrecio), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.productoPrecio));
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar_precio() {
        try {
            java.util.Map<String, String> antesAud = this.bitacoraService.fotoActual(com.misistemavendemas.entities.ProductoPrecio.class, com.misistemavendemas.auditoria.AuditoriaUtil.id(this.productoPrecio));
            uTx.begin();
            this.productoPrecio.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.merge(this.productoPrecio);
            uTx.commit();
            this.bitacoraService.registrarCambio("PRECIO_MODIFICADO", "ProductoPrecio", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.productoPrecio), antesAud, com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.productoPrecio));
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProductoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public String mostrarPrecio(Producto producto) {
        String precio = "";
        try {
            this.query = this.em.createQuery("SELECT p FROM ProductoPrecio p WHERE p.baja = false "
                    + "AND p.idProducto = :idProducto", ProductoPrecio.class);
            this.query.setParameter("idProducto", producto);
            if (!this.query.getResultList().isEmpty()) {
                ProductoPrecio pp = new ProductoPrecio();
                pp = (ProductoPrecio) this.query.getSingleResult();
                if (pp.getEnOferta()) {
                    precio = "<b>" + this.bundleLabel.getString("precio_regular") + ": </b>" + "$" + String.format("%10.2f", pp.getPrecioRegular());
                    precio += "<br/><b style='color:#FFA500;'>" + this.bundleLabel.getString("precio_oferta") + ": </b>" + "$" + String.format("%10.2f", pp.getPrecioOferta());
                } else {
                    precio = "<b>" + this.bundleLabel.getString("precio_regular") + ": </b>" + "$" + String.format("%10.2f", pp.getPrecioRegular());
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return precio;
    }

    public List<TipoMaterial> cargarTipoMaterial(Producto prod) {
        List<TipoMaterial> lstTipoMaterial = new ArrayList<>();
        try {
            lstTipoMaterial = this.tipoMaterialBean.cargarTiposMateriales(prod);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        return lstTipoMaterial;
    }

    public List<ProductoColorTipoMaterial> cargarProductoColorTipoMaterial(TipoMaterial tipoMaterial, Producto prod) {
        List<ProductoColorTipoMaterial> lstProCoTiMo = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT c FROM ProductoColorTipoMaterial c "
                    + "WHERE c.baja = false AND c.idTipoMaterial = :idTipoMaterial "
                    + "AND c.idProducto = :idProducto "
                    + "ORDER BY c.idColor.nombre", ProductoColorTipoMaterial.class);
            this.query.setParameter("idTipoMaterial", tipoMaterial);
            this.query.setParameter("idProducto", prod);
            lstProCoTiMo = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        return lstProCoTiMo;
    }

    public double obtener_precio_compra() {
        double precio = 0d;
        try {
            this.query = this.em.createQuery("SELECT e FROM EntradaProducto e "
                    + "WHERE e.baja = false AND e.idProductoColorTipoMaterial.idProducto = :idProducto "
                    + "ORDER BY e.idEntrada DESC", EntradaProducto.class);
            this.query.setParameter("idProducto", this.productoPrecio.getIdProducto());
            if (!this.query.getResultList().isEmpty()) {
                EntradaProducto ep = (EntradaProducto) this.query.setMaxResults(1).getSingleResult();
                precio = ep.getCostoProducto();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        return precio;
    }

    public BigDecimal existencia_tienda(ProductoColorTipoMaterial pctm) {
        BigDecimal existencia = BigDecimal.ZERO;
        try {
            this.query = this.em.createQuery(
                    "SELECT SUM(e.existencia) FROM AlmacenProducto e WHERE e.baja = false "
                    + "AND e.idProductoColorTipoMaterial = :idProductoColorTipoMaterial "
                    + "AND e.idAlmacen.idTienda = :idTienda", BigDecimal.class);
            this.query.setParameter("idProductoColorTipoMaterial", pctm);
            this.query.setParameter("idTienda", this.tienda);

            BigDecimal result = (BigDecimal) this.query.getSingleResult();
            if (result != null) {
                existencia = result;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al obtener la existencia de tienda: " + ee.getMessage(), ee);
        }
        return existencia;
    }

    public void onToggle(ColumnToggleEvent e) {
        Integer index = (Integer) e.getData();
        UIColumn column = e.getColumn();
        Visibility visibility = e.getVisibility();
        String header = column.getAriaHeaderText() != null ? column.getAriaHeaderText() : column.getHeaderText();
    }

    /**
     * OPTIMIZACIÓN DE IMÁGENES *
     */
    public void optimizarImagenesExistentes() {
        int totalProcesados = 0;
        int errores = 0;

        try {
            List<Producto> listaProductos = em.createQuery(
                    "SELECT p FROM Producto p WHERE p.baja = false AND p.imagen IS NOT NULL AND p.idEmpresa = :idEmpresa", Producto.class)
                    .setParameter("idEmpresa", this.empresa)
                    .getResultList();

            LOG.log(Level.INFO, "Iniciando optimización masiva para {0} productos...", listaProductos.size());

            int batchSize = 20;

            for (int i = 0; i < listaProductos.size(); i++) {
                Producto prod = listaProductos.get(i);

                try {
                    byte[] bytesRaw = prod.getImagen();
                    if (bytesRaw == null || bytesRaw.length == 0) {
                        continue;
                    }

                    // Omitir si la imagen ya es pequeña (< 150 KB)
                    if (bytesRaw.length < 150 * 1024) {
                        continue;
                    }

                    // Optimizar directamente los bytes
                    byte[] bytesOptimizados = TaskResizeImages.optimizarImagen(bytesRaw, 1024, 1024, 0.75f, this.imagen.getContentType());

                    // Actualizar la entidad
                    prod.setImagen(bytesOptimizados);
                    prod.setMimetype("image/jpeg");

                    // Actualizar archivo físico si existe
                    if (prod.getImagenArchivo() != null && !prod.getImagenArchivo().isEmpty()) {
                        //String pathFile = ""; //MyUtil.getVariableAmbiente("path_file");
                        String pathFile = "";
                        Path pathFisico = Path.of(pathFile,
                                String.valueOf(prod.getIdEmpresa().getIdEmpresa()),
                                "productos",
                                prod.getImagenArchivo());

                        if (Files.exists(pathFisico)) {
                            try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(pathFisico.toFile()))) {
                                writer.write(bytesOptimizados);
                                writer.flush();
                            }
                        }
                    }

                    totalProcesados++;

                    if (totalProcesados % batchSize == 0) {
                        uTx.begin();
                        for (int j = i - batchSize + 1; j <= i; j++) {
                            em.merge(listaProductos.get(j));
                        }
                        uTx.commit();
                        em.clear();
                        LOG.log(Level.INFO, "Lote procesado. Total acumulado: {0}", totalProcesados);
                    }

                } catch (Exception ex) {
                    errores++;
                    LOG.log(Level.SEVERE, "Error al optimizar producto ID: " + prod.getIdProducto(), ex);
                    try {
                        if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                            uTx.rollback();
                        }
                    } catch (Exception e) {
                    }
                }
            }

            if (totalProcesados % batchSize != 0) {
                uTx.begin();
                int inicioUltimoLote = listaProductos.size() - (totalProcesados % batchSize);
                for (int k = inicioUltimoLote; k < listaProductos.size(); k++) {
                    em.merge(listaProductos.get(k));
                }
                uTx.commit();
                em.clear();
            }

            FacesUtil.addSuccessMessage(null, "Optimización finalizada",
                    "Se optimizaron " + totalProcesados + " imágenes. Errores: " + errores);

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error general en la optimización masiva", e);
            FacesUtil.addErrorMessage(null, "Error general", e.getMessage());
        }
    }

    public void migrarImagenesBase64ABytes() {
        int procesados = 0;
        int omitidos = 0;
        int errores = 0;
        int batchSize = 20; // Tamaño del lote para liberar memoria y evitar OutOfMemoryError

        try {
            // 1. Consultar todos los productos que tengan alguna imagen
            List<Producto> listaProductos = em.createQuery(
                    "SELECT p FROM Producto p WHERE p.imagen IS NOT NULL", Producto.class)
                    .getResultList();

            LOG.log(Level.INFO, "Iniciando migración de Base64 a Bytes para {0} productos...", listaProductos.size());

            uTx.begin();

            for (int i = 0; i < listaProductos.size(); i++) {
                Producto producto = listaProductos.get(i);
                byte[] bytesActuales = producto.getImagen();

                if (bytesActuales == null || bytesActuales.length == 0) {
                    omitidos++;
                    continue;
                }

                try {
                    // Verificar si el contenido de los bytes es realmente un String en Base64
                    String contenidoStr = new String(bytesActuales).trim();

                    // Comprobar si es Base64 válido (módulo de 4 y caracteres de Base64 o prefijos comunes de Data URI)
                    if (esBase64(contenidoStr)) {
                        // Limpiar prefijos Data URI si existen (e.g. "data:image/jpeg;base64,")
                        if (contenidoStr.contains(",")) {
                            contenidoStr = contenidoStr.split(",")[1];
                        }

                        // Decodificar Base64 a bytes puros
                        byte[] bytesDecodificados = Base64.decodeBase64(contenidoStr);

                        // Asignar el arreglo de bytes binarios directo
                        producto.setImagen(bytesDecodificados);
                        producto.setImagenArchivo(MyUtil.renombrarArchivoConUUID(producto.getImagenArchivo()));
                        em.merge(producto);
                        procesados++;
                    } else {
                        // Si ya está en bytes binarios (no Base64), omitirlo
                        omitidos++;
                    }

                    // Flush y Clear por lotes para evitar sobrecargar la memoria/JPA Cache
                    if (procesados > 0 && procesados % batchSize == 0) {
                        em.flush();
                        em.clear();
                        LOG.log(Level.INFO, "Lote procesado. Cantidad hasta el momento: {0}", procesados);
                    }

                } catch (Exception e) {
                    errores++;
                    LOG.log(Level.SEVERE, "Error al migrar el producto ID: " + producto.getIdProducto(), e);
                }
            }

            uTx.commit();
            LOG.log(Level.INFO, "=== MIGRACIÓN FINALIZADA SUCESIVAMENTE ===");
            LOG.log(Level.INFO, "Procesados (Convertidos de Base64 a Bytes): {0}", procesados);
            LOG.log(Level.INFO, "Omitidos (Ya eran binarios o nulos): {0}", omitidos);
            LOG.log(Level.INFO, "Errores: {0}", errores);

            // 2. Consultar todos los logos que tengan alguna imagen
            List<Empresa> listaEmpresa = em.createQuery(
                    "SELECT p FROM Empresa p WHERE p.logoEmpresa IS NOT NULL", Empresa.class)
                    .getResultList();

            LOG.log(Level.INFO, "Iniciando migración de Base64 a Bytes para {0} productos...", listaEmpresa.size());

            uTx.begin();

            for (int i = 0; i < listaEmpresa.size(); i++) {
                Empresa emp = listaEmpresa.get(i);
                byte[] bytesActuales = emp.getLogoEmpresa();

                if (bytesActuales == null || bytesActuales.length == 0) {
                    omitidos++;
                    continue;
                }

                try {
                    // Verificar si el contenido de los bytes es realmente un String en Base64
                    String contenidoStr = new String(bytesActuales).trim();

                    // Comprobar si es Base64 válido (módulo de 4 y caracteres de Base64 o prefijos comunes de Data URI)
                    if (esBase64(contenidoStr)) {
                        // Limpiar prefijos Data URI si existen (e.g. "data:image/jpeg;base64,")
                        if (contenidoStr.contains(",")) {
                            contenidoStr = contenidoStr.split(",")[1];
                        }

                        // Decodificar Base64 a bytes puros
                        byte[] bytesDecodificados = Base64.decodeBase64(contenidoStr);

                        // Asignar el arreglo de bytes binarios directo
                        emp.setLogoEmpresa(bytesDecodificados);
                        String nombreArchivo = MyUtil.renombrarArchivoConUUID(emp.getLogoArchivo());
                        emp.setLogoEmpresa(bytesDecodificados);
                        emp.setLogoArchivo(nombreArchivo);
                        em.merge(emp);
                        procesados++;
                    } else {
                        // Si ya está en bytes binarios (no Base64), omitirlo
                        omitidos++;
                    }

                    // Flush y Clear por lotes para evitar sobrecargar la memoria/JPA Cache
                    if (procesados > 0 && procesados % batchSize == 0) {
                        em.flush();
                        em.clear();
                        LOG.log(Level.INFO, "Lote procesado. Cantidad hasta el momento: {0}", procesados);
                    }

                } catch (Exception e) {
                    errores++;
                    LOG.log(Level.SEVERE, "Error al migrar el Empresa ID: " + emp.getIdEmpresa(), e);
                }
            }

            uTx.commit();
            LOG.log(Level.INFO, "=== MIGRACIÓN FINALIZADA SUCESIVAMENTE ===");
            LOG.log(Level.INFO, "Procesados (Convertidos de Base64 a Bytes): {0}", procesados);
            LOG.log(Level.INFO, "Omitidos (Ya eran binarios o nulos): {0}", omitidos);
            LOG.log(Level.INFO, "Errores: {0}", errores);

            // 3. Facturas
            List<Entrada> listaEntrada = em.createQuery(
                    "SELECT p FROM Entrada p WHERE p.imgFactura IS NOT NULL", Entrada.class)
                    .getResultList();

            LOG.log(Level.INFO, "Iniciando migración de Base64 a Bytes para {0} productos...", listaEntrada.size());

            uTx.begin();

            for (int i = 0; i < listaEntrada.size(); i++) {
                Entrada emp = listaEntrada.get(i);
                byte[] bytesActuales = emp.getImgFactura();

                if (bytesActuales == null || bytesActuales.length == 0) {
                    omitidos++;
                    continue;
                }

                try {
                    // Verificar si el contenido de los bytes es realmente un String en Base64
                    String contenidoStr = new String(bytesActuales).trim();

                    // Comprobar si es Base64 válido (módulo de 4 y caracteres de Base64 o prefijos comunes de Data URI)
                    if (esBase64(contenidoStr)) {
                        // Limpiar prefijos Data URI si existen (e.g. "data:image/jpeg;base64,")
                        if (contenidoStr.contains(",")) {
                            contenidoStr = contenidoStr.split(",")[1];
                        }

                        // Decodificar Base64 a bytes puros
                        byte[] bytesDecodificados = Base64.decodeBase64(contenidoStr);

                        // Asignar el arreglo de bytes binarios directo
                        emp.setImgFactura(bytesDecodificados);
                        em.merge(emp);
                        procesados++;
                    } else {
                        // Si ya está en bytes binarios (no Base64), omitirlo
                        omitidos++;
                    }

                    // Flush y Clear por lotes para evitar sobrecargar la memoria/JPA Cache
                    if (procesados > 0 && procesados % batchSize == 0) {
                        em.flush();
                        em.clear();
                        LOG.log(Level.INFO, "Lote procesado. Cantidad hasta el momento: {0}", procesados);
                    }

                } catch (Exception e) {
                    errores++;
                    LOG.log(Level.SEVERE, "Error al migrar la entrada ID: " + emp.getIdEntrada(), e);
                }
            }

            uTx.commit();
            LOG.log(Level.INFO, "=== MIGRACIÓN FINALIZADA SUCESIVAMENTE ===");
            LOG.log(Level.INFO, "Procesados (Convertidos de Base64 a Bytes): {0}", procesados);
            LOG.log(Level.INFO, "Omitidos (Ya eran binarios o nulos): {0}", omitidos);
            LOG.log(Level.INFO, "Errores: {0}", errores);

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error general en el proceso de migración", e);
            try {
                if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Error al hacer rollback", ex);
            }
        }
    }

    /**
     * Validador simple para determinar si el String almacenado en los bytes es
     * Base64.
     */
    private boolean esBase64(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        // Si empieza con 'data:image/', es un Data URI codificado en Base64
        if (str.startsWith("data:image/")) {
            return true;
        }
        // Validar expresión regular básica de Base64 (longitud múltiplo de 4)
        if (str.length() % 4 != 0) {
            return false;
        }
        return str.matches("^[A-Za-z0-9+/=]+$");
    }

    public void handleFileUpload(FileUploadEvent event) {
        UploadedFile file = event.getFile();
        if (file != null && file.getContent() != null) {
            if (!"application/pdf".equals(MyUtil.detectarTipo(file.getContent())) || file.getContent().length > 20 * 1024 * 1024) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new jakarta.faces.application.FacesMessage(jakarta.faces.application.FacesMessage.SEVERITY_ERROR, "Archivo no permitido", "Solo se aceptan PDF de hasta 20 MB."));
                return;
            }
            try {

                String nombreOriginal = Path.of(file.getFileName()).getFileName().toString();
                String nombreFisico = MyUtil.renombrarArchivoConUUID(nombreOriginal);

                String subCarpetaRelativa = String.format("%d/catalogo", this.empresa.getIdEmpresa());
                String pathFileBase = MyUtil.getVariableAmbiente("path_file");
                Path pathAbsolutoNuevo = Path.of(pathFileBase, subCarpetaRelativa, nombreFisico);

                if (this.catalogoOferta) {
                    this.catalogoExclusivo = false;
                }

                // 1. Filtrar la búsqueda por empresa Y por la bandera booleana "exclusivo"
                List<Catalogo> listaExistentes = em.createQuery(
                        "SELECT c FROM Catalogo c WHERE c.idEmpresa = :empresa AND c.exclusivo = :exclusivo AND c.oferta = :oferta", Catalogo.class)
                        .setParameter("empresa", this.empresa)
                        .setParameter("exclusivo", this.catalogoExclusivo)
                        .setParameter("oferta", this.catalogoOferta)
                        .getResultList();

                Catalogo catalogoExistente = listaExistentes.isEmpty() ? null : listaExistentes.get(0);

                // 2. Eliminar el archivo físico previo correspondiente a dicho tipo
                if (catalogoExistente != null && catalogoExistente.getRutaArchivo() != null) {
                    Path pathViejo = Path.of(pathFileBase, catalogoExistente.getRutaArchivo());
                    try {
                        Files.deleteIfExists(pathViejo);
                    } catch (Exception ex) {
                        System.err.println("No se pudo eliminar el archivo anterior: " + ex.getMessage());
                    }
                }

                // 3. Escribir el nuevo archivo físico
                if (Files.notExists(pathAbsolutoNuevo.getParent())) {
                    Files.createDirectories(pathAbsolutoNuevo.getParent());
                }

                try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(pathAbsolutoNuevo.toFile()))) {
                    writer.write(file.getContent());
                    writer.flush();
                }

                // 4. Persistir / Actualizar en Base de Datos
                uTx.begin();

                Catalogo mycat;
                if (catalogoExistente != null) {
                    mycat = em.merge(catalogoExistente);
                } else {
                    mycat = new Catalogo();
                    mycat.setIdEmpresa(this.empresa);
                }

                mycat.setNombreArchivo(nombreOriginal);
                mycat.setRutaArchivo(pathAbsolutoNuevo.toString());
                mycat.setExclusivo(this.catalogoExclusivo);
                mycat.setOferta(this.catalogoOferta);
                mycat.setFechaCreacion(new Date());
                mycat.setActivo(Boolean.TRUE);

                if (catalogoExistente == null) {
                    em.persist(mycat);
                }

                em.flush();
                uTx.commit();

                this.catalogoExclusivo = false;
                this.catalogoOferta = false;
                String tipoTexto = this.catalogoExclusivo ? "Exclusivo" : "Público";
                FacesUtil.addSuccessMessage(null, "El catálogo (" + tipoTexto + ") se ha actualizado correctamente.", "");

            } catch (Exception e) {
                try {
                    if (uTx != null && uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                        uTx.rollback();
                    }
                } catch (Exception ex) {
                    // Log de rollback
                }
                FacesUtil.addErrorMessage(null, "Error", "No se pudo procesar y reemplazar el archivo.");
            }
        }
    }

    public String getLinkCatalogo() {
        try {
            String payload = this.empresa.getIdEmpresa() + "|" + "0";
            String tokenUnico = EncryptDecryptUtil.encriptar(payload);

            return "visor.xhtml?c=" + tokenUnico;
        } catch (Exception ex) {
            return "visor.xhtml";
        }
    }

    public String getLinkCatalogoPrivado() {
        try {
            String payload = this.empresa.getIdEmpresa() + "|" + "1";
            String tokenUnico = EncryptDecryptUtil.encriptar(payload);

            return "visor.xhtml?c=" + tokenUnico;
        } catch (Exception ex) {
            return "visor.xhtml";
        }
    }

    public String getLinkCatalogoOferta() {
        try {
            String payload = this.empresa.getIdEmpresa() + "|" + "2";
            String tokenUnico = EncryptDecryptUtil.encriptar(payload);

            return "visor.xhtml?c=" + tokenUnico;
        } catch (Exception ex) {
            return "visor.xhtml";
        }
    }

    public void onCloseDialogoProducto(Boolean usaListenerEntrada, String formId) {
        PrimeFaces.Ajax ajax = PrimeFaces.current().ajax();
        if (Boolean.TRUE.equals(usaListenerEntrada)) {
            entradaBean.cambio_marca();
            ajax.update("@(.actualizar-producto)");
        } else {
            limpiarProducto();
            if (formId != null && !formId.isBlank()) {
                ajax.update(":" + formId + ":dtProducto");
            }
            ajax.update("@(.actualizar-producto)");
        }
    }

    public void onCloseMaterialColor(Boolean usaListenerEntrada) {
        cargarProductoColorTipoMaterial();
        if (Boolean.TRUE.equals(usaListenerEntrada)) {
            entradaBean.cambio_producto();
        }
        PrimeFaces.current().ajax().update("@(.subtabla)", "dtColorMaterialCons");
    }

    public void onCloseMarca(Boolean usaListenerEntrada) {
        if (Boolean.TRUE.equals(usaListenerEntrada)) {
            entradaBean.cargar_marcas();
        } else {
            cargar_catalogo_marca();
        }
        PrimeFaces.current().ajax().update("@(.actualizar-marca)");
    }
}
