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

    U->>L: ACTUALIZAR_USUARIO[usuario_id, ...]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: verificarAcceso(remitente, roles)
    S->>P: tieneRol(correo, roles)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: rol verificado
    S-->>A: acceso verificado
    A->>S: actualizar(comando)
    S->>P: buscarPorId(usuarioId)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: usuario encontrado
    S->>P: actualizar(usuario)
    P->>D: UPDATE usuario
    D-->>P: usuario actualizado
    P-->>S: usuario actualizado
    S->>S: armarRespuesta(titulo, usuarios)
    S-->>A: usuario actualizado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
