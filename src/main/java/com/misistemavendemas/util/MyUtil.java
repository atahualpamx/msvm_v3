package com.misistemavendemas.util;

/**
 *
 * @author atahualpa
 */
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import static java.lang.System.out;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import javax.swing.ImageIcon;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.EntradaProducto;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.security.SecureRandom;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.codec.binary.Base64;
import org.primefaces.model.file.UploadedFile;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Arrays;
import java.util.UUID;
import jakarta.faces.context.ExternalContext;

public class MyUtil {

    public static String limitStr(String myStr, int maxLength) {
        return (myStr == null ? null : (myStr.length() <= maxLength ? myStr : myStr.substring(0, maxLength)));
    }

    public static void setViewVar(String key, Object varValor) {
        FacesContext.getCurrentInstance().getViewRoot().getViewMap().put(key, varValor);
    }

    public static Object getViewVar(String key) {
        return FacesContext.getCurrentInstance().getViewRoot().getViewMap().get(key);
    }

    // Regresa una fecha java-Date, para usarla: se pasa el String, formato y valor default
    // Ej. Date fecha = fechaStringToJava( "17-12-2011 18:45:01", "dd-MM-yyyy HH:mm:ss", null );
    // o   Date fecha = fechaStringToJava( "17/12/2011", "dd/MM/yyyy", Calendar.getInstance().getTime() );
    // o   Date fecha = fechaStringToJava( "20120426", "yyyyMMdd", null );
    /**
     * Método que convierte una cadena de texto en una fecha de tipo
     * java.util.Date Ej.Date fecha = fechaStringToJava( "17/12/2011",
     * "dd/MM/yyyy", Calendar.getInstance().getTime() );
     *
     * @param fechaString valor a convertir
     * @param format valor del formato que tomará la fecha
     * @param defValue valor por default a regresar en caso de problemas P.E.
     * "null"
     * @return
     */
    public static java.util.Date fechaStringToJava(String fechaString, String format, java.util.Date defValue) { // P.E. "yyyy/MM/dd", "dd/MM/yyyy" , "dd/MM/yyyy HH:mm:ss"
        java.util.Date fechaJava = null;
        try {
            DateFormat dateFormat = new SimpleDateFormat(format);
            fechaJava = dateFormat.parse(fechaString);
        } catch (ParseException e) {
            fechaJava = defValue;
        } catch (Exception ex) {
            fechaJava = defValue;
        }
        return fechaJava;
    }

    /**
     * Método que convierte una cadena de texto en una fecha de tipo
     * java.util.Date, el formato por default es yyyyMMdd, y en caso de
     * problemas regresa null
     *
     * @param fechaString valor a convertir
     * @return
     */
    public static java.util.Date fechaStringToJavaAMD(String fechaString) {
        return fechaStringToJava(fechaString, "yyyyMMdd", null);
    }

    /**
     * Método que convierte una fecha de tipo java.util.Date a cadena de texto,
     *
     * @param fechaJava fecha tipo java a convertir
     * @param formato String del formato que se usa para convertir a String,
     * p.e. "dd/MM/yyyy"
     * @return
     */
    public static String fechaJavaToString(java.util.Date fechaJava, String formato) {
        DateFormat dateFormat = new SimpleDateFormat(formato);
        String fechaString = "";
        try {
            if (fechaJava != null) {
                fechaString = dateFormat.format(fechaJava);
            }
        } catch (Exception Ex) {
            System.out.printf("\n Excepción al formatear fecha : %s", Ex.getMessage());
            return "";
        }
        return fechaString;
    }

    /**
     * Método que convierte una fecha de tipo java.util.Date a cadena de texto,
     * el formato por default es yyyyMMdd
     *
     * @param fechaJava fecha tipo java a convertir
     * @return
     */
    public static String fechaAnhoMesDia(java.util.Date fechaJava) {
        return fechaJavaToString(fechaJava, "yyyyMMdd");
    }

    /**
     * Método que Suma dias NATURALES a una fecha, no importa si son festivos o
     * no o fin de semana
     *
     * @param fechaJava es la fecha a la que se le sumaran los dias
     * @param numDias es un int indicando la cantidad de dias a sumar
     * @return Regresa (java.util.Date) la fecha despues de sumar los dias
     */
    public static java.util.Date sumarDiasNaturales(java.util.Date fechaJava, int numDias) {
        Calendar calendarDate = Calendar.getInstance();
        calendarDate.setTime(fechaJava);
        calendarDate.add(Calendar.DATE, numDias);
        return calendarDate.getTime();
    }       // Fin del metodo

