package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.DetalleCompra;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDate;

public class CompraService {

    private final CompraRepository compraRepository;
    private final AuditoriaService auditoriaService;

    public CompraService() {
        this.compraRepository = new CompraRepository();
        this.auditoriaService = new AuditoriaService();
    }

    public void enviarSolicitudCompra(String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            Long proveedorId = parseLong(getValue(data, "proveedor_id"));
            Long productoId = parseLong(getValue(data, "producto_id"));
            Integer cantidad = parseInt(getValue(data, "cantidad"));
            Double precioUnitario = parseDouble(getValue(data, "precio_unitario"));
            String observaciones = safe(getValue(data, "observaciones"));

            if (proveedorId == null || productoId == null || cantidad == null || precioUnitario == null) {
                smtpService.mensaje(email, new ResponseDTO("Solicitar compra", null, "proveedor_id, producto_id, cantidad y precio_unitario son obligatorios"));
                return;
            }
            if (cantidad <= 0 || precioUnitario <= 0) {
                smtpService.mensaje(email, new ResponseDTO("Solicitar compra", null, "cantidad y precio_unitario deben ser mayores a cero"));
                return;
            }

            Propietario propietario = compraRepository.findPropietarioByEmail(email);
            if (propietario == null) {
                smtpService.mensaje(email, new ResponseDTO("Solicitar compra", null, "El remitente no esta registrado como propietario"));
                return;
            }

            Proveedor proveedor = compraRepository.findProveedorById(proveedorId);
            if (proveedor == null) {
                smtpService.mensaje(email, new ResponseDTO("Solicitar compra", null, "Proveedor no encontrado"));
                return;
            }

            Producto producto = compraRepository.findProductoById(productoId);
            if (producto == null) {
                smtpService.mensaje(email, new ResponseDTO("Solicitar compra", null, "Producto no encontrado"));
                return;
            }

            Double subtotal = cantidad * precioUnitario;
            Compra compra = new Compra();
            compra.setEstado("SOLICITUD");
            compra.setFechaEmision(LocalDate.now());
            compra.setMontoTotal(subtotal);
            compra.setObservaciones(observaciones);
            compra.setPropietarioCompra(propietario);
            compra.setProveedor(proveedor);

            DetalleCompra detalle = new DetalleCompra();
            detalle.setCompra(compra);
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setSubtotal(subtotal);
            compra.getDetalles().add(detalle);

            Compra created = compraRepository.registrarSolicitud(compra);
            auditoriaService.registrarAccion("SOLICITAR_COMPRA", resumenCompra(created), propietario);
            smtpService.mensaje(email, new ResponseDTO("Solicitar compra", compraToResponse(created, proveedor, producto, detalle), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Solicitar compra", null, "Error al solicitar compra: " + e.getMessage()));
        }
    }

    public void enviarContraOferta(String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            Long compraId = parseLong(getValue(data, "id"));
            Integer cantidad = parseInt(getValue(data, "cantidad"));
            Double precioUnitario = parseDouble(getValue(data, "precio_unitario"));
            String observaciones = safe(getValue(data, "observaciones"));

            if (compraId == null) {
                smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "id es obligatorio para responder la solicitud"));
                return;
            }
            if (cantidad != null && cantidad <= 0) {
                smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "cantidad debe ser mayor a cero"));
                return;
            }
            if (precioUnitario != null && precioUnitario <= 0) {
                smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "precio_unitario debe ser mayor a cero"));
                return;
            }

            Proveedor proveedor = compraRepository.findProveedorByEmail(email);
            if (proveedor == null) {
                smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "El remitente no esta registrado como proveedor"));
                return;
            }

            Compra compra = compraRepository.enviarContraOferta(compraId, proveedor.getId(), cantidad, precioUnitario, observaciones);
            if (compra == null) {
                smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "Solicitud de compra no encontrada"));
                return;
            }

            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            if (detalle == null) {
                smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "La solicitud no tiene detalle de compra"));
                return;
            }

            auditoriaService.registrarAccion("CONTRA_OFERTA_COMPRA", resumenCompra(compra), proveedor);
            smtpService.mensaje(email, new ResponseDTO("Contra oferta", compraToResponse(compra, compra.getProveedor(), detalle.getProducto(), detalle), null));
        } catch (IllegalStateException e) {
            smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, e.getMessage()));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Contra oferta", null, "Error al enviar contra oferta: " + e.getMessage()));
        }
    }

    public void aprobarSolicitud(String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            Long compraId = parseLong(getValue(data, "id"));
            if (compraId == null) {
                smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", null, "id es obligatorio para aprobar la solicitud"));
                return;
            }

            Proveedor proveedor = compraRepository.findProveedorByEmail(email);
            if (proveedor == null) {
                smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", null, "El remitente no esta registrado como proveedor"));
                return;
            }

            Compra compra = compraRepository.cambiarEstado(compraId, proveedor.getId(), "APROBADO");
            if (compra == null) {
                smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", null, "Solicitud de compra no encontrada"));
                return;
            }

            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            if (detalle == null) {
                smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", null, "La solicitud no tiene detalle de compra"));
                return;
            }

            auditoriaService.registrarAccion("APROBAR_SOLICITUD_COMPRA", resumenCompra(compra), proveedor);
            smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", compraToResponse(compra, compra.getProveedor(), detalle.getProducto(), detalle), null));
        } catch (IllegalStateException e) {
            smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", null, e.getMessage()));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Aprobar solicitud", null, "Error al aprobar solicitud: " + e.getMessage()));
        }
    }

    public void rechazarSolicitud(String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            Long compraId = parseLong(getValue(data, "id"));
            if (compraId == null) {
                smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", null, "id es obligatorio para rechazar la solicitud"));
                return;
            }

            Proveedor proveedor = compraRepository.findProveedorByEmail(email);
            if (proveedor == null) {
                smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", null, "El remitente no esta registrado como proveedor"));
                return;
            }

            Compra compra = compraRepository.cambiarEstado(compraId, proveedor.getId(), "RECHAZADO");
            if (compra == null) {
                smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", null, "Solicitud de compra no encontrada"));
                return;
            }

            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            if (detalle == null) {
                smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", null, "La solicitud no tiene detalle de compra"));
                return;
            }

            auditoriaService.registrarAccion("RECHAZAR_SOLICITUD_COMPRA", resumenCompra(compra), proveedor);
            smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", compraToResponse(compra, compra.getProveedor(), detalle.getProducto(), detalle), null));
        } catch (IllegalStateException e) {
            smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", null, e.getMessage()));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Rechazar solicitud", null, "Error al rechazar solicitud: " + e.getMessage()));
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

    private static Double parseDouble(String value) {
        try {
            return value == null || value.isBlank() ? null : Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String resumenCompra(Compra compra) {
        return "ID: " + compra.getId()
                + ", estado: " + safe(compra.getEstado())
                + ", total: " + compra.getMontoTotal();
    }

    private static String[][] compraToResponse(Compra compra, Proveedor proveedor, Producto producto, DetalleCompra detalle) {
        return new String[][]{
                {"ID", "ESTADO", "FECHA", "PROVEEDOR", "PRODUCTO", "CANTIDAD", "PRECIO_UNITARIO", "SUBTOTAL", "TOTAL", "OBSERVACIONES"},
                {
                        String.valueOf(compra.getId()),
                        safe(compra.getEstado()),
                        String.valueOf(compra.getFechaEmision()),
                        safe(proveedor.getEmpresa()),
                        safe(producto.getNombreComercial()),
                        String.valueOf(detalle.getCantidad()),
                        String.valueOf(detalle.getPrecioUnitario()),
                        String.valueOf(detalle.getSubtotal()),
                        String.valueOf(compra.getMontoTotal()),
                        safe(compra.getObservaciones())
                }
        };
    }
}
