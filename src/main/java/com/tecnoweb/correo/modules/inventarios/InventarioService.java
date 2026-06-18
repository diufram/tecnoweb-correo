package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.DetalleCompra;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.util.ArrayList;
import java.util.List;

public class InventarioService {

    private final InventarioRepository inventarioRepository;

    public InventarioService() {
        this.inventarioRepository = new InventarioRepository();
    }

    public void getComprasPendientes(String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            Propietario propietario = inventarioRepository.findPropietarioByEmail(email);
            if (propietario == null) {
                smtpService.mensaje(email, new ResponseDTO("Compras pendientes", null, "El remitente no esta registrado como propietario"));
                return;
            }

            List<String> estadosPendientes = List.of("SOLICITUD", "CONTRA_OFERTA");
            List<Compra> compras = inventarioRepository.buscarPorEstados(estadosPendientes);

            if (compras.isEmpty()) {
                smtpService.mensaje(email, new ResponseDTO("Compras pendientes", new String[][]{{"MENSAJE"}, {"No hay compras pendientes"}}, null));
                return;
            }

            smtpService.mensaje(email, new ResponseDTO("Compras pendientes", comprasToResponse(compras), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Compras pendientes", null, "Error al listar compras pendientes: " + e.getMessage()));
        }
    }

    public Inventario consultarStock(Long productoId, Integer cantidad) {
        if (productoId == null || cantidad == null || cantidad <= 0) {
            return null;
        }
        List<Inventario> inventarios = inventarioRepository.findByProductoIdOrderByFechaVencimiento(productoId);
        int disponible = inventarios.stream().mapToInt(Inventario::getCantidadDisponible).sum();
        if (disponible < cantidad) {
            return null;
        }
        return inventarios.isEmpty() ? null : inventarios.get(0);
    }

    public boolean reservarStock(Long productoId, Integer cantidad) {
        if (productoId == null || cantidad == null || cantidad <= 0) {
            return false;
        }
        return inventarioRepository.reservarStock(productoId, cantidad);
    }

    private static String[][] comprasToResponse(List<Compra> compras) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"ID", "ESTADO", "FECHA", "PROPIETARIO", "PROVEEDOR", "PRODUCTO", "CANTIDAD", "PRECIO_UNITARIO", "SUBTOTAL", "TOTAL", "OBSERVACIONES"});

        for (Compra compra : compras) {
            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            Propietario propietario = compra.getPropietarioCompra();
            Proveedor proveedor = compra.getProveedor();

            rows.add(new String[]{
                    String.valueOf(compra.getId()),
                    safe(compra.getEstado()),
                    String.valueOf(compra.getFechaEmision()),
                    propietario == null ? "" : safe(propietario.getName()),
                    proveedor == null ? "" : safe(proveedor.getEmpresa()),
                    detalle == null || detalle.getProducto() == null ? "" : safe(detalle.getProducto().getNombreComercial()),
                    detalle == null ? "" : String.valueOf(detalle.getCantidad()),
                    detalle == null ? "" : String.valueOf(detalle.getPrecioUnitario()),
                    detalle == null ? "" : String.valueOf(detalle.getSubtotal()),
                    String.valueOf(compra.getMontoTotal()),
                    safe(compra.getObservaciones())
            });
        }

        return rows.toArray(new String[0][]);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
