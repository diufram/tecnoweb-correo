```mermaid
sequenceDiagram
    autonumber
    actor U as Director o Técnico
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as ReporteServicio
    participant R as ConversacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: REPORTE_BOT[*]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: reporteBot(comando)
    S->>R: listar()
    R->>D: SELECT conversacion
    D-->>R: consulta realizada
    R-->>S: conversaciones encontradas
    S->>S: armarRespuesta(titulo, delPeriodo)
    S-->>A: reporte del bot
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
