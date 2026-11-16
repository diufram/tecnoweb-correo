package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

/**
 * State ({@code CLIENTE_ESPERANDO_RESPUESTA}) after a client or external sender replies on the thread.
 */
public class ClientWaitingResponseState implements TicketState {

    public static final String STATUS = "CLIENTE_ESPERANDO_RESPUESTA";

    @Override
    public String getName() {
        return STATUS;
    }

    @Override
    public void onClientReply(TicketStateContext context) {
        // Remains in CLIENTE_ESPERANDO_RESPUESTA when the client sends consecutive replies.
    }

    @Override
    public void onSupportReply(TicketStateContext context, LocalDateTime timestamp) {
        if (context.getTicket().getRespondedAt() == null) {
            context.getTicket().setRespondedAt(timestamp);
        }
        context.transitionTo(new WaitingForClientState());
    }

    @Override
    public void resolve(TicketStateContext context, LocalDateTime timestamp) {
        context.getTicket().setResolvedAt(timestamp);
        context.transitionTo(new ResolvedState());
    }

    @Override
    public void close(TicketStateContext context, LocalDateTime timestamp) {
        context.getTicket().setClosedAt(timestamp);
        context.transitionTo(new ClosedState());
    }
}
