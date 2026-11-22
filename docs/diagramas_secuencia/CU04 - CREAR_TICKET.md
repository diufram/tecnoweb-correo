```mermaid
sequenceDiagram
    autonumber
    actor U as Solicitante
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as TicketServicio
    participant P as TicketRepositorio
    participant K as ConversacionRepositorio
    participant N as NotificacionServicio
    participant R as NotificacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: CREAR_TICKET[conversacion_id, asunto, descripcion]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: crear(comando)
    S->>K: buscarPorId(conversacionId)
    K->>D: SELECT conversacion
    D-->>K: consulta realizada
    K-->>S: conversacion encontrada
    S->>Q: buscarPorCorreo(correo)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>S: usuario encontrado
    S->>P: crear(ticket)
    P->>D: INSERT ticket
    D-->>P: ticket insertado
    P->>D: UPDATE conversacion
    D-->>P: conversacion escalada
    P-->>S: ticket creado
    S->>N: notificar(ticket, ticket_creado, detalle)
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
    S-->>A: ticket creado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
