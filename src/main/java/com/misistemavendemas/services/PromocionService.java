package com.misistemavendemas.services;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Promocion;
import com.misistemavendemas.entities.PromocionRegla;
import com.misistemavendemas.entities.VentaProducto;
import com.misistemavendemas.entities.VentaPromocion;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

@Stateless
public class PromocionService {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    public List<Promocion> getPromocionesActivas(Empresa empresa) {
        if (empresa == null) {
            return new ArrayList<>();
        }
        String jpql = "SELECT p FROM Promocion p "
            + "WHERE p.activa = true AND p.idEmpresa = :empresa "
            + "AND CURRENT_TIMESTAMP >= p.fechaInicio AND p.baja = false "
            + "AND (p.fechaFin IS NULL OR CURRENT_TIMESTAMP <= p.fechaFin) "
            + "ORDER BY p.prioridad ASC";

        TypedQuery<Promocion> query = em.createQuery(jpql, Promocion.class);
        query.setParameter("empresa", empresa);
        return query.getResultList();
    }

    public List<VentaPromocion> aplicarPromociones(List<VentaProducto> lstVentaProducto, Empresa empresa) {
        if (lstVentaProducto == null) {
            return null;
        }

        List<VentaPromocion> promocionesAplicadas = new ArrayList<>();
        BigDecimal totalProductos = BigDecimal.ZERO;

        for (VentaProducto vp : lstVentaProducto) {
            if (vp != null && vp.getCantidad() != null) {
                totalProductos = totalProductos.add(vp.getCantidad());
            }
            if (vp != null) {
                vp.setDescuentoPromocion(0.0);
                vp.setPromocionYaAplicada(false);
                vp.setIdPromocion(null);
            }
        }

        List<Promocion> promocionesActivas = getPromocionesActivas(empresa);

        for (Promocion promo : promocionesActivas) {
            List<PromocionRegla> reglas = getReglasDePromocion(promo);

            for (PromocionRegla regla : reglas) {
                if (regla == null) {
                    continue;
                }

                // 1. Descuento por Porcentaje
                if (regla.getDescuentoPorcentaje() != null && regla.getCantidadMinima() != null && regla.getDescuentoPorcentaje().compareTo(BigDecimal.ZERO) > 0) {
                    aplicarDescuentoPorcentaje(lstVentaProducto, regla, promocionesAplicadas, promo);
                }
                // 2. Descuento por Monto
                else if (regla.getDescuentoMonto() != null && regla.getCantidadMinima() != null && regla.getDescuentoMonto().compareTo(BigDecimal.ZERO) > 0) {
                    aplicarDescuentoMonto(lstVentaProducto, regla, promocionesAplicadas, promo, totalProductos);
                } 
                // 3. Regla N por M (Ej: 3x2)
                else if (regla.getCantidadPaga() != null && regla.getCantidadLleva() != null && regla.getCantidadLleva() > regla.getCantidadPaga()) {
                    aplicarReglaNPorM(lstVentaProducto, regla, promocionesAplicadas, promo);
                }
            }
        }

        return promocionesAplicadas;
    }

    private List<PromocionRegla> getReglasDePromocion(Promocion promocion) {
        return em.createQuery("SELECT r FROM PromocionRegla r WHERE r.idPromocion = :promocion", PromocionRegla.class)
                .setParameter("promocion", promocion)
                .getResultList();
    }
    
