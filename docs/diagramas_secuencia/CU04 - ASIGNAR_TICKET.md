```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as AsignacionServicio
    participant P as TicketRepositorio
    participant X as AsignacionRepositorio
    participant N as NotificacionServicio
    participant R as NotificacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: ASIGNAR_TICKET[ticket_id, tecnico_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: asignar(comando)
    S->>P: buscarPorId(ticketId)
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: ticket encontrado
    S->>Q: buscarPorId(tecnicoId)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>S: tecnico encontrado
    S->>X: esTecnicoAsignado(ticketId, correo)
    X->>D: SELECT asignacion
    D-->>X: consulta realizada
    X-->>S: asignacion verificada
    S->>X: asignar(ticketId, tecnicoId)
    X->>D: UPDATE asignacion
    D-->>X: asignacion anterior reasignada
    X->>D: INSERT asignacion
    D-->>X: asignacion insertada
    X->>D: UPDATE ticket
    D-->>X: ticket asignado
    X-->>S: ticket asignado
    S->>N: notificar(ticket, ticket_asignado, detalle)
    N->>X: buscarTecnicoActivo(ticketId)
    X->>D: SELECT asignacion
    D-->>X: consulta realizada
    X-->>N: tecnico encontrado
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
    S->>S: armarRespuesta(ticket, tecnico, reasignado)
    S-->>A: ticket asignado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
