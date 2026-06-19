package com.tecnoweb.correo.modules.reportes;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ReporteRepository {

    public static class ReporteRow {
        private final String categoria;
        private final String descripcion;
        private final String total;

        public ReporteRow(String categoria, String descripcion, String total) {
            this.categoria = categoria;
            this.descripcion = descripcion;
            this.total = total;
        }

        public String getCategoria() {
            return categoria;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public String getTotal() {
            return total;
        }
    }

    public List<ReporteRow> ejecutarQueryConsolidado(String[][] data) {
        String tipo = getValue(data, "tipo");
        if (tipo == null || tipo.isBlank()) {
            tipo = "general";
        }
        tipo = tipo.toLowerCase();

        List<ReporteRow> rows = new ArrayList<>();

        switch (tipo) {
            case "ventas" -> rows.addAll(reporteVentas(data));
            case "compras" -> rows.addAll(reporteCompras(data));
            case "inventario" -> rows.addAll(reporteInventario(data));
            case "usuarios" -> rows.addAll(reporteUsuarios(data));
            case "productos" -> rows.addAll(reporteProductos(data));
            case "mas_vendidos" -> rows.addAll(reporteProductosMasVendidos(data));
            case "stock_minimo" -> rows.addAll(reporteAlertaStockMinimo(data));
            case "por_vencer" -> rows.addAll(reporteProductosProximosAVencer(data));
            case "valor_inventario" -> rows.addAll(reporteValorTotalInventario(data));
            default -> {
                rows.addAll(reporteVentas(data));
                rows.addAll(reporteCompras(data));
                rows.addAll(reporteInventario(data));
                rows.addAll(reporteUsuarios(data));
                rows.addAll(reporteProductos(data));
            }
        }

        return rows;
    }

    private List<ReporteRow> reporteVentas(String[][] data) {
        LocalDateTime desde = parseDate(getValue(data, "desde"));
        LocalDateTime hasta = parseDate(getValue(data, "hasta"));

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT COUNT(v), COALESCE(SUM(v.total), 0) FROM Venta v");
            if (desde != null) {
                jpql.append(" WHERE v.fecha >= :desde");
            }
            if (hasta != null) {
                jpql.append(desde == null ? " WHERE" : " AND").append(" v.fecha <= :hasta");
            }

            var query = em.createQuery(jpql.toString(), Object[].class);
            if (desde != null) {
                query.setParameter("desde", desde);
            }
            if (hasta != null) {
                query.setParameter("hasta", hasta);
            }
            Object[] result = query.getSingleResult();
            long cantidad = result.length > 0 ? ((Number) result[0]).longValue() : 0L;
            double total = result.length > 1 ? ((Number) result[1]).doubleValue() : 0.0;

            List<ReporteRow> rows = new ArrayList<>();
            rows.add(new ReporteRow("VENTAS", "Cantidad de ventas", String.valueOf(cantidad)));
            rows.add(new ReporteRow("VENTAS", "Monto total vendido", String.format("%.2f BOB", total)));
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteCompras(String[][] data) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Object[]> results = em.createQuery(
                    "SELECT c.estado, COUNT(c), COALESCE(SUM(c.montoTotal), 0) FROM Compra c GROUP BY c.estado",
                    Object[].class
            ).getResultList();

            List<ReporteRow> rows = new ArrayList<>();
            for (Object[] row : results) {
                String estado = row.length > 0 ? (String) row[0] : "";
                long cantidad = row.length > 1 ? ((Number) row[1]).longValue() : 0L;
                double total = row.length > 2 ? ((Number) row[2]).doubleValue() : 0.0;
                rows.add(new ReporteRow("COMPRAS", "Estado: " + estado + " - Cantidad", String.valueOf(cantidad)));
                rows.add(new ReporteRow("COMPRAS", "Estado: " + estado + " - Monto", String.format("%.2f BOB", total)));
            }
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteInventario(String[][] data) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Object[]> results = em.createQuery(
                    "SELECT p.nombreComercial, COALESCE(SUM(i.cantidadDisponible), 0) " +
                            "FROM Producto p LEFT JOIN p.inventarios i " +
                            "GROUP BY p.id, p.nombreComercial " +
                            "ORDER BY p.nombreComercial ASC",
                    Object[].class
            ).getResultList();

            List<ReporteRow> rows = new ArrayList<>();
            for (Object[] row : results) {
                String nombre = row.length > 0 ? (String) row[0] : "";
                long cantidad = row.length > 1 ? ((Number) row[1]).longValue() : 0L;
                rows.add(new ReporteRow("INVENTARIO", nombre, String.valueOf(cantidad)));
            }
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteUsuarios(String[][] data) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long clientes = em.createQuery("SELECT COUNT(c) FROM Cliente c", Long.class)
                    .getSingleResult();
            Long proveedores = em.createQuery("SELECT COUNT(p) FROM Proveedor p", Long.class)
                    .getSingleResult();
            Long propietarios = em.createQuery("SELECT COUNT(p) FROM Propietario p", Long.class)
                    .getSingleResult();

            List<ReporteRow> rows = new ArrayList<>();
            rows.add(new ReporteRow("USUARIOS", "Clientes", String.valueOf(clientes != null ? clientes : 0L)));
            rows.add(new ReporteRow("USUARIOS", "Proveedores", String.valueOf(proveedores != null ? proveedores : 0L)));
            rows.add(new ReporteRow("USUARIOS", "Propietarios", String.valueOf(propietarios != null ? propietarios : 0L)));
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteProductos(String[][] data) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long cantidad = em.createQuery("SELECT COUNT(p) FROM Producto p", Long.class)
                    .getSingleResult();
            Long stock = em.createQuery("SELECT COALESCE(SUM(p.stockActual), 0) FROM Producto p", Long.class)
                    .getSingleResult();

            List<ReporteRow> rows = new ArrayList<>();
            rows.add(new ReporteRow("PRODUCTOS", "Cantidad de productos", String.valueOf(cantidad != null ? cantidad : 0L)));
            rows.add(new ReporteRow("PRODUCTOS", "Stock total", String.valueOf(stock != null ? stock : 0L)));
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteProductosMasVendidos(String[][] data) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Object[]> results = em.createQuery(
                    "SELECT p.nombreComercial, COALESCE(SUM(d.cantidad), 0) " +
                            "FROM VentaDetalle d JOIN d.inventario.producto p " +
                            "GROUP BY p.id, p.nombreComercial " +
                            "ORDER BY SUM(d.cantidad) DESC",
                    Object[].class
            ).setMaxResults(20).getResultList();

            List<ReporteRow> rows = new ArrayList<>();
            for (Object[] row : results) {
                String nombre = row.length > 0 ? (String) row[0] : "";
                long cantidad = row.length > 1 ? ((Number) row[1]).longValue() : 0L;
                rows.add(new ReporteRow("MAS VENDIDOS", nombre, String.valueOf(cantidad)));
            }
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteAlertaStockMinimo(String[][] data) {
        String umbralStr = getValue(data, "umbral");
        int umbral = 10;
        if (umbralStr != null && !umbralStr.isBlank()) {
            try {
                umbral = Integer.parseInt(umbralStr);
            } catch (NumberFormatException ignored) {
            }
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Object[]> results = em.createQuery(
                    "SELECT p.nombreComercial, p.stockActual " +
                            "FROM Producto p " +
                            "WHERE p.stockActual <= :umbral " +
                            "ORDER BY p.stockActual ASC",
                    Object[].class
            ).setParameter("umbral", umbral).getResultList();

            List<ReporteRow> rows = new ArrayList<>();
            for (Object[] row : results) {
                String nombre = row.length > 0 ? (String) row[0] : "";
                long stock = row.length > 1 ? ((Number) row[1]).longValue() : 0L;
                rows.add(new ReporteRow("STOCK MINIMO", nombre, String.valueOf(stock)));
            }
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteProductosProximosAVencer(String[][] data) {
        String diasStr = getValue(data, "dias");
        int dias = 30;
        if (diasStr != null && !diasStr.isBlank()) {
            try {
                dias = Integer.parseInt(diasStr);
            } catch (NumberFormatException ignored) {
            }
        }
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(dias);

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Object[]> results = em.createQuery(
                    "SELECT p.nombreComercial, l.fechaVencimiento, COALESCE(SUM(i.cantidadDisponible), 0) " +
                            "FROM Inventario i JOIN i.lote l JOIN i.producto p " +
                            "WHERE l.fechaVencimiento BETWEEN :hoy AND :limite " +
                            "GROUP BY p.id, p.nombreComercial, l.fechaVencimiento " +
                            "ORDER BY l.fechaVencimiento ASC",
                    Object[].class
            ).setParameter("hoy", hoy).setParameter("limite", limite).getResultList();

            List<ReporteRow> rows = new ArrayList<>();
            for (Object[] row : results) {
                String nombre = row.length > 0 ? (String) row[0] : "";
                String fecha = row.length > 1 ? String.valueOf(row[1]) : "";
                long cantidad = row.length > 2 ? ((Number) row[2]).longValue() : 0L;
                rows.add(new ReporteRow("POR VENCER", nombre + " (vence: " + fecha + ")", String.valueOf(cantidad)));
            }
            return rows;
        } finally {
            em.close();
        }
    }

    private List<ReporteRow> reporteValorTotalInventario(String[][] data) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Double valorTotal = em.createQuery(
                    "SELECT COALESCE(SUM(i.cantidadDisponible * i.costoUnitarioLote), 0) " +
                            "FROM Inventario i",
                    Double.class
            ).getSingleResult();

            List<ReporteRow> rows = new ArrayList<>();
            rows.add(new ReporteRow("VALOR INVENTARIO", "Valor total del inventario disponible", String.format("%.2f BOB", valorTotal != null ? valorTotal : 0.0)));

            Long productosConStock = em.createQuery(
                    "SELECT COUNT(DISTINCT i.producto.id) FROM Inventario i WHERE i.cantidadDisponible > 0",
                    Long.class
            ).getSingleResult();
            rows.add(new ReporteRow("VALOR INVENTARIO", "Productos con stock disponible", String.valueOf(productosConStock != null ? productosConStock : 0L)));

            return rows;
        } finally {
            em.close();
        }
    }

    private static String getValue(String[][] data, String key) {
        if (data == null) {
            return null;
        }
        for (String[] pair : data) {
            if (pair != null && pair.length >= 2 && key.equalsIgnoreCase(pair[0])) {
                return pair[1];
            }
        }
        return null;
    }

    private static LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value).atTime(LocalTime.MIN);
        } catch (Exception e) {
            return null;
        }
    }
}
