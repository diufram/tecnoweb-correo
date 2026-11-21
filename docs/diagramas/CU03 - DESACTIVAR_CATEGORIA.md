```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as CategoriaServicio
    participant P as CategoriaRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: DESACTIVAR_CATEGORIA[categoria_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: desactivar(comando)
    S->>P: buscarPorId(categoriaId)
    P->>D: SELECT categoria
    D-->>P: consulta realizada
    P-->>S: categoria encontrada
    S->>P: desactivar(categoriaId)
    P->>D: UPDATE categoria
    D-->>P: categoria desactivada
    P-->>S: categoria desactivada
    S->>S: armarRespuesta(titulo, categorias)
    S-->>A: categoria desactivada
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
