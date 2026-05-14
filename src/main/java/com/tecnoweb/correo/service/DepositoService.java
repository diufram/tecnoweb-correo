/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.service;


import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.depositos.DepositoDTO;
import com.tecnoweb.correo.depositos.DepositoRepositoryImpl;
import java.util.List;

public class DepositoService {

    private final DepositoRepositoryImpl depositoRepository;

    public DepositoService() {
        this.depositoRepository = new DepositoRepositoryImpl();
    }

    public ResponseDTO all() {
        List<DepositoDTO> depositos = null;
        String error = null;

        try {
            depositos = depositoRepository.getAllDepositos();
        } catch (Exception e) {
            error = "Error al obtener los depósitos: " + e.getMessage();
        }

        String title = "Lista de Depósitos";
        String[][] data = null;

        if (depositos != null) {
            data = new String[depositos.size() + 1][6];
            data[0] = new String[] { "ID", "COMPROBANTE", "MONTO", "SALDO", "TIPO_PAGO", "RESERVA_ID" };

            for (int i = 0; i < depositos.size(); i++) {
                DepositoDTO d = depositos.get(i);
                data[i + 1][0] = d.getId();
                data[i + 1][1] = d.getComprobante();
                data[i + 1][2] = String.valueOf(d.getMonto());
                data[i + 1][3] = String.valueOf(d.getSaldo());
                data[i + 1][4] = d.getTipoPago();
                data[i + 1][5] = d.getReserva_id();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> depositos = null;
        String error = null;

        try {
            depositos = depositoRepository.getAtrDepositos(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener depósitos: " + e.getMessage();
        }

        String title = "Lista de Depósitos por Atributos";
        String[][] data = null;

        if (depositos != null) {
            data = new String[depositos.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < depositos.size(); i++) {
                System.arraycopy(depositos.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        DepositoDTO deposito = new DepositoDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            deposito.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!deposito.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar depósito", null, error);
        }

        try {
            deposito = depositoRepository.findDeposito(deposito.getId());
        } catch (Exception e) {
            error = "Error al buscar depósito: " + e.getMessage();
            deposito = null;
        }

        return new ResponseDTO("Mostrar depósito", deposito != null ? deposito.DepositoToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        DepositoDTO deposito = new DepositoDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            deposito.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (deposito.isValidCreate()) {
                deposito = depositoRepository.createDeposito(
                    deposito.getComprobante(),
                    deposito.getMonto(),
                    deposito.getSaldo(),
                    deposito.getTipoPago(),
                    deposito.getReserva_id()
                );
            } else {
                error = "Datos inválidos para crear depósito";
            }
        } catch (Exception e) {
            error = "Error al crear depósito: " + e.getMessage();
        }

        return new ResponseDTO("Crear depósito", deposito.DepositoToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        DepositoDTO depositoRequest = new DepositoDTO();

        for (String[] atrVal : atributosValor) {
            depositoRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!depositoRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar depósito", null, error);
        }

        try {
            DepositoDTO deposito = depositoRepository.findDeposito(depositoRequest.getId());
            if (deposito == null) {
                error = "Depósito no encontrado";
                return new ResponseDTO("Actualizar depósito", null, error);
            }

            if (depositoRequest.getComprobante() != null) deposito.setComprobante(depositoRequest.getComprobante());
            if (depositoRequest.getMonto() != -1) deposito.setMonto(depositoRequest.getMonto());
            if (depositoRequest.getSaldo() != -1) deposito.setSaldo(depositoRequest.getSaldo());
            if (depositoRequest.getTipoPago() != null) deposito.setTipoPago(depositoRequest.getTipoPago());
            if (depositoRequest.getReserva_id() != null) deposito.setReserva_id(depositoRequest.getReserva_id());

            deposito = depositoRepository.updateDeposito(deposito);
            return new ResponseDTO("Actualizar depósito", deposito.DepositoToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar depósito: " + e.getMessage();
            return new ResponseDTO("Actualizar depósito", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        DepositoDTO deposito = new DepositoDTO();

        for (String[] atrVal : atributosValor) {
            deposito.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!deposito.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar depósito", null, error);
        }

        try {
            boolean deleted = depositoRepository.deleteDepositoById(deposito.getId());
            if (!deleted) {
                error = "No se pudo eliminar el depósito";
            }
        } catch (Exception e) {
            error = "Error al eliminar depósito: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar depósito", null, error);
    }
}

