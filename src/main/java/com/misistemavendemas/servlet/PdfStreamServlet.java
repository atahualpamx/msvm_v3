package com.misistemavendemas.servlet;

import com.misistemavendemas.entities.Catalogo;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/dynamic/catalogo.pdf")
public class PdfStreamServlet extends HttpServlet {
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    private static final Logger LOG = Logger.getLogger(PdfStreamServlet.class.getCanonicalName());
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer idEmpresa = null;
        boolean esExclusivo = false;
        boolean esOferta = false;
        String tokenCifrado = request.getParameter("c");

        if (tokenCifrado != null) {
            String descifrado = EncryptDecryptUtil.desencriptar(tokenCifrado.replace(" ", "+"));
            String[] partes = descifrado == null ? new String[0] : descifrado.split("\\|");
            if (partes.length < 2) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parámetros inválidos");
                return;
            }
            try {
                idEmpresa = Integer.parseInt(partes[0]);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parámetros inválidos");
                return;
            }
            esExclusivo = "1".equals(partes[1]);
            esOferta = "2".equals(partes[1]);
        }

        if (idEmpresa == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parámetros inválidos");
            return;
        }

        Empresa empresa = em.find(Empresa.class, idEmpresa);
        List<Catalogo> resultados = em.createQuery(
                "SELECT c FROM Catalogo c WHERE c.idEmpresa = :idEmpresa AND c.activo = true AND c.exclusivo = :exclusivo AND c.oferta = :oferta", Catalogo.class)
                .setParameter("idEmpresa", empresa)
                .setParameter("exclusivo", esExclusivo)
                .setParameter("oferta", esOferta)
                .getResultList();

        Catalogo catalogo = resultados.isEmpty() ? null : resultados.get(0);

        if (catalogo == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Catálogo no encontrado");
            return;
        }

        // 1. Obtener y normalizar la ruta guardada en Base de Datos
        String rutaRelativa = catalogo.getRutaArchivo(); // ej: "noimg-575x380.png" o "/12/archivo.pdf"
        String rutaNormalizada = rutaRelativa.replace("\\", "/");
        if (rutaNormalizada.contains("..")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Ruta inválida");
            return;
        }
        if (!rutaNormalizada.startsWith("/")) {
            rutaNormalizada = "/" + rutaNormalizada;
        }

        // 2. Construir la URL del recurso apuntando al alias /files/ servido por Nginx
        String urlPublicaNginx = "/files" + rutaNormalizada;
        
        String pathFileBase = urlPublicaNginx.replace(MyUtil.getVariableAmbiente("path_file"),"/");
        response.setHeader("Accept-Ranges", "bytes");
        response.setHeader("Access-Control-Expose-Headers", "Content-Range, Content-Length, Accept-Ranges");
        // 3. Redirigir al navegador para que Nginx sirva el PDF/recurso directamente desde disco
        response.sendRedirect(pathFileBase);
    }
}
