package com.misistemavendemas.util;

/** Escapado de datos de usuario para HTML y para cadenas JavaScript. */
public final class HtmlUtil {

    private HtmlUtil() {
    }

    /** Escapa &, <, >, comillas y apóstrofo para incluir texto dentro de HTML. */
    public static String escapeHtml(Object valor) {
        if (valor == null) {
            return "";
        }
        String s = String.valueOf(valor);
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#x27;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Escapa un valor para ponerlo entre comillas simples o dobles en JavaScript (no para HTML). */
    public static String escapeJs(Object valor) {
        if (valor == null) {
            return "";
        }
        String s = String.valueOf(valor);
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 0x20 || c == '\'' || c == '"' || c == '\\' || c == '<' || c == '>' || c == '&' || c == '/'
                    || c == ' ' || c == ' ') {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Texto seguro para meter en HTML que a su vez va dentro de una cadena JavaScript. */
    public static String escapeHtmlEnJs(Object valor) {
        return escapeJs(escapeHtml(valor));
    }
}
