package com.misistemavendemas.analisis;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * Cálculos de apoyo a la decisión sobre salidas de producto (ventas) e inventario.
 *
 * Es una clase de lógica pura (sin JPA ni JSF) para poder probarla de forma aislada.
 * Todas las cifras de demanda se derivan de las unidades vendidas en el periodo consultado.
 */
public final class AnalisisInventario {

    public static final String CLASE_A = "A";
    public static final String CLASE_B = "B";
    public static final String CLASE_C = "C";
    public static final String SIN_VENTAS = "-";

    /** Porcentaje acumulado de ingresos que cubre la clase A. */
    public static final double LIMITE_A = 0.80;
    /** Porcentaje acumulado de ingresos que cubre A + B. */
    public static final double LIMITE_B = 0.95;

    private AnalisisInventario() {
    }

    // ------------------------------------------------------------------ modelos

    /** Una combinación producto-color-talla con su existencia y lo vendido en el periodo. */
    public static class Sku implements Serializable {

        private static final long serialVersionUID = 1L;
        public int idAlmacenProducto;
        public int idPctm;
        public String marca;
        public String clave;
        public String color;
        public String talla;
        public double existencia;
        public Double minima;
        public Double maxima;
        public double unidades;
        public double ingreso;
        public Date ultimaVenta;

        public String getMarca() { return marca; }
        public String getClave() { return clave; }
        public String getColor() { return color; }
        public String getTalla() { return talla; }
        public double getExistencia() { return existencia; }
        public double getUnidades() { return unidades; }
        public double getIngreso() { return ingreso; }
        public Date getUltimaVenta() { return ultimaVenta; }
    }

    /** Producto-color (todas las tallas sumadas): nivel al que se hace ABC, rotación y sin movimiento. */
    public static class ResumenProducto implements Serializable {

        private static final long serialVersionUID = 1L;
        public int idPctm;
        public String marca;
        public String clave;
        public String color;
        public double existencia;
        public double unidades;
        public double ingreso;
        public Date ultimaVenta;
        public String clase = SIN_VENTAS;
        public double porcentajeAcumulado;
        public Double diasInventario;
        public double rotacionAnual;

        public String getEtiqueta() { return (clave == null ? "" : clave) + " " + (color == null ? "" : color); }
        public String getMarca() { return marca; }
        public String getClave() { return clave; }
        public String getColor() { return color; }
        public double getExistencia() { return existencia; }
        public double getUnidades() { return unidades; }
        public double getIngreso() { return ingreso; }
        public Date getUltimaVenta() { return ultimaVenta; }
        public String getClase() { return clase; }
        public double getPorcentajeAcumulado() { return porcentajeAcumulado; }
        public Double getDiasInventario() { return diasInventario; }
        public double getRotacionAnual() { return rotacionAnual; }
    }

    /** SKU que conviene reabastecer. */
    public static class Alerta implements Serializable {

        private static final long serialVersionUID = 1L;
        public Sku sku;
        public String nivel; // AGOTADO, CRITICO, BAJO
        public double demandaDiaria;
        public Double diasInventario;
        public long cantidadSugerida;

        public Sku getSku() { return sku; }
        public String getNivel() { return nivel; }
        public double getDemandaDiaria() { return demandaDiaria; }
        public Double getDiasInventario() { return diasInventario; }
        public long getCantidadSugerida() { return cantidadSugerida; }
    }

    // ----------------------------------------------------------- indicadores

    /** Unidades diarias vendidas en promedio. */
    public static double demandaDiaria(double unidades, int diasPeriodo) {
        if (diasPeriodo <= 0 || unidades <= 0) {
            return 0d;
        }
        return unidades / diasPeriodo;
    }

    /** Días que alcanza la existencia al ritmo de venta actual; null si no hay ventas (no se puede estimar). */
    public static Double diasInventario(double existencia, double unidades, int diasPeriodo) {
        double demanda = demandaDiaria(unidades, diasPeriodo);
        if (demanda <= 0) {
            return null;
        }
        return Math.max(0d, existencia) / demanda;
    }

    /**
     * Rotación anualizada (veces por año). Inventario promedio estimado = existencia actual + la mitad de lo vendido,
     * porque no se conserva la existencia histórica.
     */
    public static double rotacionAnual(double existencia, double unidades, int diasPeriodo) {
        if (diasPeriodo <= 0 || unidades <= 0) {
            return 0d;
        }
        double inventarioPromedio = Math.max(0d, existencia) + unidades / 2d;
        if (inventarioPromedio <= 0) {
            return 0d;
        }
        return (unidades / inventarioPromedio) * (365d / diasPeriodo);
    }