    /**
     * Método que convierte un valor String en un valor de tipo Long
     *
     * @param valorString valor a convertir
     * @param valDefault valor que retornará en caso de ocurrir un error
     * @return
     */
    public static long getLongFromString(String valorString, long valDefault) {
        long valorLong = valDefault;
        try {
            valorLong = Long.parseLong(valorString);
        } catch (NumberFormatException ex) {
            valorLong = valDefault;
        }
        return valorLong;
    }

    /**
     * Método que convierte un valor String en un valor de tipo Double Regresa
     * null si no lo puede convertir
     *
     * @param valorString valor a convertir
     * @return
     */
    public static Double getDoubleFromString(String valorString) {
        Double valorDouble = null;
        try {
            valorDouble = Double.parseDouble(valorString.trim());
        } catch (NumberFormatException ex) {
            valorDouble = null;
        }
        return valorDouble;
    }

    public static boolean isNumeric(String dato) {
        boolean isDouble = false;
        try {
            double valorDouble = Double.parseDouble(dato);
            isDouble = true;
        } catch (NumberFormatException ex) {
            isDouble = false;
        }
        return isDouble;
    }

    public static boolean isEmpty(String dato) {
        boolean isEmpty = true;
        try {
            isEmpty = dato == null || "".equals(dato.trim());
        } catch (Exception ex) {
            isEmpty = true;
        }
        return isEmpty;
    }

