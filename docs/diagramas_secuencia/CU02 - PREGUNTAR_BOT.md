```mermaid
sequenceDiagram
    autonumber
    actor U as Visitante
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant S as ConversacionServicio
    participant R as ConversacionRepositorio
    participant F as FaqRepositorio
    participant P as UsuarioRepositorio
    participant G as ClienteLlm
    participant M as API del modelo
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: PREGUNTAR_BOT[nueva, texto]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: preguntarBot(comando)
    S->>R: contarConsultasUltimaHora(correo)
    R->>D: SELECT mensaje
    D-->>R: consulta realizada
    R-->>S: consultas contadas
    S->>R: crearConversacion(conversacion)
    R->>D: INSERT conversacion
    D-->>R: conversacion insertada
    R-->>S: conversacion creada
    S->>F: listarActivas()
    F->>D: SELECT faq
    D-->>F: consulta realizada
    F-->>S: faqs encontradas
    S->>P: buscarPorCorreo(correo)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: búsqueda realizada
    S->>G: responder(faqs, historial, texto)
    G->>M: solicitud de respuesta
    M-->>G: respuesta del modelo
    G-->>S: respuesta del bot
    S->>R: registrarMensajes(conversacion, emisor, texto, respuesta)
    R->>D: INSERT mensaje
    D-->>R: mensajes insertados
    R->>D: UPDATE conversacion
    D-->>R: conversacion actualizada
    R-->>S: mensajes registrados
    S->>S: armarRespuesta(conversacion, texto, respuesta)
    S-->>A: respuesta del bot
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
