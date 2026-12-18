package com.misistemavendemas.servlet;

import com.misistemavendemas.util.MyUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 *
 * @author AtahualpaMx
 */
@WebServlet(name = "fotopath", urlPatterns = {"/fotopath"})
public class FotoPathServlet extends HttpServlet {
    /**
     * Processes requests for both HTTP <code>GET</code> and <code>POST</code>
     * methods.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
    }

    // <editor-fold defaultstate="collapsed" desc="HttpServlet methods. Click on the + sign on the left to edit the code.">
    /**
     * Handles the HTTP <code>GET</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. Obtener el parámetro de la solicitud
        String imagepath = request.getParameter("imagepath");
        String rutaRelativa = (imagepath != null) ? imagepath.trim() : "";

        // 2. Verificar si la imagen existe en el sistema de archivos local
        Path IMAGE_DIR = Paths.get(rutaRelativa);
        File imageFile = IMAGE_DIR.toFile();

        String urlFinalNginx;

        if (!rutaRelativa.isEmpty() && imageFile.exists() && !imageFile.isDirectory()) {
            // Normalizar la ruta a formato web
            String rutaLimpia = rutaRelativa.replace("\\", "/");
            if (!rutaLimpia.startsWith("/")) {
                rutaLimpia = "/" + rutaLimpia;
            }
            urlFinalNginx = "/files" + rutaLimpia;
        } else {
            // Fallback a la imagen por defecto servida directamente por Nginx
            urlFinalNginx = "/files/noimg-575x380.png";
        }

        // 3. Redirigir al cliente hacia Nginx (Zero-RAM allocation en Payara)
        response.sendRedirect(urlFinalNginx);
    }

    /**
     * Handles the HTTP <code>POST</code> method.
     *
     * @param request servlet request
     * @param response servlet response
     * @throws ServletException if a servlet-specific error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    /**
     * Returns a short description of the servlet.
     *
     * @return a String containing servlet description
     */
    @Override
    public String getServletInfo() {
        return "Short description";
    }// </editor-fold>

}