    public static String getCadenaAlfanumAleatoria(int longitud) {
        String cadenaAleatoria = "";
        long milis = new java.util.GregorianCalendar().getTimeInMillis();
        Random r = new Random(milis);
        int i = 0;
        while (i <= longitud) {
            char c = (char) r.nextInt(255);
            if ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z')) {
                cadenaAleatoria += c;
                i++;
            }
        }
        return cadenaAleatoria;
    }

    public static String toMD5(String cadena) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("MD5");
        md.update(cadena.getBytes());

        byte byteData[] = md.digest();

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < byteData.length; i++) {
            sb.append(Integer.toString((byteData[i] & 0xff) + 0x100, 16).substring(1));
        }

        return sb.toString();
    }

    public static double round(double value, int places) {
        if (places < 0) {
            throw new IllegalArgumentException();
        }

        BigDecimal bd = new BigDecimal(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    public static Date getZeroTimeDate(Date fecha) {
        Date res = fecha;
        Calendar calendar = Calendar.getInstance();

        calendar.setTime(fecha);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        res = calendar.getTime();

        return res;
    }

    public static String fechaConLetra(Date fecha) {
        String nombreDia = "";
        String nombreMes = "";
        Calendar cal = Calendar.getInstance();
        cal.setTime(fecha);
        int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int month = cal.get(Calendar.MONTH);
        String dayOfMonthStr = String.valueOf(dayOfMonth);

        switch (dayOfWeek) {
            case 1:
                nombreDia = "domingo";
                break;
            case 2:
                nombreDia = "lunes";
                break;
            case 3:
                nombreDia = "martes";
                break;
            case 4:
                nombreDia = "miercoles";
                break;
            case 5:
                nombreDia = "jueves";
                break;
            case 6:
                nombreDia = "viernes";
                break;
            case 7:
                nombreDia = "sabado";
                break;
            default:
                nombreDia = "";
        }

        switch (month) {
            case 0:
                nombreMes = "enero";
                break;
            case 1:
                nombreMes = "febrero";
                break;
            case 2:
                nombreMes = "marzo";
                break;
            case 3:
                nombreMes = "abril";
                break;
            case 4:
                nombreMes = "mayo";
                break;
            case 5:
                nombreMes = "junio";
                break;
            case 6:
                nombreMes = "julio";
                break;
            case 7:
                nombreMes = "agosto";
                break;
            case 8:
                nombreMes = "septiembre";
                break;
            case 9:
                nombreMes = "octubre";
                break;
            case 10:
                nombreMes = "noviembre";
                break;
            case 11:
                nombreMes = "diciembre";
                break;
            default:
                nombreMes = "";
        }

        return nombreDia.toUpperCase() + " " + dayOfMonthStr + " DE " + nombreMes.toUpperCase() + " DEL " + cal.get(Calendar.YEAR);
    }

    public static int calculateYearDif(Date bornDate) {
        try {
            Calendar cal = Calendar.getInstance(); // current date
            int currYear = cal.get(Calendar.YEAR);
            int currMonth = cal.get(Calendar.MONTH);
            int currDay = cal.get(Calendar.DAY_OF_MONTH);
            cal.setTime(bornDate); // now born date
            int years = currYear - cal.get(Calendar.YEAR);
            int bornMonth = cal.get(Calendar.MONTH);
            if (bornMonth == currMonth) { // same month
                return cal.get(Calendar.DAY_OF_MONTH) <= currDay ? years
                        : years - 1;
            } else {
                return bornMonth > currMonth ? years - 1 : years;
            }
        } catch (Exception e) {
            return 0;
        }
    }

    public static int diferenciaDias(Date fechaInicio, Date fechaFin) {
        Calendar c = Calendar.getInstance();
        //fecha inicio
        Calendar fechaI = new GregorianCalendar();
        fechaI.setTime(fechaInicio);
        //fecha fin
        Calendar fechaF = new GregorianCalendar();
        fechaF.setTime(fechaFin);
        //restamos las fechas como se puede ver son de tipo Calendar,
        //debemos obtener el valor long con getTime.getTime.
        long difmil = (fechaF.getTime().getTime() - fechaI.getTime().getTime());
        //la resta provoca que guardamos este valor en c,
        //los milisegundos corresponde al tiempo en dias
        //asi sabemos cuantos dias
        int difday = (int) (difmil / (1000 * 60 * 60 * 24));

        return difday;
    }

    public static List<String> archivosEnCarpeta(String ruta) {
        List<String> lstArchivos = new ArrayList<>();
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            File folder = new File(path + ruta);
            for (final File fileEntry : folder.listFiles()) {
                if (!fileEntry.isDirectory()) {
                    lstArchivos.add(fileEntry.getName());
                }
            }
        } catch (Exception ee) {
        }
        return lstArchivos;
    }
    
    public static String obtenerExtension(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.trim().isEmpty()) {
            return "";
        }

        // Obtener solo el nombre del archivo si se envía una ruta completa
        int ultimoSeparador = Math.max(nombreArchivo.lastIndexOf('/'), nombreArchivo.lastIndexOf('\\'));
        String nombre = (ultimoSeparador != -1) ? nombreArchivo.substring(ultimoSeparador + 1) : nombreArchivo;

        int ultimoPunto = nombre.lastIndexOf('.');

        // Si no tiene punto o el punto es el primer carácter (ej. ".gitignore")
        if (ultimoPunto <= 0 || ultimoPunto == nombre.length() - 1) {
            return "";
        }

        return nombre.substring(ultimoPunto);
    }
    
    public static String getExtension(String contentType) {
        String extension = "";
        switch (contentType) {
            case "image/jpeg":
                extension = ".jpg";
                break;
            case "image/gif":
                extension = ".gif";
                break;
            case "image/png":
                extension = ".png";
                break;
            case "application/pdf":
                extension = ".pdf";
                break;
            default:
                break;
        }

        return extension;
    }

    public static String identifyFileTypeUsingFilesProbeContentType(final String fileName) {
        String fileType = "Undetermined";
        final File file = new File(fileName);
        try {
            fileType = Files.probeContentType(file.toPath());
        } catch (IOException ioException) {
            out.println(
                    "ERROR: Unable to determine file type for " + fileName
                    + " due to exception " + ioException);
        }
        return fileType;
    }

    public static String convertirDinero(Double number) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        String currency = format.format(number);
        return currency;
    }

    public static String decodeBase64(byte[] imagen) {
        return Base64.encodeBase64String(imagen);
    }

    /**
     * Escala la imagen al tamaño seleccionado
     *
     *
     * @param img
     * @param targetWidth
     * @param targetHeight
     * @param hint
     * @param higherQuality
     * @return
     */
    public static BufferedImage getScaledInstance(BufferedImage img, int targetWidth, int targetHeight, Object hint,
            boolean higherQuality) {
        int type = (img.getTransparency() == Transparency.OPAQUE)
                ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        BufferedImage ret = (BufferedImage) img;
        int w, h;
        if (higherQuality) {
            // Use multi-step technique: start with original size, then
            // scale down in multiple passes with drawImage()
            // until the target size is reached
            w = img.getWidth();
            h = img.getHeight();
        } else {
            // Use one-step technique: scale directly from original
            // size to target size with a single drawImage() call
            w = targetWidth;
            h = targetHeight;
        }

        do {
            if (higherQuality && w > targetWidth) {
                w /= 2;
                if (w < targetWidth) {
                    w = targetWidth;
                }
            }

            if (higherQuality && h > targetHeight) {
                h /= 2;
                if (h < targetHeight) {
                    h = targetHeight;
                }
            }

            BufferedImage tmp = new BufferedImage(w, h, type);
            Graphics2D g2 = tmp.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
            g2.drawImage(ret, 0, 0, w, h, null);
            g2.dispose();

            ret = tmp;
        } while (w != targetWidth || h != targetHeight);

        return ret;
    }

    public static BufferedImage getScaledInstanceWaterMark(BufferedImage img, int targetWidth, int targetHeight, Object hint,
            boolean higherQuality, BufferedImage logo) {
        int type = (img.getTransparency() == Transparency.OPAQUE)
                ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        BufferedImage ret = (BufferedImage) img;
        int w, h;
        if (higherQuality) {
            // Use multi-step technique: start with original size, then
            // scale down in multiple passes with drawImage()
            // until the target size is reached
            w = img.getWidth();
            h = img.getHeight();
        } else {
            // Use one-step technique: scale directly from original
            // size to target size with a single drawImage() call
            w = targetWidth;
            h = targetHeight;
        }

        int cont = 0;
        do {
            if (higherQuality && w > targetWidth) {
                w /= 2;
                if (w < targetWidth) {
                    w = targetWidth;
                }
            }

            if (higherQuality && h > targetHeight) {
                h /= 2;
                if (h < targetHeight) {
                    h = targetHeight;
                }
            }

            BufferedImage tmp = new BufferedImage(w, h, type);
            Graphics2D g2 = tmp.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
            g2.drawImage(ret, 0, 0, w, h, null);
            /**
             * Se coloca la marca de agua *
             */
            if (cont == 0) {
                ImageIcon logoWm = new ImageIcon(logo);
                AlphaComposite alpha = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.2F);
                g2.setComposite(alpha);
                g2.drawImage(logoWm.getImage(), 10, 20, null);
            }
            g2.dispose();

            ret = tmp;
            cont++;
        } while (w != targetWidth || h != targetHeight);

        return ret;
    }

    public static String generarCodigoBarras(AlmacenProducto ap, EntityManager em) {
        String codigoBarra = "";
        Query query;

        try {
            int consecutivo = 0;
            boolean existe;

            // Construir la parte base del código (sin consecutivo)
            StringBuilder base = new StringBuilder();
            String idEmpresa = String.valueOf(ap.getIdProductoColorTipoMaterial().getIdProducto().getIdEmpresa().getIdEmpresa());

            base.append(ap.getIdProductoColorTipoMaterial().getIdColor().getIdColor());
            base.append(ap.getIdProductoColorTipoMaterial().getIdTipoMaterial().getIdTipoMaterial());
            base.append(ap.getIdProductoColorTipoMaterial().getIdProducto().getIdLinea().getIdLinea());
            base.append(ap.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getIdMarca());

            String talla = ap.getIdTalla().getMex();
            if (isNumeric(talla)) {
                base.append(talla.contains(".5") ? talla.replace(".", "") : talla + "0");
            } else {
                base.append(ap.getIdTalla().getIdTalla());
            }

            // Intentar generar un código único con consecutivo
            do {
                String codigoBaseConsecutivo = consecutivo + base.toString(); // anteponer consecutivo
                codigoBarra = idEmpresa.concat(String.format("%014d", Long.parseLong(codigoBaseConsecutivo)));

                query = em.createQuery("SELECT a FROM AlmacenProducto a "
                        + "WHERE a.baja = false AND a.codigoBarras = :codigo_barras", AlmacenProducto.class);
                query.setParameter("codigo_barras", codigoBarra);
                existe = !query.getResultList().isEmpty();

                consecutivo++;
            } while (existe);

        } catch (Exception ee) {
            ee.printStackTrace(); // Para facilitar depuración
        }

        return codigoBarra;
    }

    public static String generarCodigoBarras(EntradaProducto ep, EntityManager em) {
        String codigoBarra = "";
        int consecutivo = 0;

        try {
            String idEmpresa = String.valueOf(ep.getIdProductoColorTipoMaterial().getIdProducto().getIdEmpresa().getIdEmpresa());

            // Construir la parte base del código sin el consecutivo
            StringBuilder base = new StringBuilder();
            base.append(ep.getIdProductoColorTipoMaterial().getIdColor().getIdColor());
            base.append(ep.getIdProductoColorTipoMaterial().getIdTipoMaterial().getIdTipoMaterial());
            base.append(ep.getIdProductoColorTipoMaterial().getIdProducto().getIdLinea().getIdLinea());
            base.append(ep.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getIdMarca());

            String talla = ep.getIdTalla().getMex();
            if (isNumeric(talla)) {
                base.append(talla.contains(".5") ? talla.replace(".", "") : talla + "0");
            } else {
                base.append(ep.getIdTalla().getIdTalla());
            }

            // Loop para generar un código único
            while (true) {
                String codigoBaseConsecutivo = String.valueOf(consecutivo) + base;
                codigoBarra = idEmpresa.concat(String.format("%014d", Long.parseLong(codigoBaseConsecutivo)));

                // Verificar existencia en AlmacenProducto
                Query query = em.createQuery("SELECT COUNT(a) FROM AlmacenProducto a WHERE a.baja = false AND a.codigoBarras = :codigo_barras", Long.class);
                query.setParameter("codigo_barras", codigoBarra);
                Long countAlmacen = (Long) query.getSingleResult();

                // Verificar existencia en EntradaProducto solo si no está en AlmacenProducto
                if (countAlmacen == 0) {
                    query = em.createQuery("SELECT COUNT(a) FROM EntradaProducto a WHERE a.baja = false AND a.codigoBarras = :codigo_barras", Long.class);
                    query.setParameter("codigo_barras", codigoBarra);
                    Long countEntrada = (Long) query.getSingleResult();

                    if (countEntrada == 0) {
                        break; // No existe en ninguna tabla
                    }
                }

                consecutivo++; // Intentar con otro consecutivo
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return codigoBarra;
    }

    public static String getVariableAmbiente(String variable) {
        String tipoImplementacion = "";
        try {
            InputStream propFile = (Thread.currentThread().getContextClassLoader().
                    getResourceAsStream("configuracion.properties"));
            Properties prop = new Properties();
            // load a properties file
            prop.load(propFile);
            // get the property value and print it out
            tipoImplementacion = resolverVariables(prop.getProperty(variable));
        } catch (IOException ex) {
            Logger.getLogger(MyUtil.class.getName()).log(Level.SEVERE, "NO SE ENCONTRÓ EL ARCHIVO configuracion.properties", ex);
        }
        return tipoImplementacion;
    }


    private static final java.util.regex.Pattern VAR_PATRON = java.util.regex.Pattern.compile("\\$\\{([A-Za-z0-9_.]+)\\}");

    /** Reemplaza ${NOMBRE} por la variable de entorno o propiedad de sistema NOMBRE (los secretos no van en el código). */
    public static String resolverVariables(String valor) {
        if (valor == null) {
            return null;
        }
        java.util.regex.Matcher m = VAR_PATRON.matcher(valor);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String v = secreto(m.group(1), false);
            if (v == null) {
                Logger.getLogger(MyUtil.class.getName()).log(Level.SEVERE, "Falta definir la variable {0}", m.group(1));
                v = "";
            }
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(v));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Lee un secreto de la variable de entorno o, si no existe, de la propiedad de sistema (-Dnombre=valor). */
    public static String secreto(String nombre, boolean obligatorio) {
        String v = System.getenv(nombre);
        if (v == null || v.isEmpty()) {
            v = System.getProperty(nombre);
        }
        if (v == null || v.isEmpty()) {
            if (obligatorio) {
                throw new IllegalStateException("Falta la variable de entorno o propiedad de sistema: " + nombre);
            }
            return null;
        }
        return v;
    }

    /** Detecta el tipo real del contenido (no confía en el Content-Type que manda el cliente). */
    public static String detectarTipo(byte[] contenido) {
        try {
            return new org.apache.tika.Tika().detect(contenido);
        } catch (Exception e) {
            return "application/octet-stream";
        }
    }

    public static Boolean validarTipoArchivoSoloImagen(UploadedFile file) {
        if (file == null || file.getContent() == null) {
            return false;
        }
        String tipo = detectarTipo(file.getContent());
        return "image/jpeg".equals(tipo) || "image/png".equals(tipo)
                || "image/x-icon".equals(tipo) || "image/vnd.microsoft.icon".equals(tipo);
    }

    public static void subirArchivo(UploadedFile file, String ruta) {
        // Verificar que el directorio exista, y si no, crearlo
        File directorio = new File(ruta);
        if (!directorio.exists()) {
            directorio.mkdirs();
        }

        // Crear el archivo de destino
        String fileName = file.getFileName().toLowerCase();
        File myFile = new File(ruta + "/" + fileName);

        // Usar try-with-resources para asegurar que los recursos se cierren automáticamente
        try (InputStream in = file.getInputStream(); OutputStream out = new FileOutputStream(myFile)) {

            // Copiar el archivo de entrada al archivo de salida
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }

        } catch (IOException ex) {
            // Manejo de excepciones (puedes loggear o hacer algo con el error)
            ex.printStackTrace();
        }
    }

    public static Path renameIfExists(Path destino) throws IOException {
        String originalFileName = destino.getFileName().toString();
        String newFileName = originalFileName;
        Path parentDir = destino.getParent();
        int count = 1;

        // Verifica si el archivo ya existe
        while (Files.exists(destino)) {
            String fileNameWithoutExtension = newFileName.contains(".")
                    ? newFileName.substring(0, newFileName.lastIndexOf('.')) : newFileName;
            fileNameWithoutExtension = fileNameWithoutExtension.contains("_")
                    ? fileNameWithoutExtension.substring(0, fileNameWithoutExtension.lastIndexOf('_')) : fileNameWithoutExtension;
            String extension = newFileName.contains(".")
                    ? newFileName.substring(newFileName.lastIndexOf('.')) : "";

            // Genera un nuevo nombre añadiendo un número al final
            newFileName = fileNameWithoutExtension + "_" + count + extension;
            destino = parentDir.resolve(newFileName);
            count++;
        }

        return destino;
    }

    public static String getFullCurrentPageUrl(FacesContext facesContext) {
        HttpServletRequest request = (HttpServletRequest) facesContext.getExternalContext().getRequest();
        String url = request.getRequestURL().toString();
        return url;
    }

    public static String generateApiToken(int length) {
        // Create a cryptographically secure random number generator
        SecureRandom secureRandom = new SecureRandom();

        // Create a byte array to hold the random bytes
        byte[] randomBytes = new byte[length];

        // Fill the array with secure random bytes
        secureRandom.nextBytes(randomBytes);

        // Encode the bytes into a hexadecimal string for a readable token
        StringBuilder hexString = new StringBuilder();
        for (byte b : randomBytes) {
            hexString.append(String.format("%02x", b));
        }

        return hexString.toString();
    }
    
    public static String generateApiToken(String empresa, String rol) {
       String SECRET_KEY = secreto("AMX_JWT_SECRET", true);
       Algorithm algorithm = Algorithm.HMAC256(SECRET_KEY); // Usa un algoritmo de firma robusto

        String token = JWT.create()
                .withSubject(empresa)
                .withIssuer("misistemavendemas.com") // Emisor del token
                .withIssuedAt(new Date()) // Fecha de emisión
                .withExpiresAt(new Date(System.currentTimeMillis() + 3600000)) // Expira en 1 hora
                .withClaim("groups", Arrays.asList(rol)) // Agrega los roles como una claim "groups"
                .sign(algorithm); // Firma el token
        
        return token;
    }
    
    public static Date convertirToDate(LocalDateTime ldt){
        if(ldt == null){
            ldt = LocalDateTime.now();
        }
        ZoneId zoneId = ZoneId.systemDefault();
        Instant instant = ldt.atZone(zoneId).toInstant();
        return Date.from(instant);
    }
    
    public static String renombrarArchivoConUUID(String archivoOriginal) {
        String extension = obtenerExtension(archivoOriginal);
        String nuevoNombre = UUID.randomUUID().toString() + extension;

        return nuevoNombre;
    }
    
    public static String getRemoteAddr(ExternalContext ec) {
        HttpServletRequest request = (HttpServletRequest) ec.getRequest();
        String remota = request.getRemoteAddr();
        // X-Forwarded-For solo se acepta si la conexión llega del proxy local (Nginx); si no, es falsificable.
        if ("127.0.0.1".equals(remota) || "0:0:0:0:0:0:0:1".equals(remota) || "::1".equals(remota)) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.trim().isEmpty()) {
                String ip = xff.split(",")[0].trim();
                if (ip.matches("[0-9a-fA-F:.]{3,45}")) {
                    return ip;
                }
            }
        }
        return remota;
    }
}
