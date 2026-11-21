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
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: LISTAR_TICKET[*]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: listar(comando)
    S->>Q: buscarPorCorreo(correo)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>S: usuario encontrado
    S->>P: listar()
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: tickets encontrados
    S->>X: listarActivas()
    X->>D: SELECT asignacion
    D-->>X: consulta realizada
    X-->>S: asignaciones encontradas
    S->>S: armarRespuesta(titulo, tickets, asignaciones)
    S-->>A: tickets listados
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