    /**
     * Cantidad a comprar para cubrir (diasReposicion + diasSeguridad) días de venta.
     * Si hay cantidad máxima configurada, no se sugiere pasar de ella.
     */
    public static long cantidadSugerida(double existencia, double demandaDiaria, int diasReposicion, int diasSeguridad, Double maxima) {
        double objetivo = Math.ceil(demandaDiaria * Math.max(0, diasReposicion + diasSeguridad));
        double falta = objetivo - Math.max(0d, existencia);
        if (maxima != null && maxima > 0) {
            falta = Math.min(falta, maxima - Math.max(0d, existencia));
        }
        return falta > 0 ? (long) Math.ceil(falta) : 0L;
    }

    // -------------------------------------------------------------- ABC y agrupación

    /** Agrupa los SKU por producto-color sumando existencia, unidades e ingreso. */
    public static List<ResumenProducto> agruparPorProducto(List<Sku> skus, int diasPeriodo) {
        java.util.Map<Integer, ResumenProducto> mapa = new java.util.LinkedHashMap<>();
        for (Sku s : skus) {
            ResumenProducto r = mapa.get(s.idPctm);
            if (r == null) {
                r = new ResumenProducto();
                r.idPctm = s.idPctm;
                r.marca = s.marca;
                r.clave = s.clave;
                r.color = s.color;
                mapa.put(s.idPctm, r);
            }
            r.existencia += s.existencia;
            r.unidades += s.unidades;
            r.ingreso += s.ingreso;
            if (s.ultimaVenta != null && (r.ultimaVenta == null || s.ultimaVenta.after(r.ultimaVenta))) {
                r.ultimaVenta = s.ultimaVenta;
            }
        }
        List<ResumenProducto> lista = new ArrayList<>(mapa.values());
        for (ResumenProducto r : lista) {
            r.diasInventario = diasInventario(r.existencia, r.unidades, diasPeriodo);
            r.rotacionAnual = rotacionAnual(r.existencia, r.unidades, diasPeriodo);
        }
        clasificarABC(lista);
        return lista;
    }

    /**
     * Clasificación ABC por ingreso: A hasta 80 % acumulado, B hasta 95 %, C el resto.
     * Los productos sin ingreso quedan como "-". Deja la lista ordenada por ingreso descendente.
     */
    public static void clasificarABC(List<ResumenProducto> lista) {
        lista.sort(Comparator.comparingDouble((ResumenProducto r) -> r.ingreso).reversed());
        double total = 0d;
        for (ResumenProducto r : lista) {
            if (r.ingreso > 0) {
                total += r.ingreso;
            }
        }
        double acumulado = 0d;
        for (ResumenProducto r : lista) {
            if (r.ingreso <= 0 || total <= 0) {
                r.clase = SIN_VENTAS;
                r.porcentajeAcumulado = total <= 0 ? 0d : 1d;
                continue;
            }
            // La clase se decide con el acumulado ANTES de sumar el producto: el que cruza el 80 % sigue siendo A.
            double antes = acumulado / total;
            acumulado += r.ingreso;
            r.porcentajeAcumulado = acumulado / total;
            if (antes < LIMITE_A) {
                r.clase = CLASE_A;
            } else if (antes < LIMITE_B) {
                r.clase = CLASE_B;
            } else {
                r.clase = CLASE_C;
            }
        }
    }

    // ------------------------------------------------------------- alertas y sin movimiento

    /**
     * SKU a reabastecer. Nivel AGOTADO: sin existencia y con ventas; CRITICO: cubre menos de la mitad del tiempo
     * de reposición; BAJO: cubre menos que el tiempo de reposición o está en/ bajo la cantidad mínima.
     * Solo se sugiere compra si hay demanda en el periodo o la existencia está bajo el mínimo configurado.
     */
    public static List<Alerta> alertasQuiebre(List<Sku> skus, int diasPeriodo, int diasReposicion, int diasSeguridad) {
        List<Alerta> alertas = new ArrayList<>();
        for (Sku s : skus) {
            double demanda = demandaDiaria(s.unidades, diasPeriodo);
            Double dias = diasInventario(s.existencia, s.unidades, diasPeriodo);
            boolean bajoMinimo = s.minima != null && s.minima > 0 && s.existencia <= s.minima;
            String nivel = null;
            if (demanda > 0 && s.existencia <= 0) {
                nivel = "AGOTADO";
            } else if (demanda > 0 && dias != null && dias <= diasReposicion / 2.0) {
                nivel = "CRITICO";
            } else if ((demanda > 0 && dias != null && dias <= diasReposicion) || bajoMinimo) {
                nivel = "BAJO";
            }
            if (nivel == null) {
                continue;
            }
            Alerta a = new Alerta();
            a.sku = s;
            a.nivel = nivel;
            a.demandaDiaria = demanda;
            a.diasInventario = dias;
            a.cantidadSugerida = cantidadSugerida(s.existencia, demanda, diasReposicion, diasSeguridad, s.maxima);
            alertas.add(a);
        }
        alertas.sort(Comparator.comparingInt((Alerta a) -> prioridad(a.nivel))
                .thenComparing(Comparator.comparingLong((Alerta a) -> a.cantidadSugerida).reversed()));
        return alertas;
    }

