```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as ConversacionServicio
    participant R as ConversacionRepositorio
    participant P as TicketRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: LISTAR_CONVERSACION[*]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: listar(comando)
    S->>R: listar()
    R->>D: SELECT conversacion
    D-->>R: consulta realizada
    R-->>S: conversaciones encontradas
    S->>P: listar()
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: tickets encontrados
    S->>S: armarRespuesta(titulo, conversaciones, tickets)
    S-->>A: conversaciones listadas
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
