
package com.tecnoweb.correo.service;


import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.reservas.ReservaDTO;
import com.tecnoweb.correo.reservas.ReservaRepositoryImpl;
import java.util.List;

public class ReservaService {

    private final ReservaRepositoryImpl reservaRepository;

    public ReservaService() {
        this.reservaRepository = new ReservaRepositoryImpl();
    }

    public ResponseDTO all() {
        List<ReservaDTO> reservas = null;
        String error = null;

        try {
            reservas = reservaRepository.getAllReservas();
        } catch (Exception e) {
            error = "Error al obtener las reservas: " + e.getMessage();
        }

        String title = "Lista de Reservas";
        String[][] data = null;

        if (reservas != null) {
            data = new String[reservas.size() + 1][5];
            data[0] = new String[] { "ID", "FECHA", "HORA", "ESTADO", "CLIENTE_ID" };

            for (int i = 0; i < reservas.size(); i++) {
                ReservaDTO r = reservas.get(i);
                data[i + 1][0] = r.getId();
                data[i + 1][1] = r.getFecha();
                data[i + 1][2] = r.getHora();
                data[i + 1][3] = r.getEstado() != null ? r.getEstado().toString() : "";
                data[i + 1][4] = r.getClienteId();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> reservas = null;
        String error = null;

        try {
            reservas = reservaRepository.getAtrReservas(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener reservas: " + e.getMessage();
        }

        String title = "Lista de Reservas por Atributos";
        String[][] data = null;

        if (reservas != null) {
            data = new String[reservas.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < reservas.size(); i++) {
                System.arraycopy(reservas.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        ReservaDTO reserva = new ReservaDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            reserva.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!reserva.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar reserva", null, error);
        }

        try {
            reserva = reservaRepository.findReserva(reserva.getId());
        } catch (Exception e) {
            error = "Error al buscar reserva: " + e.getMessage();
            reserva = null;
        }

        return new ResponseDTO("Mostrar reserva", reserva != null ? reserva.ReservaToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        ReservaDTO reserva = new ReservaDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            reserva.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (reserva.isValidCreate()) {
                reserva = reservaRepository.createReserva(
                    reserva.getFecha(),
                    reserva.getHora(),
                    reserva.getEstado() != null ? reserva.getEstado().toString() : null,
                    reserva.getClienteId()
                );
            } else {
                error = "Datos inválidos para crear reserva";
            }
        } catch (Exception e) {
            error = "Error al crear reserva: " + e.getMessage();
        }

        return new ResponseDTO("Crear reserva", reserva.ReservaToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        ReservaDTO reservaRequest = new ReservaDTO();

        for (String[] atrVal : atributosValor) {
            reservaRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!reservaRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar reserva", null, error);
        }

        try {
            ReservaDTO reserva = reservaRepository.findReserva(reservaRequest.getId());
            if (reserva == null) {
                error = "Reserva no encontrada";
                return new ResponseDTO("Actualizar reserva", null, error);
            }

            if (reservaRequest.getFecha() != null) reserva.setFecha(reservaRequest.getFecha());
            if (reservaRequest.getHora() != null) reserva.setHora(reservaRequest.getHora());
            if (reservaRequest.getEstado() != null) reserva.setEstado(reservaRequest.getEstado());
            if (reservaRequest.getClienteId() != null) reserva.setClienteId(reservaRequest.getClienteId());

            reserva = reservaRepository.updateReserva(reserva);
            return new ResponseDTO("Actualizar reserva", reserva.ReservaToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar reserva: " + e.getMessage();
            return new ResponseDTO("Actualizar reserva", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        ReservaDTO reserva = new ReservaDTO();

        for (String[] atrVal : atributosValor) {
            reserva.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!reserva.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar reserva", null, error);
        }

        try {
            boolean deleted = reservaRepository.deleteReservaById(reserva.getId());
            if (!deleted) {
                error = "No se pudo eliminar la reserva";
            }
        } catch (Exception e) {
            error = "Error al eliminar reserva: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar reserva", null, error);
    }
}

