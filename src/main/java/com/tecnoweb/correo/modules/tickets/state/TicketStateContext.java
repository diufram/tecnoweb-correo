package com.tecnoweb.correo.modules.tickets.state;

import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

/**
 * Context for the classic {@link TicketState} pattern, delegating lifecycle
 * transitions to the current state implementation and synchronizing {@link Ticket#setStatus(String)}.
 */
public class TicketStateContext {

    private final Ticket ticket;
    private TicketState currentState;

    private TicketStateContext(Ticket ticket, TicketState currentState) {
        this.ticket = Objects.requireNonNull(ticket, "Ticket cannot be null.");
        this.currentState = Objects.requireNonNull(currentState, "TicketState cannot be null.");
    }

    public static TicketStateContext fromTicket(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("Ticket cannot be null.");
        }
        return new TicketStateContext(ticket, resolveState(ticket.getStatus()));
    }

    public static TicketState resolveState(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case WaitingState.STATUS -> new WaitingState();
            case WaitingForClientState.STATUS -> new WaitingForClientState();
            case ClientWaitingResponseState.STATUS -> new ClientWaitingResponseState();
            case ResolvedState.STATUS -> new ResolvedState();
            case ClosedState.STATUS -> new ClosedState();
            default -> throw new IllegalStateException("Unsupported ticket status: '" + status + "'.");
        };
    }

    public void onClientReply() {
        currentState.onClientReply(this);
    }

    public void onSupportReply(LocalDateTime timestamp) {
        currentState.onSupportReply(this, timestamp);
    }

    public void resolve(LocalDateTime timestamp) {
        currentState.resolve(this, timestamp);
    }

    public void close(LocalDateTime timestamp) {
        currentState.close(this, timestamp);
    }

    public void transitionTo(TicketState nextState) {
        this.currentState = Objects.requireNonNull(nextState, "Next TicketState cannot be null.");
        this.ticket.setStatus(nextState.getName());
    }

    public Ticket getTicket() {
        return ticket;
    }

    public TicketState getCurrentState() {
        return currentState;
    }
}
