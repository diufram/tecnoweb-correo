package com.tecnoweb.correo.modules.compra;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.modules.productos.ProductoService;
import com.tecnoweb.correo.modules.propietario.PropietarioService;
import com.tecnoweb.correo.modules.proveedor.ProveedorService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.util.StringUtil;
import com.tecnoweb.correo.shared.infra.db.models.*;

import java.time.LocalDate;

public class CompraService {
    private final CompraRepository compraRepository = new CompraRepository();
    private final ProductoService productoService = new ProductoService();
    private final ProveedorService proveedorService = new ProveedorService();
    private final AuditoriaService auditoriaService = new AuditoriaService();
    private final PropietarioService propietarioService = new PropietarioService();


    //CU3 SOLICITUD DE COMPRA
    //MATIAS: CONECTA EL EMAIL PARA QUE LE ENVIE SI TODO SALE BIEN.
    public ResponseDTO enviarSolicitudCompra(String[][] attrsVals) {
        try {
            Long proveedorId = Long.parseLong(StringUtil.getValue(attrsVals, "proveedor_id"));
            Long propietarioId = Long.parseLong(StringUtil.getValue(attrsVals, "propietario_id")); // Corregido
            String observaciones = StringUtil.getValue(attrsVals, "observaciones");
            String rawDetalles = StringUtil.getValue(attrsVals, "detalles");

            Propietario propietario = propietarioService.findById(propietarioId);
            if (propietario == null) return new ResponseDTO("Solicitar Compra", null, "Propietario no encontrado");

            Proveedor proveedor = proveedorService.findById(proveedorId);
            if (proveedor == null) return new ResponseDTO("Solicitar Compra", null, "Proveedor no encontrado");

            Compra compra = new Compra();
            compra.setPropietarioCompra(propietario);
            compra.setProveedor(proveedor);
            compra.setEstado("SOLICITUD");
            compra.setFechaEmision(LocalDate.now());
            compra.setObservaciones(StringUtil.safe(observaciones));

            double totalCalculado = 0.0;
            String[] items = rawDetalles.split(",");
            for (String item : items) {
                String[] parts = item.split(":");
                Long prodId = Long.parseLong(parts[0]);
                Integer cantidad = Integer.parseInt(parts[1]);
                Double precio = Double.parseDouble(parts[2]);

                Producto producto = productoService.findId(prodId);
                if (producto != null) {
                    agregarDetalle(compra, producto, cantidad, precio);
                    totalCalculado += (cantidad * precio);
                }
            }
            compra.setMontoTotal(totalCalculado);

            if (!enviarEmail(compra)) {
                return new ResponseDTO("Solicitar Compra", null, "Error al enviar el correo al proveedor");
            }

            Compra guardada = compraRepository.save(compra);
            auditoriaService.registrarAccion("SOLICITAR_COMPRA", "ID: " + guardada.getId(), propietario);

            return new ResponseDTO("Solicitar Compra", new String[][]{
                    {"ID", "ESTADO", "TOTAL"},
                    {String.valueOf(guardada.getId()), guardada.getEstado(), String.valueOf(guardada.getMontoTotal())}
            }, null);

        } catch (Exception e) {
            return new ResponseDTO("Solicitar Compra", null, "Error: " + e.getMessage());
        }
    }

    //MATIAS: Haz que envie en el email.
    private boolean enviarEmail(Compra compra){
        try{
            //MATIAS: ENVIALO
            return true;
        }
        catch (Exception ex){
            return false;
        }
    }

