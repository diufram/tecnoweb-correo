package com.tecnoweb.correo.pagos;

import java.util.List;

public interface PagoRepository {

    List<PagoDTO> getAllPagos();

    List<String[]> getAtrPagos(String[] atributos, String atrs);

    PagoDTO findPago(String id);

    PagoDTO createPago(String fecha, String comprobante, double monto, double saldo, double total, String reserva_id);

    PagoDTO updatePago(PagoDTO pago);

    boolean deletePagoById(String id);
}
