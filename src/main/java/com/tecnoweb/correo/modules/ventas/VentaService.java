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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

    public ResponseDTO pedidoCompra(String[][] data) {
        try {
            Long productoId = parseLong(getValue(data, "producto_id"));
            Integer cantidad = parseInt(getValue(data, "cantidad"));
            String tipoPago = getValue(data, "tipo_pago");
            Integer cuotas = parseInt(getValue(data, "cuotas"));

            if (productoId == null || cantidad == null || tipoPago == null) {
                return new ResponseDTO("Pedido de compra", null, "producto_id, cantidad y tipo_pago son obligatorios");
            }
            if (cantidad <= 0) {
                return new ResponseDTO("Pedido de compra", null, "cantidad debe ser mayor a cero");
            }
            if (!"CONTADO".equalsIgnoreCase(tipoPago) && !"CREDITO".equalsIgnoreCase(tipoPago)) {
                return new ResponseDTO("Pedido de compra", null, "tipo_pago debe ser CONTADO o CREDITO");
            }
            if ("CREDITO".equalsIgnoreCase(tipoPago) && (cuotas == null || cuotas <= 0)) {
                return new ResponseDTO("Pedido de compra", null, "cuotas es obligatorio para CREDITO");
            }

            Cliente cliente = ventaRepository.findPrimerCliente();
            if (cliente == null) {
                return new ResponseDTO("Pedido de compra", null, "No hay cliente configurado en el sistema");
            }

            if (!inventarioService.consultarStock(productoId, cantidad)) {
                return new ResponseDTO("Pedido de compra", null, "Stock insuficiente para el producto solicitado");
            }

            Inventario inventario = inventarioService.obtenerInventario(productoId);
            if (inventario == null) {
                return new ResponseDTO("Pedido de compra", null, "No se encontro inventario para el producto solicitado");
            }

            Propietario propietario = ventaRepository.findPropietario();
            if (propietario == null) {
                return new ResponseDTO("Pedido de compra", null, "No hay propietario configurado en el sistema");
            }

            Double precioUnitario = inventario.getCostoUnitarioLote();
            Double total = calcularTotalVenta(precioUnitario, cantidad);

            Venta venta = new Venta();
            venta.setEstadoVenta("PENDIENTE_PAGO");
            venta.setFecha(LocalDate.now());
            venta.setTotal(total);
            venta.setCliente(cliente);
            venta.setPropietarioVenta(propietario);

            VentaDetalle detalle = prepararDetalleVenta(venta, inventario, cantidad, precioUnitario);
            venta.getDetalles().add(detalle);

            String concepto = "Venta producto " + productoId;
            PagoFacilService.PagoData pagoData = pagoFacilService.generarQr(
                    total,
                    concepto,
                    cliente.getName(),
                    cliente.getCiNit(),
                    cliente.getTelefono(),
                    cliente.getEmail(),
                    String.valueOf(cliente.getId()),
                    null
            );

            boolean reservado = inventarioService.reservarStock(productoId, cantidad);
            if (!reservado) {
                return new ResponseDTO("Pedido de compra", null, "No se pudo reservar stock");
            }

            PlanPago planPago;
            if ("CREDITO".equalsIgnoreCase(tipoPago)) {
                planPago = crearPlanPagoCredito(venta, total, cuotas, pagoData.getIdTransaccion());
            } else {
                planPago = crearPlanPagoContado(venta, total, pagoData.getIdTransaccion());
            }

            Venta created = ventaRepository.crearTransaccion(venta, planPago);
            auditoriaService.registrarAccion("PEDIDO_VENTA", resumenVenta(created, pagoData.getIdTransaccion(), tipoPago), cliente);

            ResponseDTO response = new ResponseDTO(
                    "Pedido de compra",
                    ventaToResponse(created, detalle, pagoData, tipoPago, planPago.getCuotas().size()),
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

    public ResponseDTO listarVentas(String[][] data) {
        try {
            Long id = parseLong(getValue(data, "id"));
            List<Venta> ventas = ventaRepository.findAllVentas(id);
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"ID_VENTA", "ESTADO", "FECHA", "CLIENTE", "PRODUCTO", "CANTIDAD", "PRECIO_UNITARIO", "SUBTOTAL", "TOTAL_VENTA"});
            for (Venta v : ventas) {
                if (v.getDetalles() == null || v.getDetalles().isEmpty()) {
                    rows.add(new String[]{
                            String.valueOf(v.getId()), safe(v.getEstadoVenta()), String.valueOf(v.getFecha()),
                            safe(v.getCliente().getName()), "", "", "", "", String.valueOf(v.getTotal())
                    });
                } else {
                    for (VentaDetalle d : v.getDetalles()) {
                        rows.add(new String[]{
                                String.valueOf(v.getId()), safe(v.getEstadoVenta()), String.valueOf(v.getFecha()),
                                safe(v.getCliente().getName()), safe(d.getInventario().getProducto().getNombreComercial()),
                                String.valueOf(d.getCantidad()), String.valueOf(d.getPrecioUnitario()),
                                String.valueOf(d.getSubtotal()), String.valueOf(v.getTotal())
                        });
                    }
                }
            }
            return new ResponseDTO("Listado de Ventas", rows.toArray(new String[0][]), null);
        } catch (Exception e) {
            AppLogger.error("VENTA", "Error al obtener ventas: " + e.getMessage());
            return new ResponseDTO("Listado de Ventas", null, "Error al obtener ventas: " + e.getMessage());
        }
    }

    private Double calcularTotalVenta(Double precioUnitario, Integer cantidad) {
        return precioUnitario * cantidad;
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

        Double montoCuota = Math.round((total / cuotas) * 100.0) / 100.0;
        for (int i = 1; i <= cuotas; i++) {
            Cuota cuota = new Cuota();
            cuota.setNroCuota(i);
            cuota.setMonto(i == cuotas ? total - (montoCuota * (cuotas - 1)) : montoCuota);
            cuota.setFechaVencimiento(LocalDate.now().plusMonths(i));
            cuota.setEstadoCuota("PENDIENTE");
            cuota.setIdTransaccionPagoFacil(idTransaccion + "-" + i);
            cuota.setPlanPago(plan);
            plan.getCuotas().add(cuota);
        }
        return plan;
    }

    private static String[][] ventaToResponse(Venta venta, VentaDetalle detalle, PagoFacilService.PagoData pagoData, String tipoPago, Integer cantidadCuotas) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"ID", "ESTADO", "FECHA", "CLIENTE", "PRODUCTO", "CANTIDAD", "PRECIO_UNITARIO", "TOTAL", "TIPO_PAGO", "CUOTAS", "TRANSACCION"});
        rows.add(new String[]{
                String.valueOf(venta.getId()),
                safe(venta.getEstadoVenta()),
                String.valueOf(venta.getFecha()),
                safe(venta.getCliente().getName()),
                safe(detalle.getInventario().getProducto().getNombreComercial()),
                String.valueOf(detalle.getCantidad()),
                String.valueOf(detalle.getPrecioUnitario()),
                String.valueOf(venta.getTotal()),
                safe(tipoPago),
                cantidadCuotas == null ? "" : String.valueOf(cantidadCuotas),
                safe(pagoData.getIdTransaccion())
        });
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
}
