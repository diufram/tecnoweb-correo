package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.DetalleCompra;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import com.tecnoweb.correo.shared.infra.db.models.Usuario;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CompraService {

    private final CompraRepository compraRepository;
    private final AuditoriaService auditoriaService;

    public CompraService() {
        this.compraRepository = new CompraRepository();
        this.auditoriaService = new AuditoriaService();
    }

    public ResponseDTO listarCompras(String[][] data) {
        try {
            Long id = parseLong(getValue(data, "id"));
            List<Compra> compras = compraRepository.findAllCompras(id);
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"ID_COMPRA", "ESTADO", "FECHA", "PROVEEDOR", "PRODUCTO", "CANTIDAD", "PRECIO_UNITARIO", "SUBTOTAL", "TOTAL_COMPRA"});
            for (Compra c : compras) {
                if (c.getDetalles() == null || c.getDetalles().isEmpty()) {
                    rows.add(new String[]{
                            String.valueOf(c.getId()), safe(c.getEstado()), String.valueOf(c.getFechaEmision()),
                            safe(c.getProveedor().getEmpresa()), "", "", "", "", String.valueOf(c.getMontoTotal())
                    });
                } else {
                    for (DetalleCompra d : c.getDetalles()) {
                        rows.add(new String[]{
                                String.valueOf(c.getId()), safe(c.getEstado()), String.valueOf(c.getFechaEmision()),
                                safe(c.getProveedor().getEmpresa()), safe(d.getProducto().getNombreComercial()),
                                String.valueOf(d.getCantidad()), String.valueOf(d.getPrecioUnitario()),
                                String.valueOf(d.getSubtotal()), String.valueOf(c.getMontoTotal())
                        });
                    }
                }
            }
            return new ResponseDTO("Listado de Compras", rows.toArray(new String[0][]), null);
        } catch (Exception e) {
            return new ResponseDTO("Listado de Compras", null, "Error al obtener compras: " + e.getMessage());
        }
    }

    public ResponseDTO enviarSolicitudCompra(String[][] data) {
        try {
            Long proveedorId = parseLong(getValue(data, "proveedor_id"));
            Long productoId = parseLong(getValue(data, "producto_id"));
            Integer cantidad = parseInt(getValue(data, "cantidad"));
            Double precioUnitario = parseDouble(getValue(data, "precio_unitario"));
            String observaciones = safe(getValue(data, "observaciones"));

            if (proveedorId == null || productoId == null || cantidad == null || precioUnitario == null) {
                return new ResponseDTO("Solicitar compra", null, "proveedor_id, producto_id, cantidad y precio_unitario son obligatorios");
            }
            if (cantidad <= 0 || precioUnitario <= 0) {
                return new ResponseDTO("Solicitar compra", null, "cantidad y precio_unitario deben ser mayores a cero");
            }

            Propietario propietario = compraRepository.findPropietario();
            if (propietario == null) {
                return new ResponseDTO("Solicitar compra", null, "No hay propietario configurado en el sistema");
            }

            Proveedor proveedor = compraRepository.findProveedorById(proveedorId);
            if (proveedor == null) {
                return new ResponseDTO("Solicitar compra", null, "Proveedor no encontrado");
            }

            Producto producto = compraRepository.findProductoById(productoId);
            if (producto == null) {
                return new ResponseDTO("Solicitar compra", null, "Producto no encontrado");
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
            auditoriaService.registrarAccion("SOLICITAR_COMPRA", resumenCompra(created), (Usuario) propietario);
            return new ResponseDTO("Solicitar compra", compraToResponse(created, proveedor, producto, detalle), null);
        } catch (Exception e) {
            return new ResponseDTO("Solicitar compra", null, "Error al solicitar compra: " + e.getMessage());
        }
    }

    public ResponseDTO enviarContraOferta(String[][] data) {
        try {
            Long compraId = parseLong(getValue(data, "id"));
            Integer cantidad = parseInt(getValue(data, "cantidad"));
            Double precioUnitario = parseDouble(getValue(data, "precio_unitario"));
            String observaciones = safe(getValue(data, "observaciones"));

            if (compraId == null) {
                return new ResponseDTO("Contra oferta", null, "id es obligatorio para responder la solicitud");
            }
            if (cantidad != null && cantidad <= 0) {
                return new ResponseDTO("Contra oferta", null, "cantidad debe ser mayor a cero");
            }
            if (precioUnitario != null && precioUnitario <= 0) {
                return new ResponseDTO("Contra oferta", null, "precio_unitario debe ser mayor a cero");
            }

            Long proveedorId = parseLong(getValue(data, "proveedor_id"));
            if (proveedorId == null) {
                Proveedor existing = compraRepository.findProveedorByCompraId(compraId);
                if (existing != null) {
                    proveedorId = existing.getId();
                }
            }
            if (proveedorId == null) {
                return new ResponseDTO("Contra oferta", null, "No se pudo identificar el proveedor");
            }

            Compra compra = compraRepository.enviarContraOferta(compraId, proveedorId, cantidad, precioUnitario, observaciones);
            if (compra == null) {
                return new ResponseDTO("Contra oferta", null, "Solicitud de compra no encontrada");
            }

            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            if (detalle == null) {
                return new ResponseDTO("Contra oferta", null, "La solicitud no tiene detalle de compra");
            }

            Proveedor proveedor = compra.getProveedor();
            auditoriaService.registrarAccion("CONTRA_OFERTA_COMPRA", resumenCompra(compra), (Usuario) proveedor);
            return new ResponseDTO("Contra oferta", compraToResponse(compra, proveedor, detalle.getProducto(), detalle), null);
        } catch (IllegalStateException e) {
            return new ResponseDTO("Contra oferta", null, e.getMessage());
        } catch (Exception e) {
            return new ResponseDTO("Contra oferta", null, "Error al enviar contra oferta: " + e.getMessage());
        }
    }

    public ResponseDTO aprobarSolicitud(String[][] data) {
        try {
            Long compraId = parseLong(getValue(data, "id"));
            if (compraId == null) {
                return new ResponseDTO("Aprobar solicitud", null, "id es obligatorio para aprobar la solicitud");
            }

            Long proveedorId = parseLong(getValue(data, "proveedor_id"));
            if (proveedorId == null) {
                Proveedor existing = compraRepository.findProveedorByCompraId(compraId);
                if (existing != null) {
                    proveedorId = existing.getId();
                }
            }
            if (proveedorId == null) {
                return new ResponseDTO("Aprobar solicitud", null, "No se pudo identificar el proveedor");
            }

            Compra compra = compraRepository.cambiarEstado(compraId, proveedorId, "APROBADO");
            if (compra == null) {
                return new ResponseDTO("Aprobar solicitud", null, "Solicitud de compra no encontrada");
            }

            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            if (detalle == null) {
                return new ResponseDTO("Aprobar solicitud", null, "La solicitud no tiene detalle de compra");
            }

            Proveedor proveedor = compra.getProveedor();
            auditoriaService.registrarAccion("APROBAR_SOLICITUD_COMPRA", resumenCompra(compra), (Usuario) proveedor);
            return new ResponseDTO("Aprobar solicitud", compraToResponse(compra, proveedor, detalle.getProducto(), detalle), null);
        } catch (IllegalStateException e) {
            return new ResponseDTO("Aprobar solicitud", null, e.getMessage());
        } catch (Exception e) {
            return new ResponseDTO("Aprobar solicitud", null, "Error al aprobar solicitud: " + e.getMessage());
        }
    }

    public ResponseDTO rechazarSolicitud(String[][] data) {
        try {
            Long compraId = parseLong(getValue(data, "id"));
            if (compraId == null) {
                return new ResponseDTO("Rechazar solicitud", null, "id es obligatorio para rechazar la solicitud");
            }

            Long proveedorId = parseLong(getValue(data, "proveedor_id"));
            if (proveedorId == null) {
                Proveedor existing = compraRepository.findProveedorByCompraId(compraId);
                if (existing != null) {
                    proveedorId = existing.getId();
                }
            }
            if (proveedorId == null) {
                return new ResponseDTO("Rechazar solicitud", null, "No se pudo identificar el proveedor");
            }

            Compra compra = compraRepository.cambiarEstado(compraId, proveedorId, "RECHAZADO");
            if (compra == null) {
                return new ResponseDTO("Rechazar solicitud", null, "Solicitud de compra no encontrada");
            }

            DetalleCompra detalle = compra.getDetalles().isEmpty() ? null : compra.getDetalles().get(0);
            if (detalle == null) {
                return new ResponseDTO("Rechazar solicitud", null, "La solicitud no tiene detalle de compra");
            }

            Proveedor proveedor = compra.getProveedor();
            auditoriaService.registrarAccion("RECHAZAR_SOLICITUD_COMPRA", resumenCompra(compra), (Usuario) proveedor);
            return new ResponseDTO("Rechazar solicitud", compraToResponse(compra, proveedor, detalle.getProducto(), detalle), null);
        } catch (IllegalStateException e) {
            return new ResponseDTO("Rechazar solicitud", null, e.getMessage());
        } catch (Exception e) {
            return new ResponseDTO("Rechazar solicitud", null, "Error al rechazar solicitud: " + e.getMessage());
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
