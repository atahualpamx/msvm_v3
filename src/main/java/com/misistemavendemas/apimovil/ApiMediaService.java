package com.misistemavendemas.apimovil;

import com.misistemavendemas.entities.Usuario;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import jakarta.ejb.Stateless;
import javax.imageio.ImageIO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Imágenes para la app: foto de producto y logo de la empresa. Siempre de la empresa del usuario del token.
 * Se reducen al tamaño pedido (la app no necesita la foto original) y se entregan con ETag para que la app las cachee.
 */
@Stateless
public class ApiMediaService {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    /** Imagen ya lista para enviar. */
    public static final class Imagen {
        public final byte[] datos;
        public final String tipo;
        public final String etag;

        Imagen(byte[] datos, String tipo, String etag) {
            this.datos = datos;
            this.tipo = tipo;
            this.etag = etag;
        }
    }

    public Imagen productoImagen(Usuario u, int idProducto, int maxPx) {
        List<Object[]> l = em.createQuery("SELECT p.imagen, p.mimetype FROM Producto p WHERE p.idProducto = :id "
                + "AND p.idEmpresa.idEmpresa = :e", Object[].class)
                .setParameter("id", idProducto).setParameter("e", u.getIdEmpresa().getIdEmpresa()).setMaxResults(1).getResultList();
        if (l.isEmpty() || !(l.get(0)[0] instanceof byte[])) {
            throw new ApiException(404, "sin_imagen", "El producto no tiene imagen");
        }
        return preparar((byte[]) l.get(0)[0], maxPx, false);
    }

    public Imagen logoEmpresa(Usuario u, int maxPx) {
        List<byte[]> l = em.createQuery("SELECT e.logoEmpresa FROM Empresa e WHERE e.idEmpresa = :e", byte[].class)
                .setParameter("e", u.getIdEmpresa().getIdEmpresa()).setMaxResults(1).getResultList();
        if (l.isEmpty() || l.get(0) == null) {
            throw new ApiException(404, "sin_imagen", "La empresa no tiene logotipo");
        }
        return preparar(l.get(0), maxPx, true);
    }

    // ------------------------------------------------------------------ proceso

    static Imagen preparar(byte[] crudo, int maxPx, boolean conservarTransparencia) {
        byte[] b = desdeBase64SiAplica(crudo);
        String tipo = tipoPorFirma(b);
        if (tipo == null) {
            throw new ApiException(404, "sin_imagen", "Formato de imagen no reconocido");
        }
        maxPx = Math.max(64, Math.min(1024, maxPx));
        byte[] salida = b;
        String tipoSalida = tipo;
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(b));
            if (img != null) {
                int w = img.getWidth();
                int h = img.getHeight();
                double esc = Math.min(1.0, (double) maxPx / Math.max(w, h));
                boolean alfa = img.getColorModel().hasAlpha() && conservarTransparencia;
                if (esc < 1.0 || (img.getColorModel().hasAlpha() && !alfa)) {
                    int nw = Math.max(1, (int) Math.round(w * esc));
                    int nh = Math.max(1, (int) Math.round(h * esc));
                    BufferedImage r = new BufferedImage(nw, nh, alfa ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = r.createGraphics();
                    try {
                        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                        if (!alfa) {
                            g.setColor(java.awt.Color.WHITE);
                            g.fillRect(0, 0, nw, nh);
                        }
                        g.drawImage(img, 0, 0, nw, nh, null);
                    } finally {
                        g.dispose();
                    }
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    if (ImageIO.write(r, alfa ? "png" : "jpg", bos)) {
                        salida = bos.toByteArray();
                        tipoSalida = alfa ? "image/png" : "image/jpeg";
                    }
                }
            }
        } catch (Exception | Error e) {
            // si no se puede reducir (formato raro, memoria), se entrega la original solo si es razonable
            if (b.length > 2_000_000) {
                throw new ApiException(404, "sin_imagen", "Imagen no disponible");
            }
        }
        return new Imagen(salida, tipoSalida, etag(salida, maxPx));
    }

    /** Algunas filas antiguas guardan la imagen como texto Base64 (con o sin prefijo data:). */
    static byte[] desdeBase64SiAplica(byte[] b) {
        if (b == null || b.length < 16 || tipoPorFirma(b) != null) {
            return b;
        }
        try {
            String s = new String(b, StandardCharsets.US_ASCII).trim();
            int coma = s.indexOf("base64,");
            if (coma >= 0) {
                s = s.substring(coma + 7);
            }
            return Base64.getMimeDecoder().decode(s);
        } catch (IllegalArgumentException e) {
            return b;
        }
    }

    static String tipoPorFirma(byte[] b) {
        if (b == null || b.length < 12) {
            return null;
        }
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8) {
            return "image/jpeg";
        }
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F') {
            return "image/gif";
        }
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private static String etag(byte[] datos, int maxPx) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-1").digest(datos);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(String.format("%02x", h[i]));
            }
            return sb.append('-').append(maxPx).toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return datos.length + "-" + maxPx;
        }
    }
}
