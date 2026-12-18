package com.misistemavendemas.servlet;

import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Redirige a la imagen servida por Nginx (/files). La ruta llega cifrada y, aun descifrada,
 * solo se acepta si queda dentro del directorio base configurado en path_file.
 */
@WebServlet(name = "foto", urlPatterns = {"/foto"})
public class FotoServlet extends HttpServlet {

    private static final String IMAGEN_POR_DEFECTO = "/files/noimg-575x380.png";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(resolverUrl(request.getParameter("imagepath")));
    }

    private String resolverUrl(String imagepathCifrado) {
        try {
            if (imagepathCifrado == null || imagepathCifrado.trim().isEmpty()) {
                return IMAGEN_POR_DEFECTO;
            }
            String relativa = EncryptDecryptUtil.desencriptar(imagepathCifrado.replace(" ", "+"));
            if (relativa == null || relativa.isEmpty() || relativa.indexOf('\0') >= 0) {
                return IMAGEN_POR_DEFECTO;
            }
            Path base = Paths.get(MyUtil.getVariableAmbiente("path_file")).toAbsolutePath().normalize();
            Path destino = base.resolve(relativa.replace('\\', '/').replaceFirst("^/+", "")).normalize();
            if (!destino.startsWith(base) || !Files.isRegularFile(destino)) {
                return IMAGEN_POR_DEFECTO;
            }
            String rel = base.relativize(destino).toString().replace('\\', '/');
            return new URI(null, null, "/files/" + rel, null).getRawPath();
        } catch (Exception e) {
            return IMAGEN_POR_DEFECTO;
        }
    }
}
