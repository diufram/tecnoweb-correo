/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.service;


import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.pagos.PagoDTO;
import com.tecnoweb.correo.pagos.PagoRepositoryImpl;
import java.util.List;

public class PagoService {

    private final PagoRepositoryImpl pagoRepository;

    public PagoService() {
        this.pagoRepository = new PagoRepositoryImpl();
    }

    public ResponseDTO all() {
        List<PagoDTO> pagos = null;
        String error = null;

        try {
            pagos = pagoRepository.getAllPagos();
        } catch (Exception e) {
            error = "Error al obtener los pagos: " + e.getMessage();
        }

        String title = "Lista de Pagos";
        String[][] data = null;

        if (pagos != null) {
            data = new String[pagos.size() + 1][7];
            data[0] = new String[] { "ID", "FECHA", "COMPROBANTE", "MONTO", "SALDO", "TOTAL", "RESERVA_ID" };

            for (int i = 0; i < pagos.size(); i++) {
                PagoDTO p = pagos.get(i);
                data[i + 1][0] = p.getId();
                data[i + 1][1] = p.getFecha();
                data[i + 1][2] = p.getComprobante();
                data[i + 1][3] = String.valueOf(p.getMonto());
                data[i + 1][4] = String.valueOf(p.getSaldo());
                data[i + 1][5] = String.valueOf(p.getTotal());
                data[i + 1][6] = p.getReserva_id();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> pagos = null;
        String error = null;

        try {
            pagos = pagoRepository.getAtrPagos(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener pagos: " + e.getMessage();
        }

        String title = "Lista de Pagos por Atributos";
        String[][] data = null;

        if (pagos != null) {
            data = new String[pagos.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < pagos.size(); i++) {
                System.arraycopy(pagos.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        PagoDTO pago = new PagoDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            pago.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!pago.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar pago", null, error);
        }

        try {
            pago = pagoRepository.findPago(pago.getId());
        } catch (Exception e) {
            error = "Error al buscar pago: " + e.getMessage();
            pago = null;
        }

        return new ResponseDTO("Mostrar pago", pago != null ? pago.PagosToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        PagoDTO pago = new PagoDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            pago.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (pago.isValidCreate()) {
                pago = pagoRepository.createPago(
                    pago.getFecha(),
                    pago.getComprobante(),
                    pago.getMonto(),
                    pago.getSaldo(),
                    pago.getTotal(),
                    pago.getReserva_id()
                );
            } else {
                error = "Datos inválidos para crear pago";
            }
        } catch (Exception e) {
            error = "Error al crear pago: " + e.getMessage();
        }

        return new ResponseDTO("Crear pago", pago.PagosToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        PagoDTO pagoRequest = new PagoDTO();

        for (String[] atrVal : atributosValor) {
            pagoRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!pagoRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar pago", null, error);
        }

        try {
            PagoDTO pago = pagoRepository.findPago(pagoRequest.getId());
            if (pago == null) {
                error = "Pago no encontrado";
                return new ResponseDTO("Actualizar pago", null, error);
            }

            if (pagoRequest.getFecha() != null) pago.setFecha(pagoRequest.getFecha());
            if (pagoRequest.getComprobante() != null) pago.setComprobante(pagoRequest.getComprobante());
            if (pagoRequest.getMonto() != -1) pago.setMonto(pagoRequest.getMonto());
            if (pagoRequest.getSaldo() != -1) pago.setSaldo(pagoRequest.getSaldo());
            if (pagoRequest.getTotal() != -1) pago.setTotal(pagoRequest.getTotal());
            if (pagoRequest.getReserva_id() != null) pago.setReserva_id(pagoRequest.getReserva_id());

            pago = pagoRepository.updatePago(pago);
            return new ResponseDTO("Actualizar pago", pago.PagosToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar pago: " + e.getMessage();
            return new ResponseDTO("Actualizar pago", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        PagoDTO pago = new PagoDTO();

        for (String[] atrVal : atributosValor) {
            pago.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!pago.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar pago", null, error);
        }

        try {
            boolean deleted = pagoRepository.deletePagoById(pago.getId());
            if (!deleted) {
                error = "No se pudo eliminar el pago";
            }
        } catch (Exception e) {
            error = "Error al eliminar pago: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar pago", null, error);
    }
}

