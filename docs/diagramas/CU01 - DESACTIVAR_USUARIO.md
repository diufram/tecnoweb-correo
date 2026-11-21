```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant S as UsuarioServicio
    participant P as UsuarioRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: DESACTIVAR_USUARIO[usuario_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: verificarAcceso(remitente, roles)
    S->>P: tieneRol(correo, roles)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: rol verificado
    S-->>A: acceso verificado
    A->>S: desactivar(comando)
    S->>P: buscarPorId(usuarioId)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: usuario encontrado
    S->>P: desactivar(usuarioId)
    P->>D: UPDATE usuario
    D-->>P: usuario desactivado
    P-->>S: usuario desactivado
    S->>S: armarRespuesta(titulo, usuarios)
    S-->>A: usuario desactivado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
