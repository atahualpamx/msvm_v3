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
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.Serializable;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.faces.context.ExternalContext;
import javax.imageio.ImageIO;
import jakarta.persistence.EntityManager;
import com.misistemavendemas.entities.Producto;
import java.awt.Graphics2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Iterator;
import jakarta.annotation.Resource;
import javax.imageio.IIOImage;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.UserTransaction;
import org.apache.commons.io.FilenameUtils;
import org.apache.tika.mime.MimeType;
import org.apache.tika.mime.MimeTypes;

/**
 *
 * @author fgarcia
 */
public class TaskResizeImages implements Serializable {

    Timer timer;
    ExternalContext ec;
    Producto producto;
    int cont = 0;
    private static final Logger LOG = Logger.getLogger(TaskResizeImages.class.getCanonicalName());

    public TaskResizeImages() {
    }

    public static byte[] optimizarImagen(byte[] bytesOriginales, int maxAncho, int maxAlto, float calidad, String mimeType) {
        try (InputStream is = new ByteArrayInputStream(bytesOriginales)) {
            BufferedImage imgOriginal = ImageIO.read(is);
            if (imgOriginal == null) {
                return bytesOriginales; // Si no se puede leer, retornamos los bytes intactos[cite: 1]
            }

            int anchoOriginal = imgOriginal.getWidth();
            int altoOriginal = imgOriginal.getHeight();

            int nuevoAncho = anchoOriginal;
            int nuevoAlto = altoOriginal;

            // Calcular proporciones si excede el máximo permitido
            if (anchoOriginal > maxAncho || altoOriginal > maxAlto) {
                double ratio = Math.min((double) maxAncho / anchoOriginal, (double) maxAlto / altoOriginal);
                nuevoAncho = (int) (anchoOriginal * ratio);
                nuevoAlto = (int) (altoOriginal * ratio);
            }

            // Determinar el formato de escritura basado en el MIME type (e.g. "image/png" -> "png")
            boolean esPng = mimeType != null && mimeType.toLowerCase().contains("png");
            String formatoEscritura = esPng ? "png" : "jpg";

            // Si tiene transparencia o es PNG, usamos ARGB para no perder transparencia ni pintar fondo negro
            boolean tieneAlfa = imgOriginal.getColorModel().hasAlpha() || esPng;
            int tipoImagen = tieneAlfa ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;

            BufferedImage imgEscalada = new BufferedImage(nuevoAncho, nuevoAlto, tipoImagen);
            Graphics2D g2d = imgEscalada.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.drawImage(imgOriginal, 0, 0, nuevoAncho, nuevoAlto, null);
            g2d.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            // Obtener el ImageWriter correspondiente usando el MIME Type directamente o por nombre de formato
            ImageWriter writer = null;
            if (mimeType != null && !mimeType.isEmpty()) {
                Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType(mimeType);
                if (writers.hasNext()) {
                    writer = writers.next();
                }
            }

            // Fallback en caso de que el MIME type no entregue un writer directo
            if (writer == null) {
                writer = ImageIO.getImageWritersByFormatName(formatoEscritura).next();
            }

            try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                writer.setOutput(ios);
                ImageWriteParam param = writer.getDefaultWriteParam();

                // La compresión por calidad float se aplica en JPG (PNG usa compresión sin pérdida por defecto)
                if (!esPng && param.canWriteCompressed()) {
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(calidad);
                }

                writer.write(null, new IIOImage(imgEscalada, null, null), param);
            } finally {
                writer.dispose();
            }

            byte[] bytesComprimidos = baos.toByteArray();
            LOG.log(Level.INFO, "Imagen ({0}) reducida de {1}x{2} a {3}x{4}. Peso original: {5} KB. Peso final: {6} KB",
                    new Object[]{mimeType, anchoOriginal, altoOriginal, nuevoAncho, nuevoAlto, bytesOriginales.length / 1024, bytesComprimidos.length / 1024});

            return bytesComprimidos;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al optimizar la imagen: {0}", e.getMessage());
            return bytesOriginales;
        }
    }

    public TaskResizeImages(ExternalContext ec, Producto producto) {
        this.ec = ec;
        this.producto = producto;
        timer = new Timer();
        //timer.schedule(new EscalarImagen(), 1000, 20000);
        timer.schedule(new EscalarImagenNoDb(), 1000, 20000);
    }

    public void TaskResizeImagesNoDb(ExternalContext ec, Producto producto) {
        this.ec = ec;
        this.producto = producto;
        timer = new Timer();
        timer.schedule(new EscalarImagenNoDb(), 1000, 20000);
    }

    //Tarea1: Muestra el valor de un contador y lo incrementa
    //cuando el contador llega a 10 se desplanifica la tarea    
    class EscalarImagen extends TimerTask {

        @PersistenceContext(unitName = "amx-corePU")
        private EntityManager em;
        @Resource
        private UserTransaction uTx;
        private final Logger LOG = Logger.getLogger(EscalarImagen.class.getCanonicalName());

        public void run() {
            LOG.log(Level.INFO, "*** INICIA AJUSTE DE IMAGEN ***");
            try {
                if (producto != null && producto.getImagen() != null) {
                    if (!em.getTransaction().isActive()) {
                        em.getTransaction().begin();
                    }

                    MimeType mt = MimeTypes.getDefaultMimeTypes().forName(producto.getMimetype());
                    String nombreArchivo = String.valueOf(producto.getIdProducto()) + mt.getExtension();

                    File file = new File(ec.getRealPath("tmp"), nombreArchivo);

                    // Usar directamente los bytes del producto sin decodificar Base64
                    byte[] bytesRaw = producto.getImagen();
                    try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(file))) {
                        writer.write(bytesRaw);
                        writer.flush();
                    }

                    BufferedImage image = ImageIO.read(file);
                    int ancho = image.getWidth();
                    int alto = image.getHeight();

                    int anchoOptimo = Math.toIntExact(ancho - Math.round(ancho * 0.60));
                    int altoOptimo = Math.toIntExact(alto - Math.round(alto * 0.60));
                    BufferedImage resized;

                    if (anchoOptimo > 800 || altoOptimo > 600 || altoOptimo > 800 || anchoOptimo > 600) {
                        resized = MyUtil.getScaledInstance(image, anchoOptimo, altoOptimo,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR, true);
                    } else {
                        resized = MyUtil.getScaledInstance(image, ancho, alto,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR, true);
                    }

                    File out = new File(ec.getRealPath("tmp"), file.getName());
                    String extension = FilenameUtils.getExtension(file.getName()).replace(".", "");
                    ImageIO.write(resized, extension, out);

                    // Leer directamente los bytes sin codificar a Base64
                    byte[] bytesArray = new byte[(int) out.length()];
                    try (FileInputStream fis = new FileInputStream(out)) {
                        fis.read(bytesArray);
                    }

                    producto.setImagen(bytesArray);
                    em.merge(producto);
                    uTx.commit();

                    out.delete();

                    LOG.log(Level.INFO, " :: tamaño actual Imagen: {0} :: tamaño original: {1} x {2} :: tamaño actual: {3} x {4}",
                            new Object[]{file.getName(), image.getWidth(), image.getHeight(), resized.getWidth(), resized.getHeight()});
                }
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurrió un error: {0}", ee.getMessage());
                this.cancel();

                try {
                    uTx.rollback();
                } catch (Exception ex) {
                }
            }

            LOG.log(Level.INFO, "*** FIN DE AJUSTE DE IMAGEN ***");
        }
    }

    class EscalarImagenNoDb extends TimerTask {

        private final Logger LOG = Logger.getLogger(EscalarImagen.class.getCanonicalName());

        @Override
        public void run() {
            LOG.log(Level.INFO, "*** INICIA AJUSTE DE IMAGEN ***");
            try {
                if (producto != null && producto.getImagen() != null) {

                    // Leer bytes directos sin decodificar Base64
                    byte[] bytesRaw = producto.getImagen();
                    ByteArrayInputStream bais = new ByteArrayInputStream(bytesRaw);
                    BufferedImage originalImage = ImageIO.read(bais);
                    bais.close();

                    if (originalImage != null) {
                        int anchoOriginal = originalImage.getWidth();
                        int altoOriginal = originalImage.getHeight();

                        int maxAncho = 800;
                        int maxAlto = 800;

                        if (anchoOriginal > maxAncho || altoOriginal > maxAlto) {
                            double ratio = Math.min((double) maxAncho / anchoOriginal, (double) maxAlto / altoOriginal);
                            int nuevoAncho = (int) (anchoOriginal * ratio);
                            int nuevoAlto = (int) (altoOriginal * ratio);

                            BufferedImage resized = MyUtil.getScaledInstance(originalImage, nuevoAncho, nuevoAlto,
                                    RenderingHints.VALUE_INTERPOLATION_BILINEAR, true);

                            MimeType mt = MimeTypes.getDefaultMimeTypes().forName(producto.getMimetype());
                            String nombreArchivo = producto.getImagenArchivo() != null
                                    ? producto.getImagenArchivo() : producto.getIdProducto() + mt.getExtension();

                            File out = new File(ec.getRealPath("tmp"), nombreArchivo);
                            String extension = FilenameUtils.getExtension(out.getName()).replace(".", "");
                            if (extension.isEmpty()) {
                                extension = "jpg";
                            }

                            ImageIO.write(resized, extension, out);

                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            ImageIO.write(resized, extension, baos);
                            byte[] bytesResized = baos.toByteArray();
                            baos.close();

                            // Guardar los bytes directamente
                            producto.setImagen(bytesResized);

                            LOG.log(Level.INFO, " :: Imagen Optimizada: {0} :: De: {1}x{2} A: {3}x{4}",
                                    new Object[]{out.getName(), anchoOriginal, altoOriginal, nuevoAncho, nuevoAlto});
                        }
                    }
                }
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurrió un error al escalar la imagen: {0}", ee.getMessage());
                this.cancel();
            }
            LOG.log(Level.INFO, "*** FIN DE AJUSTE DE IMAGEN ***");
        }
    }
}