    private void aplicarDescuentoPorcentaje(List<VentaProducto> lstVentaProducto, PromocionRegla regla, List<VentaPromocion> promocionesAplicadas, Promocion promo) {
        BigDecimal descuentoTotalPromocion = BigDecimal.ZERO;
        BigDecimal cantMinimaRegla = BigDecimal.valueOf(regla.getCantidadMinima());

        for (VentaProducto vp : lstVentaProducto) {
            if (vp == null || vp.getCantidad() == null) {
                continue;
            }

            if (vp.getDescuentoPromocion() != null && vp.getDescuentoPromocion() > 0) {
                continue; 
            }

            if (isMatch(vp, regla) && vp.getCantidad().compareTo(cantMinimaRegla) >= 0 && !vp.isPromocionYaAplicada()) {
                
                BigDecimal costoOriginalBD = BigDecimal.valueOf(vp.getCostoOriginal() != null ? vp.getCostoOriginal() : 0.0);
                BigDecimal porcentajeBD = regla.getDescuentoPorcentaje();

                // subtotal = CostoOriginal * Cantidad
                BigDecimal subtotalProducto = costoOriginalBD.multiply(vp.getCantidad());

                // Descuento = subtotal * (Porcentaje / 100)
                BigDecimal descuentoBD = subtotalProducto.multiply(porcentajeBD)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                double descuentoProductoDouble = descuentoBD.doubleValue();

                double descActual = vp.getDescuentoPromocion() != null ? vp.getDescuentoPromocion() : 0.0;
                vp.setDescuentoPromocion(descActual + descuentoProductoDouble);
                vp.setIdPromocion(promo);

                descuentoTotalPromocion = descuentoTotalPromocion.add(BigDecimal.valueOf(descuentoProductoDouble));
            }
        }

        if (descuentoTotalPromocion.compareTo(BigDecimal.ZERO) > 0.0) {
            registrarPromocionAplicada(promocionesAplicadas, promo, descuentoTotalPromocion);
        }
    }

    private void aplicarDescuentoMonto(List<VentaProducto> lstVentaProducto, PromocionRegla regla, List<VentaPromocion> promocionesAplicadas, Promocion promo, BigDecimal totalProds) {
        BigDecimal descuentoTotalPromocion = BigDecimal.ZERO;
        BigDecimal cantidadTotalCoincidente = BigDecimal.ZERO;
        BigDecimal cantMinimaRegla = BigDecimal.valueOf(regla.getCantidadMinima());

        for (VentaProducto vp : lstVentaProducto) {
            if (vp == null || vp.getCantidad() == null) {
                continue;
            }

            if (vp.getDescuentoPromocion() != null && vp.getDescuentoPromocion() > 0) {
                continue; 
            }

            if (isMatch(vp, regla) && !vp.isPromocionYaAplicada()) {
                boolean esOferta = Boolean.TRUE.equals(vp.getOferta());
                boolean aplicaOfertas = Boolean.TRUE.equals(regla.getAplicaOfertas());

                if (!esOferta || aplicaOfertas) {
                    cantidadTotalCoincidente = cantidadTotalCoincidente.add(vp.getCantidad());
                }
            }
        }

        if (cantidadTotalCoincidente.compareTo(cantMinimaRegla) >= 0) {
            for (VentaProducto vp : lstVentaProducto) {
                if (vp == null || vp.getCantidad() == null) {
                    continue;
                }

                if (isMatch(vp, regla) && !vp.isPromocionYaAplicada()) {
                    boolean esOferta = Boolean.TRUE.equals(vp.getOferta());
                    boolean aplicaOfertas = Boolean.TRUE.equals(regla.getAplicaOfertas());

                    if (!esOferta || aplicaOfertas) {
                        BigDecimal descUnitarioBD = regla.getDescuentoMonto();
                        BigDecimal descItemTotalBD = descUnitarioBD.multiply(vp.getCantidad())
                                .setScale(2, RoundingMode.HALF_UP);

                        double descItemTotal = descItemTotalBD.doubleValue();
                        double descActual = vp.getDescuentoPromocion() != null ? vp.getDescuentoPromocion() : 0.0;

                        vp.setDescuentoPromocion(descActual + descItemTotal);
                        vp.setIdPromocion(promo);
                        vp.setPromocionYaAplicada(true);

                        descuentoTotalPromocion =  descuentoTotalPromocion.add(BigDecimal.valueOf(descItemTotal));
                    }
                }
            }
        }
        
        if (descuentoTotalPromocion.compareTo(BigDecimal.ZERO) > 0.0) {
            registrarPromocionAplicada(promocionesAplicadas, promo, descuentoTotalPromocion);
        }
    }

