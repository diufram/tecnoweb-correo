
package com.tecnoweb.correo.ticket;

import java.util.List;

/**
 *
 * @author isais
 */
public interface TicketsRepository {

    List<TicketsDTO> getAllTickets();

    List<String[]> getAtrTickets(String[] atributos, String atrs);

    TicketsDTO findTicket(String id);

    TicketsDTO createTicket(String nro, String detalles, String estado, String reserva_id);

    TicketsDTO updateTicket(TicketsDTO ticket);

    boolean deleteTicketById(String id);
}
