package com.misistemavendemas.util;

import com.misistemavendemas.entities.Servicio;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;

/**
 * Descarga de reportes de JasperReports Server.
 *
 * Las credenciales se envían en el encabezado Authorization (HTTP Basic) y no en la URL,
 * para que no queden registradas en los logs de acceso del servidor de reportes ni de proxies.
 */
public final class ReporteUtil {

    private static final int TIMEOUT_CONEXION = 20000;
    private static final int TIMEOUT_LECTURA = 120000;

    private ReporteUtil() {
    }

    /** Codifica un valor para usarlo como parámetro en la URL del reporte. */
    public static String param(Object valor) {
        try {
            return URLEncoder.encode(valor == null ? "" : String.valueOf(valor), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Descarga el reporte y lo guarda en {@code destino}. */
    public static void descargar(String url, Servicio serv, Path destino) throws IOException {
        HttpURLConnection con = abrirConexion(url, serv);
        try (InputStream in = con.getInputStream()) {
            Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            con.disconnect();
        }
    }

    /** Descarga el reporte completo en memoria. */
    public static byte[] leer(String url, Servicio serv) throws IOException {
        HttpURLConnection con = abrirConexion(url, serv);
        try (InputStream in = con.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            con.disconnect();
        }
    }

    private static HttpURLConnection abrirConexion(String url, Servicio serv) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(TIMEOUT_CONEXION);
        con.setReadTimeout(TIMEOUT_LECTURA);
        con.setRequestMethod("GET");
        String credenciales = serv.getApikey()+ ":" + serv.getApisecret();
        con.setRequestProperty("Authorization",
                "Basic " + Base64.getEncoder().encodeToString(credenciales.getBytes(StandardCharsets.UTF_8)));
        int codigo = con.getResponseCode();
        if (codigo != HttpURLConnection.HTTP_OK) {
            con.disconnect();
            throw new IOException("El servidor de reportes respondió HTTP " + codigo);
        }
        return con;
    }
}