    private void aplicarReglaNPorM(List<VentaProducto> lstVentaProducto, PromocionRegla regla, List<VentaPromocion> promocionesAplicadas, Promocion promo) {
        Double descuentoTotalPromocion = 0.0;

        // Convertimos las cantidades a primitivos int para simplificar las operaciones contables
        int cantidadPaga = regla.getCantidadPaga();
        int cantidadLleva = regla.getCantidadLleva();
        BigDecimal cantLlevaBD = BigDecimal.valueOf(cantidadLleva);

        for (VentaProducto vp : lstVentaProducto) {
            if (vp == null || vp.getCantidad() == null) {
                continue;
            }

            BigDecimal disponibles = vp.getUnidadesDisponibles() != null ? vp.getUnidadesDisponibles() : BigDecimal.ZERO;

            if (isMatch(vp, regla) && vp.getCantidad().compareTo(cantLlevaBD) >= 0 && !vp.isPromocionYaAplicada()) {
                vp.setPromocionYaAplicada(true);

                // Cálculo numérico de bloques con primitivos int
                int totalUnidadesInt = vp.getCantidad().intValue();
                int numBloques = totalUnidadesInt / cantidadLleva;
                int unidadesGratisPorBloque = cantidadLleva - cantidadPaga;

                if (unidadesGratisPorBloque > 0) {
                    // Operaciones con BigDecimal usando los métodos .divide() y .multiply() de la clase
                    BigDecimal unidadesDescontadas = disponibles
                            .divide(cantLlevaBD, 0, RoundingMode.DOWN)
                            .multiply(cantLlevaBD);

                    // Asumiendo que setUnidadesConDescuento acepta BigDecimal (o cambia a .intValue() si es entero)
                    vp.setUnidadesConDescuento(disponibles.add(unidadesDescontadas));

                    int totalUnidadesGratis = numBloques * unidadesGratisPorBloque;

                    BigDecimal costoUnitarioBD = BigDecimal.valueOf(vp.getCostoOriginal() != null ? vp.getCostoOriginal() : 0.0);
                    BigDecimal descItemTotalBD = costoUnitarioBD.multiply(BigDecimal.valueOf(totalUnidadesGratis))
                            .setScale(2, RoundingMode.HALF_UP);

                    double descItemTotal = descItemTotalBD.doubleValue();
                    double descActual = vp.getDescuentoPromocion() != null ? vp.getDescuentoPromocion() : 0.0;

                    vp.setDescuentoPromocion(descActual + descItemTotal);
                    vp.setIdPromocion(promo);

                    descuentoTotalPromocion += descItemTotal;
                }
            }
        }

        if (descuentoTotalPromocion > 0.0) {
            registrarPromocionAplicada(promocionesAplicadas, promo, BigDecimal.valueOf(descuentoTotalPromocion));
        }
    }

    private boolean isMatch(VentaProducto vp, PromocionRegla regla) {
        if (vp == null 
                || vp.getIdAlmacenProducto() == null
                || vp.getIdAlmacenProducto().getIdProductoColorTipoMaterial() == null
                || vp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto() == null) {
            return false;
        }
        
        // 1. Validar por Producto (Más específico)
        if (regla.getIdProducto() != null) {
            return regla.getIdProducto().equals(vp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto());
        }

        // 2. Validar por Marca
        if (regla.getIdMarca() != null) {
            return regla.getIdMarca().equals(vp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto().getIdMarca());
        }

        // 3. Validar por Línea
        if (regla.getIdLinea() != null) {
            return regla.getIdLinea().equals(vp.getIdAlmacenProducto().getIdProductoColorTipoMaterial().getIdProducto().getIdLinea());
        }
        
        return true;
    }

    private void registrarPromocionAplicada(List<VentaPromocion> promocionesAplicadas, Promocion promo, BigDecimal descuentoTotalAplicado) {
        VentaPromocion ventaPromo = new VentaPromocion();
        ventaPromo.setIdPromocion(promo);

        // Redondeo a 2 decimales manteniendo el BigDecimal
        BigDecimal totalRedondeado = (descuentoTotalAplicado != null)
                ? descuentoTotalAplicado.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2);

        ventaPromo.setDescuentoTotalAplicado(totalRedondeado);
        promocionesAplicadas.add(ventaPromo);
    }
}