```mermaid
sequenceDiagram
    autonumber
    actor U as Solicitante
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant S as UsuarioServicio
    participant P as UsuarioRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: REGISTRAR_SOLICITANTE[rol_id, nombre, apellido, contrasenia]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: registrarSolicitante(comando)
    S->>P: buscarPorCorreo(correo)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: búsqueda realizada
    S->>P: crear(usuario)
    P->>D: INSERT usuario
    D-->>P: usuario insertado
    P-->>S: usuario creado
    S->>S: armarRespuesta(titulo, usuarios)
    S-->>A: solicitante registrado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
