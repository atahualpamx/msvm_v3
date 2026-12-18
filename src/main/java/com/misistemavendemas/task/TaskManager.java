/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.util.MyUtil;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.faces.context.ExternalContext;
import javax.imageio.ImageIO;
import jakarta.persistence.EntityManager;
import com.misistemavendemas.entities.Empresa;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import jakarta.persistence.TypedQuery;
import org.apache.commons.io.FilenameUtils;

/**
 *
 * @author fgarcia
 */
public class TaskManager {
    Timer timer;
    ExternalContext ec;
    EntityManager em;
    int cont = 0;
    Empresa empresa;
    

    public TaskManager() {
    }

    public TaskManager(ExternalContext ec, Empresa empresa, EntityManager em) {
        this.ec = ec;
        this.em = em;
        // Hilo "daemon" y con nombre: no debe impedir el apagado/redespliegue del servidor
        timer = new Timer("amx-tareas-empresa-" + (empresa == null ? "x" : empresa.getIdEmpresa()), true);
        this.empresa = empresa;
        timer.schedule(new VerificarImagenes(), 1000, 10000);
        timer.schedule(new VerificarImagenesCatalogo(), 1000, 10000);
    }

    /** Detiene las tareas periódicas (al terminar la sesión). */
    public void detener() {
        if (timer != null) {
            timer.cancel();
        }
    }

