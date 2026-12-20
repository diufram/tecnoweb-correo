# 01 · Listar usuarios

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `LIST_USUARIO[rol_codigo="TEC", activo=true, pagina=1]` |
| Acceso | Director |
| Actores | Director |

## Parámetros

| Parámetro | Tipo | Obligatorio | Regla | Mensaje |
|---|---|---|---|---|
| `rol_codigo` | string | No | Código de un rol asignable: `DIR`, `TEC`, `DOC`, `EST`, `VIS` | El campo 'rol_codigo' debe ser uno de: DIR, TEC, DOC, EST, VIS. |
| `activo` | boolean | No | `true` o `false` | El campo 'activo' debe ser true o false. |
| `categoria_id` | int | No | Mayor que 0 | El campo 'categoria_id' debe ser un número entero mayor que 0. |
| `prioridad_codigo` | string | No | De 1 a 20 caracteres | El campo 'prioridad_codigo' debe tener entre 1 y 20 caracteres. |
| `buscar` | string | No | De 1 a 100 caracteres | El campo 'buscar' debe tener entre 1 y 100 caracteres. |
| `pagina` | int | No | Mayor que 0; por defecto 1 | El campo 'pagina' debe ser un número entero mayor que 0. |
| `limite` | int | No | De 1 a 100; por defecto 20 | El campo 'limite' debe estar entre 1 y 100. |

## Precondiciones

- El remitente es un usuario activo con rol `DIRECTOR`.

## Pasos

1. El Director envía el correo con el comando en el asunto.
2. El sistema verifica el remitente y valida los parámetros.
3. Aplica los filtros enviados. `buscar` filtra por nombre, apellido, CI o correo; `categoria_id` y `prioridad_codigo` dejan solo a quienes atienden esa categoría o prioridad.
4. Ordena por CI y toma la página pedida.
5. Responde con la tabla de usuarios.

## Respuesta

Título **Usuarios**. Tabla con las columnas `CI`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`, y debajo el total y la página: «Página 1 de 4, 73 registros». Si no hay coincidencias: «Operación completada sin resultados.». Nunca incluye la contraseña.

## Errores

| Código | Caso | Mensaje |
|---|---|---|
| E04 | Parámetro con tipo, longitud o valor incorrectos | Mensajes de *Parámetros* |
| E05 | Parámetro que el comando no define | El parámetro '<clave>' no existe en el comando LIST_USUARIO. Parámetros disponibles: … |
| E06 | Remitente sin permiso | No tienes permiso para ejecutar este comando. |

## Criterios de aceptación

- [ ] Sin parámetros lista la primera página de 20 usuarios, ordenados por CI.
- [ ] Cada filtro limita el resultado y varios filtros se combinan.
- [ ] `limite` mayor que 100 se rechaza.
- [ ] Solo el Director puede ejecutarlo.
- [ ] La contraseña nunca se devuelve.

## Ejemplos

```text
LIST_USUARIO[]
LIST_USUARIO[rol_codigo="TEC", activo=true, pagina=2]
LIST_USUARIO[buscar="rojas", limite=50]
```
