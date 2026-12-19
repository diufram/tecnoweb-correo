# 02 · Registrar técnico

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `REGISTRAR_TECNICO[nombre, apellido, correo, contrasenia]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [REGISTRAR_TECNICO](<../../diagramas_secuencia/CU01 - Gestión de Usuarios/REGISTRAR_TECNICO.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el correo con el comando en el Asunto.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos.
4. Comprueba que el correo no esté registrado.
5. Crea el usuario activo con rol `TECNICO`.
6. Responde con el técnico creado.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `nombre` | Obligatorio, texto de 2 a 50 caracteres | El campo 'nombre' debe tener entre 2 y 50 caracteres. |
| `apellido` | Obligatorio, texto de 2 a 50 caracteres | El campo 'apellido' debe tener entre 2 y 50 caracteres. |
| `correo` | Obligatorio, formato válido, de 5 a 100 caracteres, único | El campo 'correo' debe ser un correo válido. |
| `contrasenia` | Obligatoria, texto de 6 a 50 caracteres | El campo 'contrasenia' debe tener entre 6 y 50 caracteres. |

## Respuesta

Título **Técnico Registrado**. Tabla con las columnas `Id`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`. Nunca incluye la contraseña.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo incorrecto | Mensajes de *Validaciones* |
| El correo ya está registrado | El correo '<correo>' ya está registrado. |

## Criterios de aceptación

- [ ] Se crea el usuario con rol Técnico, activo.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Se rechaza un correo ya registrado.
- [ ] El rol Director no se crea por comando.
- [ ] La contraseña nunca se devuelve.
