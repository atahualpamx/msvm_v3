package com.misistemavendemas.filter;

import org.omnifaces.cdi.viewscope.ViewScopeManager;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;

public class ViewScopeUnloadFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;

        // Este filtro es el primero de la cadena y isUnloadRequest lee parámetros: si no se fija antes la codificación,
        // el contenedor ya no puede aplicar UTF-8 y los textos con acentos/ñ de los formularios se decodifican mal.
        if (httpRequest.getCharacterEncoding() == null) {
            httpRequest.setCharacterEncoding("UTF-8");
        }

        // Si es la petición de descarga automática de OmniFaces, la ignoramos de inmediato
        if (ViewScopeManager.isUnloadRequest(httpRequest)) {
            // Terminamos la ejecución sin pasarla al FacesServlet para evitar el NullPointerException
            return; 
        }

        chain.doFilter(request, response);
    }
}