# Arquitectura de módulos

Un módulo es un dominio (usuario, ticket, faq…), no una operación. Los repositorios están en `core/repositorios`, porque varios dominios comparten datos.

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
| Servicio | Reglas de negocio ("el correo ya existe"). Agrupa varios repositorios en una transacción con `transacciones.ejecutar(() -> ...)`. Lanza `ErrorAplicacion` con un mensaje claro. |
| Repositorio | Consultas y persistencia, sin reglas. |

No hay DTO: el controlador recibe un `ComandoLeido` y lee cada campo con `comando.valor(posicion)`.

## Declaración de un comando

```java
registrador.comando("REGISTRAR_TECNICO")
        .roles(RolSistema.DIRECTOR)
        .uso("REGISTRAR_TECNICO[nombre: texto, apellido: texto, correo: correo, contrasenia: texto]")
        .ejecuta(controlador::registrarTecnico);
```

Con `.publico()` el comando no exige usuario. `uso(...)` es el texto que muestra `AYUDA[*]`.

## Una acción

```java
private Respuesta registrarTecnico(ComandoLeido comando, String correoRemitente) {
    comando.verificarCantidad(4);
    Validador validador = new Validador();
    String nombre = validador.texto("nombre", comando.valor(0), new Obligatorio<>(),
            new Longitud(Usuario.NOMBRE_MIN, Usuario.NOMBRE_MAX), new SoloLetras());
    String correo = validador.correo("correo", comando.valor(2), new Obligatorio<>());
    validador.verificar();
    return respuestas.deUsuario("Técnico Registrado", servicio.registrarTecnico(nombre, ..., correo, ...));
}
```

- Un campo opcional se valida igual, sin `Obligatorio`: si no llega, vale `null` y el servicio lo trata como "sin cambio".
- Las reglas del core se usan directamente en cada campo, sin constantes intermedias.
- Los límites salen de las constantes de la entidad (`Usuario.NOMBRE_MIN`, `Usuario.NOMBRE_MAX`), para que la validación y la columna coincidan.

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
3. El controlador valida formato; el servicio valida negocio. El servicio no lee posiciones ni verifica roles.
4. Los roles de cada comando se declaran al registrarlo; los comprueba el procesador antes de llamar al controlador.
5. Los errores se lanzan, no se capturan: suben hasta el manejador de errores.

## Agregar un módulo

1. Entidades en `core/models` y repositorio en `core/repositorios`, si hacen falta tablas.
2. El servicio con los casos de uso.
3. El controlador con la declaración de comandos.
4. Registrarlo en `Sistema.construir` con `registrador.registrar(...)`.
5. Tests del servicio (repositorios simulados) y del controlador (a través de `ProcesadorDeComandos`).
