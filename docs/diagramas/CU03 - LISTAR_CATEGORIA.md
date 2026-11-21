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

    U->>L: LISTAR_CATEGORIA[*]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: listar(comando)
    S->>P: listar()
    P->>D: SELECT categoria
    D-->>P: consulta realizada
    P-->>S: categorias encontradas
    S->>S: armarRespuesta(titulo, categorias)
    S-->>A: categorias listadas
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
