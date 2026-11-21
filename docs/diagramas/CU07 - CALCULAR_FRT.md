```mermaid
sequenceDiagram
    autonumber
    actor U as Director o Técnico
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as IndicadorServicio
    participant P as TicketRepositorio
    participant K as ConversacionRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: CALCULAR_FRT[*]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: calcularFrt(comando)
    S->>P: listar()
    P->>D: SELECT ticket
    D-->>P: consulta realizada
    P-->>S: tickets encontrados
    S->>K: listarPrimerasRespuestas()
    K->>D: SELECT mensaje
    D-->>K: consulta realizada
    K-->>S: primeras respuestas encontradas
    S->>S: armarRespuesta(titulo, etiquetas, total, duraciones)
    S-->>A: frt calculado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
