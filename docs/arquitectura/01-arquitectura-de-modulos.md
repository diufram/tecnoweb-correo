# Arquitectura de módulos

Un módulo es un dominio (usuario, ticket, faq…), no una operación. Los modelos están en `core/models`, porque varios dominios comparten datos. Cada modelo trae su mapeo y sus consultas: `Usuario.buscarPorCi(ci)`, `usuario.crear()`, `usuario.actualizar()`, `usuario.eliminar()`. `crear` y `actualizar` devuelven el modelo con los valores que puso la base. Las relaciones se cargan al pedirlas (`usuario.getRol()`).

```
modules/usuario/
├── UsuarioComandos.java     declara los comandos: nombre, roles, uso y qué acción ejecutan
├── UsuarioControlador.java  una acción por comando: valida los campos y llama al servicio
└── UsuarioServicio.java     reglas de negocio y transacciones
```

## Responsabilidades

| Pieza | Responsabilidad |
|---|---|
| Comandos (`ModuloDeComandos`) | Registra cada comando con sus roles y su texto de uso, y lo enlaza con una acción del controlador. |
| Controlador | Una acción por comando. Valida los campos con el `Validador` del core, llama al servicio con valores ya tipados y devuelve una `Respuesta` de uno de los tres tipos del core. |
| Servicio | Reglas de negocio ("el correo ya existe"). Llama a los modelos y usa `Db.transaccion(() -> ...)` solo cuando varias escrituras dependen unas de otras. Lanza `ErrorAplicacion` con un mensaje claro. |
| Modelo | Su tabla, su mapeo y sus consultas, sin reglas de negocio. |

No hay DTO: el controlador recibe un `Comando` y lee cada campo por su nombre con `comando.valor("clave")`.

## Declaración de un comando

```java
registrador.comando("REGISTRAR_TECNICO")
        .roles(RolSistema.DIRECTOR)
        .uso("REGISTRAR_TECNICO[nombre: texto, apellido: texto, correo: correo, contrasenia: texto]")
        .ejecuta(controlador::registrarTecnico);
```

Con `.publico()` el comando no exige usuario. `uso(...)` es el texto que muestra `HELP[]`.

## Una acción

```java
private Respuesta registrarTecnico(Comando comando, String correoRemitente) {
    comando.verificarParametros("nombre", "apellido", "correo", "telefono");
    Validador v = new Validador(comando::valor);
    String nombre = v.campo("nombre").texto().requerido()
            .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
    String correo = v.campo("correo").correo().requerido().valor();
    v.verificar();
    return respuestas.deUsuario("Técnico Registrado", servicio.registrarTecnico(nombre, ..., correo, ...));
}
```

- Un campo opcional se valida igual, sin `requerido()`: si no llega, vale `null` y el servicio lo trata como "sin cambio".
- Las reglas se encadenan directamente en cada campo, sin constantes intermedias.
- Los límites salen de las constantes del modelo (`Usuario.NOMBRE_MIN`, `Usuario.NOMBRE_MAX`), para que la validación y la columna coincidan.

## Respuestas

La acción devuelve una `Respuesta` y no sabe nada de HTML. Hay tres tipos, y `PlantillaHtml` tiene una plantilla para cada uno:

| Tipo | Cuándo | Contenido |
|---|---|---|
| `Respuesta.Tabla` | listados | título, encabezados y filas |
| `Respuesta.Detalle` | un registro | título y pares campo → valor |
| `Respuesta.Mensaje` | confirmaciones | título y subtítulo |

## Reglas

1. El módulo depende del core; el core no depende de ningún módulo.
2. Un módulo no importa clases de otro módulo.
3. El controlador valida formato; el servicio valida negocio. El servicio no lee parámetros del correo ni verifica roles.
4. Los roles de cada comando se declaran al registrarlo; los comprueba el procesador antes de llamar al controlador.
5. Los errores se lanzan, no se capturan: suben hasta el manejador de errores.

## Agregar un módulo

1. Modelos en `core/models`, si hacen falta tablas (con su script `V<n>__crear_<tabla>.sql` en `db/migration`).
2. El servicio con los casos de uso.
3. El controlador con la declaración de comandos.
4. Registrarlo en `Sistema.construir` con `registrador.registrar(...)`.
5. Tests del servicio (con `BaseDeDatosDePrueba`, una base PostgreSQL temporal) y del controlador (a través de `ProcesadorDeComandos`).
