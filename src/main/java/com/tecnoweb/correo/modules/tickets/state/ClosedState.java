package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

/**
 * Terminal state ({@code CERRADO}); rejects further replies or lifecycle transitions.
 */
public class ClosedState implements TicketState {

    public static final String STATUS = "CERRADO";

    @Override
    public String getName() {
        return STATUS;
    }

    @Override
    public void onClientReply(TicketStateContext context) {
        throw new IllegalStateException("Ticket is closed (CERRADO) and cannot receive new replies.");
    }

    @Override
    public void onSupportReply(TicketStateContext context, LocalDateTime timestamp) {
        throw new IllegalStateException("Ticket is closed (CERRADO) and cannot receive new replies.");
    }

    @Override
    public void resolve(TicketStateContext context, LocalDateTime timestamp) {
        throw new IllegalStateException("Ticket is closed (CERRADO) and cannot be resolved.");
    }

    @Override
    public void close(TicketStateContext context, LocalDateTime timestamp) {
        // Already closed.
    }
}
