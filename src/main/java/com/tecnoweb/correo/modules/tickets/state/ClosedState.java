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
        throw new IllegalStateException(
                "El ticket esta CERRADO y ya no admite nuevas respuestas. "
                        + "Por favor abre un nuevo ticket enviando "
                        + "INSERT_TICKET[asunto=\"...\", descripcion=\"...\", categoria=[1], prioridad=1] "
                        + "para atender tu problema.");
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
