package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

/**
 * Classic GoF State interface for {@link com.tecnoweb.correo.shared.infra.db.models.Ticket}
 * lifecycle transitions.
 */
public interface TicketState {

    String getName();

    void onClientReply(TicketStateContext context);

    void onSupportReply(TicketStateContext context, LocalDateTime timestamp);

    void resolve(TicketStateContext context, LocalDateTime timestamp);

    void close(TicketStateContext context, LocalDateTime timestamp);
}
