package com.tecnoweb.correo.modules.tickets.state;

import java.time.LocalDateTime;

public interface TicketState {

    String getName();

    void onClientReply(TicketStateContext context);

    void onSupportReply(TicketStateContext context, LocalDateTime timestamp);

    void resolve(TicketStateContext context, LocalDateTime timestamp);

    void close(TicketStateContext context, LocalDateTime timestamp);
}
