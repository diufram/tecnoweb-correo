```mermaid
sequenceDiagram
    autonumber
    actor U as Visitante
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant S as ConversacionServicio
    participant R as ConversacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: BOT_RESOLVER[conversacion_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: botResolver(comando)
    S->>R: buscarPorId(id)
    R->>D: SELECT conversacion
    D-->>R: consulta realizada
    R-->>S: conversacion encontrada
    S->>R: resolver(id)
    R->>D: UPDATE conversacion
    D-->>R: conversacion resuelta
    R-->>S: conversacion resuelta
    S->>S: armarRespuesta(conversacion)
    S-->>A: conversacion resuelta
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
