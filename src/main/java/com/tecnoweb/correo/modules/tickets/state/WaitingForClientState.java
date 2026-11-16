package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

/**
 * State ({@code ESPERANDO_POR_CLIENTE}) after support has replied and awaits client feedback.
 */
public class WaitingForClientState implements TicketState {

    public static final String STATUS = "ESPERANDO_POR_CLIENTE";

    @Override
    public String getName() {
        return STATUS;
    }

    @Override
    public void onClientReply(TicketStateContext context) {
        context.transitionTo(new ClientWaitingResponseState());
    }

    @Override
    public void onSupportReply(TicketStateContext context, LocalDateTime timestamp) {
        if (context.getTicket().getRespondedAt() == null) {
            context.getTicket().setRespondedAt(timestamp);
        }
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
