package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

public class ClientWaitingResponseState implements TicketState {

    public static final String STATUS = "CLIENTE_ESPERANDO_RESPUESTA";

    @Override
    public String getName() {
        return STATUS;
    }

    @Override
    public void onClientReply(TicketStateContext context) {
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