    private static int prioridad(String nivel) {
        switch (nivel) {
            case "AGOTADO": return 0;
            case "CRITICO": return 1;
            default: return 2;
        }
    }

    /**
     * Productos con existencia que no se han vendido en los últimos {@code diasSinMovimiento} días.
     * Se ordenan por existencia descendente (lo que más capital inmoviliza, en unidades).
     */
    public static List<ResumenProducto> sinMovimiento(List<ResumenProducto> productos, Date fin, int diasSinMovimiento) {
        long limite = fin.getTime() - diasSinMovimiento * 86_400_000L;
        List<ResumenProducto> lista = new ArrayList<>();
        for (ResumenProducto r : productos) {
            if (r.existencia > 0 && (r.ultimaVenta == null || r.ultimaVenta.getTime() < limite)) {
                lista.add(r);
            }
        }
        lista.sort(Comparator.comparingDouble((ResumenProducto r) -> r.existencia).reversed());
        return lista;
    }

    // ------------------------------------------------------------------ proyección

    /** Regresión lineal por mínimos cuadrados con x = 0..n-1. Devuelve {pendiente, intercepto}. */
    public static double[] regresionLineal(double[] y) {
        int n = y.length;
        if (n == 0) {
            return new double[]{0d, 0d};
        }
        if (n == 1) {
            return new double[]{0d, y[0]};
        }
        double sx = 0, sy = 0, sxy = 0, sxx = 0;
        for (int i = 0; i < n; i++) {
            sx += i;
            sy += y[i];
            sxy += i * y[i];
            sxx += (double) i * i;
        }
        double den = n * sxx - sx * sx;
        double pendiente = den == 0 ? 0d : (n * sxy - sx * sy) / den;
        double intercepto = (sy - pendiente * sx) / n;
        return new double[]{pendiente, intercepto};
    }

    /**
     * Pronóstico mensual: tendencia lineal y, con 24 meses o más de historia, estacionalidad por mes calendario.
     *
     * @param historia     valores mensuales consecutivos (los meses sin ventas deben venir como 0)
     * @param mesPrimero   mes calendario (1-12) del primer valor de la historia
     * @param meses        meses a pronosticar
     * @return arreglo de longitud {@code meses}; nunca negativo
     */
    public static double[] pronosticar(double[] historia, int mesPrimero, int meses) {
        double[] resultado = new double[Math.max(0, meses)];
        int n = historia.length;
        if (n == 0 || meses <= 0) {
            return resultado;
        }
        boolean estacional = n >= 24;
        double[] indice = new double[12];
        java.util.Arrays.fill(indice, 1d);
        double[] base = historia.clone();
        if (estacional) {
            double[] suma = new double[12];
            int[] cuenta = new int[12];
            double media = 0;
            for (double v : historia) {
                media += v;
            }
            media /= n;
            for (int i = 0; i < n; i++) {
                int m = ((mesPrimero - 1 + i) % 12 + 12) % 12;
                suma[m] += historia[i];
                cuenta[m]++;
            }
            if (media > 0) {
                for (int m = 0; m < 12; m++) {
                    if (cuenta[m] > 0) {
                        double idx = (suma[m] / cuenta[m]) / media;
                        indice[m] = idx > 0.05 ? idx : 0.05; // evita dividir entre casi cero
                    }
                }
            }
            for (int i = 0; i < n; i++) {
                int m = ((mesPrimero - 1 + i) % 12 + 12) % 12;
                base[i] = historia[i] / indice[m];
            }
        }
        double[] r = regresionLineal(base);
        for (int i = 0; i < meses; i++) {
            double tendencia = r[1] + r[0] * (n + i);
            int m = ((mesPrimero - 1 + n + i) % 12 + 12) % 12;
            double valor = tendencia * (estacional ? indice[m] : 1d);
            resultado[i] = Math.max(0d, valor);
        }
        return resultado;
    }

    /**
     * Escenario por etapas: el crecimiento mensual compuesto pc1 aplica al primer tercio de los meses, pc2 al segundo
     * y pc3 al resto, partiendo del último valor real (misma lógica que usaba la pantalla anterior).
     */
    public static double[] escenarioPorEtapas(double ultimoReal, int meses, double pc1, double pc2, double pc3) {
        double[] r = new double[Math.max(0, meses)];
        int porEtapa = meses / 3;
        double valor = ultimoReal;
        for (int i = 0; i < meses; i++) {
            double pc = i < porEtapa ? pc1 : (i < porEtapa * 2 ? pc2 : pc3);
            valor = valor * (1 + pc / 100.0);
            r[i] = valor;
        }
        return r;
    }

    /** Variación porcentual; null si el periodo anterior es cero (no hay base de comparación). */
    public static Double variacionPorcentual(double actual, double anterior) {
        if (anterior == 0d) {
            return null;
        }
        return (actual - anterior) / anterior * 100d;
    }
}
