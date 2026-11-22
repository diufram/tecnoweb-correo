```mermaid
sequenceDiagram
    autonumber
    actor U as Director, Técnico o Solicitante
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as TicketServicio
    participant P as TicketRepositorio
    participant X as AsignacionRepositorio
    participant K as ConversacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: MOSTRAR_TICKET[ticket_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: mostrar(comando)
    S->>Q: buscarPorCorreo(correo)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>S: usuario encontrado
    S->>P: buscarPorId(ticketId)
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: ticket encontrado
    S->>X: listarPorTicket(ticketId)
    X->>D: SELECT asignacion
    D-->>X: consulta realizada
    X-->>S: asignaciones encontradas
    S->>K: listarMensajes(conversacionId)
    K->>D: SELECT mensaje
    D-->>K: consulta realizada
    K-->>S: mensajes encontrados
    S->>S: armarRespuesta(titulo, ticket, asignaciones, mensajes)
    S-->>A: ticket consultado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