    //Tarea1: Muestra el valor de un contador y lo incrementa
    //cuando el contador llega a 10 se desplanifica la tarea
    class VerificarImagenes extends TimerTask {
        private final Logger LOG = Logger.getLogger(VerificarImagenes.class.getCanonicalName());
        @Override
        public void run() {
            /**
             * Codigo aqui
             */
            LOG.log(Level.INFO, "*** INICIA LA TAREA VERIFICAR IMAGENES ***");
            try {
                LOG.log(Level.INFO, "*** Lectura de la tabla Empresa ***");

                if (empresa != null) {
                    /**
                     * Se verifica si los archivos existen *
                     */
                    
                    /** Se inicia la verificación del logo **/
                    String path_file = MyUtil.getVariableAmbiente("path_file");
                    Path path = Path.of(path_file, String.valueOf(empresa.getIdEmpresa()), empresa.getLogoArchivo());
                    
                    if (empresa.getLogoArchivo() != null && !empresa.getLogoArchivo().equals("")) {
                        File file = path.toFile();
                        if (!file.exists()) {
                            if (Files.notExists(path.getParent())) {
                                try {
                                    // Crear las carpetas necesarias
                                    Files.createDirectories(path.getParent());
                                    LOG.log(Level.INFO, "El archivo {0} no existe, se procede a crearlo", empresa.getLogoArchivo());
                                    
                                    // Escribir directamente los bytes del logo sin decodificar Base64
                                    byte[] bytesRaw = empresa.getLogoEmpresa();
                                    try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(path.toFile()))) {
                                        writer.write(bytesRaw);
                                        writer.flush();
                                    }
                                    LOG.log(Level.INFO, "El archivo {0} se creó satisfactoriamente", path.getFileName().toString());
                                } catch (IOException e) {
                                    LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea: {0} TaskManager VerificarImagenes", e.getMessage());
                                }
                            } else {
                                LOG.log(Level.INFO, "El archivo {0} no existe, se procede a crearlo", empresa.getLogoArchivo());
                                
                                // Escribir directamente los bytes del logo sin decodificar Base64
                                byte[] bytesRaw = empresa.getLogoEmpresa();
                                try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(path.toFile()))) {
                                    writer.write(bytesRaw);
                                    writer.flush();
                                }
                                LOG.log(Level.INFO, "El archivo {0} se creó satisfactoriamente", path.getFileName().toString());
                            }
                        }
                    }
                    LOG.log(Level.INFO, "*** FIN DE LA TAREA ***");
                }
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea: {0} TaksManager VerificarImagenes", ee.getMessage());
                this.cancel();
            }
        }
    }

    class VerificarImagenesCatalogo extends TimerTask {
        private final Logger LOG = Logger.getLogger(VerificarImagenesCatalogo.class.getCanonicalName());
        @Override
        public void run() {
            LOG.log(Level.INFO, "*** INICIA LA TAREA IMAGENES CATALOGOS ***");
            try {
                // 1. Consultar únicamente IDs y Nombres de archivo (Sin cargar los bytes heavy a memoria)
                // Se filtran los registros con imagenArchivo nulo o vacío para evitar el error en Path.of
                TypedQuery<Object[]> queryMeta = em.createQuery(
                        "SELECT p.idProducto, p.imagenArchivo "
                        + "FROM Producto p "
                        + "WHERE p.baja = false "
                        + "  AND p.idEmpresa = :idEmpresa "
                        + "  AND p.imagen IS NOT NULL "
                        + "  AND p.imagenArchivo IS NOT NULL "
                        + "  AND TRIM(p.imagenArchivo) <> ''", Object[].class);

                queryMeta.setParameter("idEmpresa", empresa);
                List<Object[]> lstMetadatos = queryMeta.getResultList();

                LOG.log(Level.INFO, "Registros a verificar: {0}", lstMetadatos.size());

                String pathBase = MyUtil.getVariableAmbiente("path_file");
                Path directorioProductos = Path.of(pathBase, String.valueOf(empresa.getIdEmpresa()), "productos");

                // Asegurar que el directorio de destino exista una sola vez fuera del bucle
                if (Files.notExists(directorioProductos)) {
                    Files.createDirectories(directorioProductos);
                }

                for (Object[] meta : lstMetadatos) {
                    Integer idProducto = (Integer) meta[0];
                    String nombreArchivo = (String) meta[1];

                    Path pathImagen = directorioProductos.resolve(nombreArchivo);

                    // 2. Solo ir a la BD a traer el binario (BLOB) SI Y SOLO SI el archivo NO existe físicamente
                    if (Files.notExists(pathImagen)) {
                        LOG.log(Level.INFO, "Descargando e imprimiendo imagen faltante: {0}", nombreArchivo);

                        TypedQuery<byte[]> queryBytes = em.createQuery(
                                "SELECT p.imagen FROM Producto p WHERE p.idProducto = :idProducto", byte[].class);
                        queryBytes.setParameter("idProducto", idProducto);

                        byte[] bytesImagen = queryBytes.getSingleResult();
                        if (bytesImagen != null && bytesImagen.length > 0) {
                            // Escribir directamente el arreglo binario byte[] en disco sin decodificar Base64
                            Files.write(pathImagen, bytesImagen);
                            LOG.log(Level.INFO, "Archivo {0} creado exitosamente.", nombreArchivo);
                        }
                    }
                }
                LOG.log(Level.INFO, "*** FIN DE LA TAREA CATALOGOS ***");
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Error en TaskManager VerificarImagenesCatalogo", ee);
            } finally {
                this.cancel(); // Desplanificar la tarea
            }
        }
    }

    class EscalarImagen extends TimerTask {

        private final Logger LOG = Logger.getLogger(EscalarImagen.class.getCanonicalName());

        public void run() {
            /**
             * Codigo aqui
             */
            LOG.log(Level.INFO, "*** INICIA LA TAREA ESCALAR IMAGEN ***");
            try {
                /* Se lee el archivo de imágenes **/
                File dir = new File(ec.getRealPath("contracts/resources/imagcat"));
                if (dir.exists()) {
                    File[] archivos = dir.listFiles();

                    for (File in : archivos) {
                        BufferedImage image = ImageIO.read(in);
                        BufferedImage resized = MyUtil.getScaledInstance(image, 800, 600, RenderingHints.VALUE_INTERPOLATION_BILINEAR, true);
                        File out = new File(ec.getRealPath("contracts/resources/imagcat"), in.getName());
                        String extension = FilenameUtils.getExtension(in.getName());
                        extension = extension.replace(".", "");
                        ImageIO.write(resized, extension, out);
                        LOG.log(Level.INFO, " :: tama\u00f1o actual Imagen: {0} :: tama\u00f1o original: {1} x {2} :: tama\u00f1o actual: {3} x {4}", new Object[]{in.getName(), image.getWidth(), image.getHeight(), resized.getWidth(), resized.getHeight()});
                    }
                }
                LOG.log(Level.INFO, "*** FIN DE LA TAREA 2 ***");
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea 2: {0} TaskManager Escalar Imagen", ee.getMessage());
                this.cancel();
            }
        }

    }
}