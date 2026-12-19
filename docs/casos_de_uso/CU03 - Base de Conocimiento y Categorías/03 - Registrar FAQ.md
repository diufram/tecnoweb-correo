# 03 · Registrar FAQ

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `REGISTRAR_FAQ[pregunta, respuesta]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [REGISTRAR_FAQ](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/REGISTRAR_FAQ.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con los datos.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos.
4. Crea una FAQ activa.
5. Responde con la FAQ creada.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `pregunta` | Obligatorio, texto de 5 a 500 caracteres | El campo 'pregunta' debe tener entre 5 y 500 caracteres. |
| `respuesta` | Obligatorio, texto de 5 a 500 caracteres | El campo 'respuesta' debe tener entre 5 y 500 caracteres. |

## Respuesta

Título **Faq Registrada**. Una fila con las columnas `Id`, `Pregunta`, `Respuesta`, `Activo`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |

## Criterios de aceptación

- [ ] Se crea una FAQ activa.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Se permiten duplicados: no hay validación de unicidad.
