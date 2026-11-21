# CU1 - Diagrama de secuencia: REGISTRAR_TECNICO

Caso exitoso. El Director ejecuta un comando restringido: `verificarAcceso` consulta el rol del remitente. Un diagrama por comando; los errores se documentan en la tabla de errores de cada caso de uso (`docs/CU01 - Gestión de Usuarios.md`).

Convenciones:
- Las **llamadas** (línea continua) llevan solo el nombre del método, igual que en el código. Las llamadas a sí mismo no llevan retorno.
- Los **retornos** (línea punteada) existen solo entre participantes distintos y son **textos cortos** que dicen qué vuelve, por ejemplo `usuario insertado`.
- Solo se dibuja el **caso óptimo**: los retornos de la base de datos no describen ausencias ni errores (por eso dicen "consulta realizada").
- Todo comando que crea o modifica un registro responde con **el registro guardado** (ver `docs/Comandos globales.md`).
- `enviarRespuesta` devuelve `void`, por eso no tiene retorno.
- Se omiten los logs (`Bitacora`), el borrado del correo del servidor POP3 (`marcarComoBorrado`), los pasos internos de `Pop3MailListener` antes de `analizar`, la búsqueda del servicio (`atiende`), el armado del HTML dentro de `enviarRespuesta` (`dibujarRespuesta`), el `MotorValidacion` que `verificarCampos` usa por dentro, el método del comando que `ejecutar` invoca y el auxiliar que arma el usuario nuevo. `ejecutar` es de `ServicioComandos`, de la que hereda `UsuarioServicio`.

```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant S as UsuarioServicio
    participant P as UsuarioRepositorio
    participant D as PostgreSQL
    participant E as ServicioSmtp
    participant C as ClienteSmtp

    U->>L: REGISTRAR_TECNICO[nombre, apellido, correo, contrasenia]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>S: ejecutar(comando)
    S->>S: verificarAcceso(comando, solicitado)
    S->>S: rolActivoDe(correo)
    S->>P: buscarPorCorreo(correo)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: búsqueda realizada
    S->>S: verificarCampos(comando, solicitado)
    S->>P: buscarPorCorreo(correo)
    P->>D: SELECT usuario
    D-->>P: consulta realizada
    P-->>S: búsqueda realizada
    S->>P: guardar(usuario)
    P->>D: INSERT usuario
    D-->>P: usuario insertado
    P-->>S: usuario guardado
    S->>S: armarRespuesta(titulo, usuarios)
    S-->>A: técnico registrado
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(correo)
    C->>U: Correo con la respuesta
```
