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
    participant G as CategoriaRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: CLASIFICAR_TICKET[ticket_id, categoria_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: clasificar(comando)
    S->>P: buscarPorId(ticketId)
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: ticket encontrado
    S->>X: esTecnicoAsignado(ticketId, correo)
    X->>D: SELECT asignacion
    D-->>X: consulta realizada
    X-->>S: permiso verificado
    S->>G: buscarPorId(categoriaId)
    G->>D: SELECT categoria
    D-->>G: consulta realizada
    G-->>S: categoria encontrada
    S->>P: clasificar(ticketId, categoriaId)
    P->>D: UPDATE ticket
    D-->>P: ticket clasificado
    P-->>S: ticket clasificado
    S->>S: armarRespuesta(titulo, tickets)
    S-->>A: ticket clasificado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
