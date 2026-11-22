```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant S as UsuarioServicio
    participant P as UsuarioRepositorio
    participant R as RolServicio
    participant RP as RolRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: LISTAR_ROL[*]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: verificarAcceso(remitente, roles)
    S->>P: tieneRol(correo, roles)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: rol verificado
    S-->>A: acceso verificado
    A->>R: listar(comando)
    R->>RP: listar()
    RP->>D: SELECT rol
    D-->>RP: consulta realizada
    RP-->>R: roles encontrados
    R-->>A: roles listados
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
