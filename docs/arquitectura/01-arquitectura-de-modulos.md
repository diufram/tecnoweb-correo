# Arquitectura de módulos

Un módulo es un dominio (usuario, ticket, faq…), no una operación. Los modelos están en `core/models`, porque varios dominios comparten datos. Cada modelo trae su mapeo y sus consultas: `Usuario.buscarPorCi(ci)`, `usuario.crear()`, `usuario.actualizar()`, `usuario.eliminar()`. `crear` y `actualizar` devuelven el modelo con los valores que puso la base. Las relaciones se cargan al pedirlas (`usuario.getRol()`).

```
modules/usuario/
├── UsuarioComandos.java     declara los comandos: nombre, roles, uso y qué acción ejecutan
├── UsuarioControlador.java  una acción por comando: valida los campos y llama al servicio
└── UsuarioServicio.java     reglas de negocio y transacciones
```

Módulos que existen: `usuario` (CU1), `interaccion` (CU2, con el bot y su base de conocimiento), `categoria`, `prioridad` y `faq` (CU3), `ticket` y `asignacion` (CU4 y la respuesta del equipo del CU5), `notificacion` (CU5), `bandeja` (CU6: bandejas e historial de tickets) `auditoria` (CU6: conversaciones del bot) `metricas` (CU7: FRT y MTTR) y `reporte` (CU8: reportes y estadísticas).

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
registrador.comando("INSERT_CATEGORIA")
        .roles(RolSistema.DIRECTOR)
        .uso("INSERT_CATEGORIA[nombre:string, descripcion:string]")
        .ejecuta(controlador::insertar);
```

Con `.publico()` el comando no exige usuario (así son `LIST_CATEGORIA` y `LIST_PRIORIDAD`). `uso(...)` es el texto que muestra `HELP[]`: los parámetros obligatorios sin marca y los opcionales con `?`, por ejemplo `UPDATE_CATEGORIA[id:int, nombre?:string, descripcion?:string, activo?:boolean]`. Los roles se validan por el código del rol y su `es_interno`.

## Una acción

```java
public Respuesta insertar(Comando comando, String correoRemitente) {
    comando.verificarParametros("nombre", "descripcion");
    Validador v = new Validador(comando::valor);
    String nombre = v.campo("nombre").texto().requerido()
            .minCaracteres(Categoria.NOMBRE_MIN).maxCaracteres(Categoria.NOMBRE_MAX).valor();
    String descripcion = v.campo("descripcion").texto().requerido()
            .minCaracteres(1).maxCaracteres(Categoria.DESCRIPCION_MAX).valor();
    v.verificar();
    return detalleDe("Categoría Creada", servicio.insertar(nombre, descripcion));
}
```

- Un campo opcional se valida igual, sin `requerido()`: si no llega, vale `null` y el servicio lo trata como "sin cambio".
- Las reglas se encadenan directamente en cada campo, sin constantes intermedias.
- Los límites salen de las constantes del modelo (`Categoria.NOMBRE_MIN`, `Categoria.NOMBRE_MAX`), para que la validación y la columna coincidan.
- Los comandos que necesitan el cuerpo del correo, sus adjuntos o su `Message-ID` los leen con `ContextoDeCorreo.actual()`. Es el caso de `INSERT_TICKET` (la descripción es el cuerpo) y `INSERT_TICKET_MENSAJE`.
- Cuando un comando se comporta distinto según el rol (el técnico solo ve lo suyo), el controlador decide el alcance y se lo pasa al servicio como un dato, por ejemplo el CI del técnico al que se limita; el servicio aplica la regla.

## Respuestas

La acción devuelve una `Respuesta` y no sabe nada de HTML. Hay cuatro tipos, y `PlantillaHtml` tiene una plantilla para cada uno:

| Tipo | Cuándo | Contenido |
|---|---|---|
| `Respuesta.Tabla` | listados | título, encabezados y filas |
| `Respuesta.Detalle` | un registro | título y pares campo → valor |
| `Respuesta.Mensaje` | confirmaciones | título y subtítulo |
| `Respuesta.Compuesta` | varias partes en un correo | título y una lista de respuestas, por ejemplo la ficha de un ticket más su línea de tiempo |

## Reglas

1. El módulo depende del core; el core no depende de ningún módulo.
2. Un módulo no importa clases de otro módulo. Lo que varios módulos necesitan va al core: el historial y las notificaciones, la paginación y las consultas de los modelos. Cuando un módulo debe participar en un flujo del core (reconocer las respuestas a un ticket), el core define una interfaz (`ManejadorDeRespuestaDeHilo`) y `Sistema` la conecta.
3. El controlador valida formato; el servicio valida negocio. El servicio no lee parámetros del correo ni verifica roles.
4. Los roles de cada comando se declaran al registrarlo; los comprueba el procesador antes de llamar al controlador.
5. Los errores se lanzan, no se capturan: suben hasta el manejador de errores.

## Agregar un módulo

1. Modelos en `core/models`, si hacen falta tablas (con su script `V<n>__crear_<tabla>.sql` en `db/migration`).
2. El servicio con los casos de uso.
3. El controlador con la declaración de comandos.
4. Registrarlo en `Sistema.construir` con `registrador.registrar(...)`.
5. Tests del servicio (con `BaseDeDatosDePrueba`, una base PostgreSQL temporal) y del controlador (a través de `ProcesadorDeComandos`).
