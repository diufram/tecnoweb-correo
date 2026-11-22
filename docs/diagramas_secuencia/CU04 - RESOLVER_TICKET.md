```mermaid
sequenceDiagram
    autonumber
    actor U as Técnico
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as TicketServicio
    participant P as TicketRepositorio
    participant X as AsignacionRepositorio
    participant N as NotificacionServicio
    participant R as NotificacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: RESOLVER_TICKET[ticket_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: resolver(comando)
    S->>P: buscarPorId(ticketId)
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: ticket encontrado
    S->>X: esTecnicoAsignado(ticketId, correo)
    X->>D: SELECT asignacion
    D-->>X: consulta realizada
    X-->>S: permiso verificado
    S->>P: resolver(ticketId)
    P->>D: UPDATE ticket
    D-->>P: ticket resuelto
    P-->>S: ticket resuelto
    S->>N: notificar(ticket, ticket_resuelto, detalle)
    loop cada destinatario
        N->>R: crear(notificacion)
        R->>D: INSERT notificacion
        D-->>R: notificacion insertada
        R-->>N: notificacion creada
        N->>E: enviarNotificacion(email, asunto, cuerpo)
        E->>C: entregar(email)
        C-->>E: correo entregado
        E-->>N: notificacion enviada
    end
    N-->>S: notificacion registrada
    S->>S: armarRespuesta(titulo, tickets)
    S-->>A: ticket resuelto
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
