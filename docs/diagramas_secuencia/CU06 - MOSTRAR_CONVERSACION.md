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

    U->>L: MOSTRAR_CONVERSACION[conversacion_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: mostrar(comando)
    S->>R: buscarPorId(conversacionId)
    R->>D: SELECT conversacion
    D-->>R: consulta realizada
    R-->>S: conversacion encontrada
    S->>R: listarMensajes(conversacionId)
    R->>D: SELECT mensaje
    D-->>R: consulta realizada
    R-->>S: mensajes encontrados
    S->>P: buscarPorConversacion(conversacionId)
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: ticket encontrado
    S->>S: armarRespuesta(titulo, conversacion, mensajes, ticket)
    S-->>A: conversacion consultada
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