    //CU3: CONTRA OFERTA
    //MATIAS: CONECTA EL EMAIL PARA QUE LE ENVIE SI TODO SALE BIEN.
    public ResponseDTO enviarContraOferta(String[][] attrsVals) {
        try {
            Long compraId = Long.parseLong(StringUtil.getValue(attrsVals, "compra_id"));
            String rawDetalles = StringUtil.getValue(attrsVals, "detalles"); // Formato: "detalle_id:cantidad:precio:producto"
            Long proveedorId =Long.parseLong(StringUtil.getValue(attrsVals, "proveedor_id"));
            Compra compra = findById(compraId);
            if (compra == null || !"SOLICITUD".equals(compra.getEstado())) {
                return new ResponseDTO("Contra Oferta", null, "La compra no existe o no está en estado SOLICITUD");
            }
            Proveedor proveedor = proveedorService.findById(proveedorId);


            double nuevoTotal = 0.0;
            String[] items = rawDetalles.split(",");

            for (String item : items) {
                String[] parts = item.split(":");
                Long detalleId = Long.parseLong(parts[0]);
                Integer nuevaCantidad = Integer.parseInt(parts[1]);
                Double nuevoPrecio = Double.parseDouble(parts[2]);

                // Buscar detalle existente
                DetalleCompra detalle = compra.getDetalles().stream()
                        .filter(d -> d.getId().equals(detalleId))
                        .findFirst()
                        .orElse(null);

                if (detalle != null) {
                    detalle.setCantidad(nuevaCantidad);
                    detalle.setPrecioUnitario(nuevoPrecio);
                    detalle.setSubtotal(nuevaCantidad * nuevoPrecio);
                    nuevoTotal += detalle.getSubtotal();
                }
            }

            compra.setMontoTotal(nuevoTotal);
            compra.setEstado("CONTRA_OFERTA");

            if (!enviarEmail(compra)) {
                return new ResponseDTO("Solicitar Compra", null, "Error al enviar el correo al proveedor");
            }

            compraRepository.save(compra);

            auditoriaService.registrarAccion("CONTRA_OFERTA", "Compra ID: " + compraId, proveedor);
            String[][] data = new String[][]{
                    {"ID", "ESTADO", "TOTAL"},
                    {String.valueOf(compra.getId()), compra.getEstado(), String.valueOf(compra.getMontoTotal())}
            };
            return new ResponseDTO("Contra Oferta", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Contra Oferta", null, "Error: " + e.getMessage());
        }
    }

    //CU3: Aprobar solicitud
    //MATIAS: CONECTA EL EMAIL PARA QUE LE ENVIE SI TODO SALE BIEN.
    public ResponseDTO aprobarSolicitud(String[][] attrsVals) {
        try {
            Long compraId = Long.parseLong(StringUtil.getValue(attrsVals, "compra_id"));
            Long proveedorId =Long.parseLong(StringUtil.getValue(attrsVals, "proveedor_id"));
            Compra compra = findById(compraId);
            if (compra == null || !"CONTRA_OFERTA".equals(compra.getEstado())) {
                return new ResponseDTO("Aprobar Solicitud", null, "La compra no está en estado CONTRA_OFERTA para ser aprobada");
            }

            Proveedor proveedor = proveedorService.findById(proveedorId);

            compra.setEstado("APROBADO");
            compraRepository.save(compra);

            boolean enviado = enviarEmail(compra);
            if (!enviado) {
                return new ResponseDTO("Aprobar Solicitud", null, "Error al enviar la confirmación al propietario");
            }

            auditoriaService.registrarAccion("APROBAR_SOLICITUD", "Compra ID: " + compraId, proveedor);
            String[][] data = new String[][]{
                    {"ID", "ESTADO", "TOTAL"},
                    {String.valueOf(compra.getId()), compra.getEstado(), String.valueOf(compra.getMontoTotal())}
            };

            return new ResponseDTO("Aprobar Solicitud", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Aprobar Solicitud", null, "Error al aprobar: " + e.getMessage());
        }
    }
    //CU3: RECHAZAR COMPRA
    //MATIAS: CONECTA EL EMAIL PARA QUE LE ENVIE SI TODO SALE BIEN.
    public ResponseDTO rechazarSolicitud(String[][] attrsVals) {
        try {
            Long compraId = Long.parseLong(StringUtil.getValue(attrsVals, "compra_id"));
            Long proveedorId =Long.parseLong(StringUtil.getValue(attrsVals, "proveedor_id"));

            Compra compra = findById(compraId);
            if (compra == null || (!"SOLICITUD".equals(compra.getEstado()) && !"CONTRA_OFERTA".equals(compra.getEstado()))) {
                return new ResponseDTO("Rechazar Solicitud", null, "La compra no se encuentra en un estado que permita el rechazo");
            }
            Proveedor proveedor = proveedorService.findById(proveedorId);

            compra.setEstado("RECHAZADO");
            compraRepository.save(compra);

            boolean enviado = enviarEmail(compra);
            if (!enviado) {
                return new ResponseDTO("Rechazar Solicitud", null, "Error al enviar la notificación de rechazo al propietario");
            }
            auditoriaService.registrarAccion("RECHAZAR_SOLICITUD", "Compra ID: " + compraId, proveedor);
            String[][] data = new String[][]{
                    {"ID", "ESTADO", "TOTAL"},
                    {String.valueOf(compra.getId()), compra.getEstado(), String.valueOf(compra.getMontoTotal())}
            };
            return new ResponseDTO("Rechazar Solicitud", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Rechazar Solicitud", null, "Error al rechazar: " + e.getMessage());
        }
    }

    public Compra findById(Long id){
        try{
            return compraRepository.findById(id);
        }
        catch (Exception ex){
            throw ex;
        }
    }
    private void agregarDetalle(Compra compra, Producto producto, Integer cantidad, Double precio) {
        DetalleCompra detalle = new DetalleCompra();
        detalle.setCompra(compra); // Establece la relación
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(precio);
        detalle.setSubtotal(cantidad * precio);
        compra.getDetalles().add(detalle);
    }
}
