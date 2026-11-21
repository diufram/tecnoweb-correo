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

    U->>L: REGISTRAR_TECNICO[nombre, apellido, correo, contrasenia]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: verificarAcceso(remitente, roles)
    S->>P: tieneRol(correo, roles)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: rol verificado
    S-->>A: acceso verificado
    A->>S: registrarTecnico(comando)
    S->>P: buscarPorCorreo(correo)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: búsqueda realizada
    S->>P: crear(usuario)
    P->>D: INSERT usuario
    D-->>P: usuario insertado
    P-->>S: usuario creado
    S->>S: armarRespuesta(titulo, usuarios)
    S-->>A: técnico registrado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
