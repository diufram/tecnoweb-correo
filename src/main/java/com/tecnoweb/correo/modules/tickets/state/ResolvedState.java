package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

/**
 * State ({@code RESUELTO}) when the ticket has been marked as resolved, reopening if the client replies.
 */
public class ResolvedState implements TicketState {

    public static final String STATUS = "RESUELTO";

    @Override
    public String getName() {
        return STATUS;
    }

    @Override
    public void onClientReply(TicketStateContext context) {
        context.getTicket().setResolvedAt(null);
        context.transitionTo(new ClientWaitingResponseState());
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
        // Already resolved.
    }

    @Override
    public void close(TicketStateContext context, LocalDateTime timestamp) {
        context.getTicket().setClosedAt(timestamp);
        context.transitionTo(new ClosedState());
    }
}
