
package com.tecnoweb.correo.service;

import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.ticket.TicketsDTO;
import com.tecnoweb.correo.ticket.TicketsRepositoryImpl;
import java.util.List;

public class TicketService {

    private final TicketsRepositoryImpl ticketsRepository;

    public TicketService() {
        this.ticketsRepository = new TicketsRepositoryImpl();
    }

    public ResponseDTO all() {
        List<TicketsDTO> tickets = null;
        String error = null;

        try {
            tickets = ticketsRepository.getAllTickets();
        } catch (Exception e) {
            error = "Error al obtener los tickets: " + e.getMessage();
        }

        String title = "Lista de Tickets";
        String[][] data = null;

        if (tickets != null) {
            data = new String[tickets.size() + 1][4];
            data[0] = new String[] { "ID", "NRO", "DETALLES", "RESERVA_ID" };

            for (int i = 0; i < tickets.size(); i++) {
                TicketsDTO t = tickets.get(i);
                data[i + 1][0] = t.getId();
                data[i + 1][1] = t.getNro();
                data[i + 1][2] = t.getDetalles();
                data[i + 1][3] = t.getReservaId();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> tickets = null;
        String error = null;

        try {
            tickets = ticketsRepository.getAtrTickets(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener tickets: " + e.getMessage();
        }

        String title = "Lista de Tickets por Atributos";
        String[][] data = null;

        if (tickets != null) {
            data = new String[tickets.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < tickets.size(); i++) {
                System.arraycopy(tickets.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        TicketsDTO ticket = new TicketsDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            ticket.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!ticket.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar ticket", null, error);
        }

        try {
            ticket = ticketsRepository.findTicket(ticket.getId());
        } catch (Exception e) {
            error = "Error al buscar ticket: " + e.getMessage();
            ticket = null;
        }

        return new ResponseDTO("Mostrar ticket", ticket != null ? ticket.TicketsToMatriz(): null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        TicketsDTO ticket = new TicketsDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            ticket.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (ticket.isValidCreate()) {
                ticket = ticketsRepository.createTicket(
                    ticket.getNro(),
                    ticket.getDetalles(),
                    ticket.getEstado(),
                    ticket.getReservaId()
                );
            } else {
                error = "Datos inválidos para crear ticket";
            }
        } catch (Exception e) {
            error = "Error al crear ticket: " + e.getMessage();
        }

        return new ResponseDTO("Crear ticket", ticket.TicketsToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        TicketsDTO ticketRequest = new TicketsDTO();

        for (String[] atrVal : atributosValor) {
            ticketRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!ticketRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar ticket", null, error);
        }

        try {
            TicketsDTO ticket = ticketsRepository.findTicket(ticketRequest.getId());
            if (ticket == null) {
                error = "Ticket no encontrado";
                return new ResponseDTO("Actualizar ticket", null, error);
            }

            if (ticketRequest.getNro() != null) ticket.setNro(ticketRequest.getNro());
            if (ticketRequest.getDetalles() != null) ticket.setDetalles(ticketRequest.getDetalles());
            if (ticketRequest.getEstado() != null) ticket.setEstado(ticketRequest.getEstado());
            if (ticketRequest.getReservaId() != null) ticket.setReservaId(ticketRequest.getReservaId());

            ticket = ticketsRepository.updateTicket(ticket);
            return new ResponseDTO("Actualizar ticket", ticket.TicketsToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar ticket: " + e.getMessage();
            return new ResponseDTO("Actualizar ticket", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        TicketsDTO ticket = new TicketsDTO();

        for (String[] atrVal : atributosValor) {
            ticket.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!ticket.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar ticket", null, error);
        }

        try {
            boolean deleted = ticketsRepository.deleteTicketById(ticket.getId());
            if (!deleted) {
                error = "No se pudo eliminar el ticket";
            }
        } catch (Exception e) {
            error = "Error al eliminar ticket: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar ticket", null, error);
    }
}
