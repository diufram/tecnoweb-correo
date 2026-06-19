package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.modules.inventarios.InventarioService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import com.tecnoweb.correo.shared.infra.db.models.Cuota;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import com.tecnoweb.correo.shared.infra.db.models.PlanPago;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Venta;
import com.tecnoweb.correo.shared.infra.db.models.VentaDetalle;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class VentaService {

    private final VentaRepository ventaRepository;
    private final InventarioService inventarioService;
    private final PagoFacilService pagoFacilService;
    private final AuditoriaService auditoriaService;

    public VentaService() {
        this.ventaRepository = new VentaRepository();
        this.inventarioService = new InventarioService();
        this.pagoFacilService = new PagoFacilService();
        this.auditoriaService = new AuditoriaService();
    }

    public ResponseDTO listarVentas() {
        try {
            List<Venta> ventas = ventaRepository.listarVentas();
            if (ventas.isEmpty()) {
                return new ResponseDTO("Lista de ventas", new String[][]{{"MENSAJE"}, {"No se encontraron ventas registradas"}}, null);
            }
            return new ResponseDTO("Lista de ventas", ventasToResponse(ventas), null);
        } catch (Exception e) {
            AppLogger.error("VENTA", "Error al listar ventas: " + e.getMessage());
            return new ResponseDTO("Lista de ventas", null, "Error al listar ventas: " + e.getMessage());
        }
    }

    public ResponseDTO pedidoCompra(String[][] data) {
        try {
            Long clienteId = parseLong(getValue(data, "cliente_id"));
            List<Long> productos = parseLongArray(getValue(data, "producto"));
            List<Integer> cantidades = parseIntArray(getValue(data, "cantidad"));
            String tipoPago = getValue(data, "tipo_pago");
            Integer cuotas = parseInt(getValue(data, "cuotas"));

            if (clienteId == null || productos.isEmpty() || cantidades.isEmpty() || tipoPago == null) {
                return new ResponseDTO("Pedido de compra", null, "cliente_id, producto=[...] cantidad=[...] y tipo_pago son obligatorios");
            }
            if (productos.size() != cantidades.size()) {
                return new ResponseDTO("Pedido de compra", null, "producto y cantidad deben tener la misma cantidad de elementos");
            }
            if (!"CONTADO".equalsIgnoreCase(tipoPago) && !"CREDITO".equalsIgnoreCase(tipoPago)) {
                return new ResponseDTO("Pedido de compra", null, "tipo_pago debe ser CONTADO o CREDITO");
            }
            if ("CREDITO".equalsIgnoreCase(tipoPago) && (cuotas == null || cuotas <= 0)) {
                return new ResponseDTO("Pedido de compra", null, "cuotas es obligatorio para CREDITO");
            }

            Map<Long, Integer> totalPorProducto = new LinkedHashMap<>();
            for (int i = 0; i < productos.size(); i++) {
                Long productoId = productos.get(i);
                Integer cantidad = cantidades.get(i);
                if (productoId == null || cantidad == null || cantidad <= 0) {
                    return new ResponseDTO("Pedido de compra", null, "Todos los productos y cantidades deben ser validos y mayores a cero");
                }
                totalPorProducto.merge(productoId, cantidad, Integer::sum);
            }

            for (Map.Entry<Long, Integer> entry : totalPorProducto.entrySet()) {
                if (!inventarioService.consultarStock(entry.getKey(), entry.getValue())) {
                    return new ResponseDTO("Pedido de compra", null, "Stock insuficiente para producto_id=" + entry.getKey());
                }
            }

            List<VentaItem> items = new ArrayList<>();
            for (int i = 0; i < productos.size(); i++) {
                Long productoId = productos.get(i);
                Integer cantidad = cantidades.get(i);
                Inventario inventario = inventarioService.obtenerInventario(productoId);
                if (inventario == null) {
                    return new ResponseDTO("Pedido de compra", null, "No se encontro inventario para producto_id=" + productoId);
                }
                Double precioUnitario = inventario.getCostoUnitarioLote();
                String productoNombre = inventario.getProducto() == null ? "" : inventario.getProducto().getNombreComercial();
                items.add(new VentaItem(productoId, productoNombre, cantidad, inventario, precioUnitario, calcularTotalVenta(precioUnitario, cantidad)));
            }

            Cliente cliente = ventaRepository.findClienteById(clienteId);
            if (cliente == null) {
                return new ResponseDTO("Pedido de compra", null, "Cliente no encontrado");
            }

            Propietario propietario = ventaRepository.findPropietario();
            if (propietario == null) {
                return new ResponseDTO("Pedido de compra", null, "No hay propietario configurado en el sistema");
            }

            Double total = money(items.stream().mapToDouble(VentaItem::subtotal).sum());

            Venta venta = new Venta();
            venta.setEstadoVenta("PENDIENTE_PAGO");
            venta.setFecha(LocalDate.now());
            venta.setTotal(total);
            venta.setCliente(cliente);
            venta.setPropietarioVenta(propietario);

            for (VentaItem item : items) {
                venta.getDetalles().add(prepararDetalleVenta(venta, item.inventario(), item.cantidad(), item.precioUnitario()));
            }

            boolean credito = "CREDITO".equalsIgnoreCase(tipoPago);
            Double montoQr = credito ? calcularMontoPrimeraCuota(total, cuotas) : total;
            String paymentNumber = PagoFacilService.generarPaymentNumber();
            String concepto = credito
                    ? "Primera cuota venta SanaMed - " + items.size() + " productos"
                    : "Venta SanaMed - " + items.size() + " productos";
            PagoFacilService.PagoData pagoData = pagoFacilService.generarQr(
                    montoQr,
                    concepto,
                    cliente.getName(),
                    cliente.getCiNit(),
                    cliente.getTelefono(),
                    cliente.getEmail(),
                    String.valueOf(cliente.getId()),
                    paymentNumber
            );

            for (VentaItem item : items) {
                boolean reservado = inventarioService.reservarStock(item.productoId(), item.cantidad());
                if (!reservado) {
                    return new ResponseDTO("Pedido de compra", null, "No se pudo reservar stock para producto_id=" + item.productoId());
                }
            }

            PlanPago planPago;
            if (credito) {
                planPago = crearPlanPagoCredito(venta, total, cuotas, pagoData.getPaymentNumber());
            } else {
                planPago = crearPlanPagoContado(venta, total, pagoData.getPaymentNumber());
            }

            Venta created = ventaRepository.crearTransaccion(venta, planPago);
            auditoriaService.registrarAccion("PEDIDO_VENTA", resumenVenta(created, pagoData.getPaymentNumber(), tipoPago), cliente);

            ResponseDTO response = new ResponseDTO(
                    "Pedido de compra",
                    ventaToResponse(created, cliente, items, pagoData, tipoPago, planPago.getCuotas().size(), montoQr),
                    null
            );
            response.setInlineImageBase64(pagoData.getQrBase64());
            response.setInlineImageContentId("qrPagoFacil");
            return response;
        } catch (IllegalStateException e) {
            return new ResponseDTO("Pedido de compra", null, e.getMessage());
        } catch (Exception e) {
            AppLogger.error("VENTA", "Error al procesar pedido: " + e.getMessage());
            return new ResponseDTO("Pedido de compra", null, "Error al procesar pedido: " + e.getMessage());
        }
    }

    private Double calcularTotalVenta(Double precioUnitario, Integer cantidad) {
        return money(precioUnitario * cantidad);
    }

    private Double calcularMontoPrimeraCuota(Double total, int cuotas) {
        return money(total / cuotas);
    }

    private VentaDetalle prepararDetalleVenta(Venta venta, Inventario inventario, Integer cantidad, Double precioUnitario) {
        VentaDetalle detalle = new VentaDetalle();
        detalle.setVenta(venta);
        detalle.setInventario(inventario);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(precioUnitario);
        detalle.setSubtotal(calcularTotalVenta(precioUnitario, cantidad));
        return detalle;
    }

    private PlanPago crearPlanPagoContado(Venta venta, Double total, String idTransaccion) {
        PlanPago plan = new PlanPago();
        plan.setEstadoPlan("PENDIENTE");
        plan.setTipoPago("CONTADO");
        plan.setVenta(venta);

        Cuota cuota = new Cuota();
        cuota.setNroCuota(1);
        cuota.setMonto(total);
        cuota.setFechaVencimiento(LocalDate.now().plusDays(1));
        cuota.setEstadoCuota("PENDIENTE");
        cuota.setIdTransaccionPagoFacil(idTransaccion);
        cuota.setPlanPago(plan);
        plan.getCuotas().add(cuota);
        return plan;
    }

    private PlanPago crearPlanPagoCredito(Venta venta, Double total, int cuotas, String idTransaccion) {
        PlanPago plan = new PlanPago();
        plan.setEstadoPlan("PENDIENTE");
        plan.setTipoPago("CREDITO");
        plan.setVenta(venta);

        long totalCentavos = Math.round(money(total) * 100);
        long montoBaseCentavos = totalCentavos / cuotas;
        long centavosRestantes = totalCentavos % cuotas;
        for (int i = 1; i <= cuotas; i++) {
            Cuota cuota = new Cuota();
            cuota.setNroCuota(i);
            long montoCentavos = montoBaseCentavos + (i <= centavosRestantes ? 1 : 0);
            cuota.setMonto(money(montoCentavos / 100.0));
            cuota.setFechaVencimiento(LocalDate.now().plusMonths(i));
            cuota.setEstadoCuota("PENDIENTE");
            cuota.setIdTransaccionPagoFacil(i == 1 ? idTransaccion : null);
            cuota.setPlanPago(plan);
            plan.getCuotas().add(cuota);
        }
        return plan;
    }

    private static String[][] ventasToResponse(List<Venta> ventas) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"ID", "FECHA", "CLIENTE", "CI_NIT", "TOTAL", "ESTADO", "TIPO_PAGO", "CUOTAS"});
        for (Venta venta : ventas) {
            Cliente cliente = venta.getCliente();
            PlanPago plan = venta.getPlanPago();
            String tipoPago = plan != null ? safe(plan.getTipoPago()) : "CONTADO";
            int cantidadCuotas = plan != null ? plan.getCuotas().size() : 1;
            rows.add(new String[]{
                    String.valueOf(venta.getId()),
                    String.valueOf(venta.getFecha()),
                    cliente == null ? "" : safe(cliente.getName()),
                    cliente == null ? "" : safe(cliente.getCiNit()),
                    formatMoney(venta.getTotal()),
                    safe(venta.getEstadoVenta()),
                    tipoPago,
                    String.valueOf(cantidadCuotas)
            });
        }
        return rows.toArray(new String[0][]);
    }

    private static String[][] ventaToResponse(Venta venta, Cliente cliente, List<VentaItem> items, PagoFacilService.PagoData pagoData, String tipoPago, Integer cantidadCuotas, Double montoQr) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"ID", "ESTADO", "FECHA", "CLIENTE", "PRODUCTO", "CANTIDAD", "PRECIO_UNITARIO", "SUBTOTAL", "TOTAL", "MONTO_QR", "TIPO_PAGO", "CUOTAS", "PAYMENT_NUMBER", "TRANSACCION"});
        for (VentaItem item : items) {
            rows.add(new String[]{
                    String.valueOf(venta.getId()),
                    safe(venta.getEstadoVenta()),
                    String.valueOf(venta.getFecha()),
                    safe(cliente.getName()),
                    safe(item.productoNombre()),
                    String.valueOf(item.cantidad()),
                    formatMoney(item.precioUnitario()),
                    formatMoney(item.subtotal()),
                    formatMoney(venta.getTotal()),
                    formatMoney(montoQr),
                    safe(tipoPago),
                    cantidadCuotas == null ? "" : String.valueOf(cantidadCuotas),
                    safe(pagoData.getPaymentNumber()),
                    safe(pagoData.getIdTransaccion())
            });
        }
        return rows.toArray(new String[0][]);
    }

    private static String resumenVenta(Venta venta, String idTransaccion, String tipoPago) {
        return "Venta ID: " + venta.getId()
                + ", total: " + venta.getTotal()
                + ", tipoPago: " + tipoPago
                + ", transaccion: " + idTransaccion;
    }

    private static Long parseLong(String value) {
        try {
            return value == null || value.isBlank() ? null : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<Long> parseLongArray(String value) {
        List<Long> result = new ArrayList<>();
        for (String item : parseArray(value)) {
            result.add(parseLong(item));
        }
        return result;
    }

    private static List<Integer> parseIntArray(String value) {
        List<Integer> result = new ArrayList<>();
        for (String item : parseArray(value)) {
            result.add(parseInt(item));
        }
        return result;
    }

    private static List<String> parseArray(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        String cleaned = value.trim();
        if (!cleaned.startsWith("[") || !cleaned.endsWith("]")) {
            return result;
        }
        String content = cleaned.substring(1, cleaned.length() - 1).trim();
        if (content.isBlank()) {
            return result;
        }
        for (String item : content.split(",")) {
            result.add(item.trim());
        }
        return result;
    }

    private static Integer parseInt(String value) {
        try {
            return value == null || value.isBlank() ? null : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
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

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static double money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static String formatMoney(Double value) {
        return String.format("%.2f", value == null ? 0.0 : money(value));
    }

    private record VentaItem(Long productoId, String productoNombre, Integer cantidad, Inventario inventario, Double precioUnitario, Double subtotal) {
    }
}
