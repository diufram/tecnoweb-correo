/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.service;

import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.reserva_servicios.ReservaServicioDTO;
import com.tecnoweb.correo.reserva_servicios.ReservaServicioRepositoryImpl;
import java.util.List;

public class ReservaServicioService {

    private final ReservaServicioRepositoryImpl reservaServicioRepository;

    public ReservaServicioService() {
        this.reservaServicioRepository = new ReservaServicioRepositoryImpl();
    }

    public ResponseDTO all() {
        List<ReservaServicioDTO> reservasServicios = null;
        String error = null;

        try {
            reservasServicios = reservaServicioRepository.getAllReservaServicios();
        } catch (Exception e) {
            error = "Error al obtener los registros de reserva-servicio: " + e.getMessage();
        }

        String title = "Lista de Reserva-Servicio";
        String[][] data = null;

        if (reservasServicios != null) {
            data = new String[reservasServicios.size() + 1][3];
            data[0] = new String[] { "ID", "RESERVA_ID", "SERVICIO_ID" };

            for (int i = 0; i < reservasServicios.size(); i++) {
                ReservaServicioDTO rs = reservasServicios.get(i);
                data[i + 1][0] = rs.getId();
                data[i + 1][1] = rs.getReserva_id();
                data[i + 1][2] = rs.getServicio_id();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> reservasServicios = null;
        String error = null;

        try {
            reservasServicios = reservaServicioRepository.getAtrReservaServicios(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener registros de reserva-servicio: " + e.getMessage();
        }

        String title = "Lista de Reserva-Servicio por Atributos";
        String[][] data = null;

        if (reservasServicios != null) {
            data = new String[reservasServicios.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < reservasServicios.size(); i++) {
                System.arraycopy(reservasServicios.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        ReservaServicioDTO reservaServicio = new ReservaServicioDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            reservaServicio.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!reservaServicio.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar reserva-servicio", null, error);
        }

        try {
            reservaServicio = reservaServicioRepository.findReservaServicio(reservaServicio.getId());
        } catch (Exception e) {
            error = "Error al buscar reserva-servicio: " + e.getMessage();
            reservaServicio = null;
        }

        return new ResponseDTO("Mostrar reserva-servicio", reservaServicio != null ? reservaServicio.ReservaServicioToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        ReservaServicioDTO reservaServicio = new ReservaServicioDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            reservaServicio.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (reservaServicio.isValidCreate()) {
                reservaServicio = reservaServicioRepository.createReservaServicio(
                    reservaServicio.getReserva_id(),
                    reservaServicio.getServicio_id()
                );
            } else {
                error = "Datos inválidos para crear reserva-servicio";
            }
        } catch (Exception e) {
            error = "Error al crear reserva-servicio: " + e.getMessage();
        }

        return new ResponseDTO("Crear reserva-servicio", reservaServicio.ReservaServicioToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        ReservaServicioDTO reservaServicioRequest = new ReservaServicioDTO();

        for (String[] atrVal : atributosValor) {
            reservaServicioRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!reservaServicioRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar reserva-servicio", null, error);
        }

        try {
            ReservaServicioDTO reservaServicio = reservaServicioRepository.findReservaServicio(reservaServicioRequest.getId());
            if (reservaServicio == null) {
                error = "Registro de reserva-servicio no encontrado";
                return new ResponseDTO("Actualizar reserva-servicio", null, error);
            }

            if (reservaServicioRequest.getReserva_id() != null) reservaServicio.setReserva_id(reservaServicioRequest.getReserva_id());
            if (reservaServicioRequest.getServicio_id() != null) reservaServicio.setServicio_id(reservaServicioRequest.getServicio_id());

            reservaServicio = reservaServicioRepository.updateReservaServicio(reservaServicio);
            return new ResponseDTO("Actualizar reserva-servicio", reservaServicio.ReservaServicioToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar reserva-servicio: " + e.getMessage();
            return new ResponseDTO("Actualizar reserva-servicio", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        ReservaServicioDTO reservaServicio = new ReservaServicioDTO();

        for (String[] atrVal : atributosValor) {
            reservaServicio.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!reservaServicio.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar reserva-servicio", null, error);
        }

        try {
            boolean deleted = reservaServicioRepository.deleteReservaServicioById(reservaServicio.getId());
            if (!deleted) {
                error = "No se pudo eliminar el registro de reserva-servicio";
            }
        } catch (Exception e) {
            error = "Error al eliminar reserva-servicio: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar reserva-servicio", null, error);
    }
}

