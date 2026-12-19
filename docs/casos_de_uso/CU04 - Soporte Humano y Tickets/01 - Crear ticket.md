# 01 · Crear ticket

| Campo | Valor |
|---|---|
| Caso de uso | CU04 · Soporte Humano y Tickets |
| Comando | `CREAR_TICKET[conversacion_id, asunto, descripcion]` |
| Acceso | Solicitante (`DOCENTE` o `ESTUDIANTE` registrado) |
| Actores | Docente, Estudiante |

> Diagrama de secuencia: [CREAR_TICKET](<../../diagramas_secuencia/CU04 - Soporte Humano y Tickets/CREAR_TICKET.md>)

## Precondiciones

- El remitente está registrado y activo con rol `DOCENTE` o `ESTUDIANTE`.
- La conversación existe, es del remitente y está `abierta`, y todavía no tiene ticket.

## Pasos

1. El solicitante envía el correo con el comando en el Asunto.
2. El sistema verifica que sea un solicitante registrado.
3. Valida los campos.
4. Busca la conversación y comprueba que sea del remitente, esté `abierta` y no tenga ticket.
5. Crea el ticket en estado `nuevo` y pasa la conversación a `escalada`.
6. Notifica por correo al solicitante (CU5).
7. Responde con el ticket creado.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `conversacion_id` | Obligatorio, número entero mayor que 0 | El campo 'conversacion_id' debe ser un número entero. |
| `asunto` | Obligatorio, texto de 5 a 100 caracteres | El campo 'asunto' debe tener entre 5 y 100 caracteres. |
| `descripcion` | Obligatorio, texto de 5 a 500 caracteres | El campo 'descripcion' debe tener entre 5 y 500 caracteres. |

## Respuesta

Título **Ticket Creado**. Tabla del ticket: `Ticket` (id), `Asunto`, `Estado`, `Conversación` (id), `Categoría` (vacía si no tiene) y `Fecha resuelto` (`yyyy-MM-ddTHH:mm:ss`, vacía si no está resuelto).

## Errores

| Caso | Mensaje |
|---|---|
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| El remitente no es un `DOCENTE` o `ESTUDIANTE` registrado | Solo los docentes y estudiantes registrados pueden crear tickets. Si no tienes cuenta usa REGISTRAR_SOLICITANTE[...]. |
| La conversación no existe o no es de ese remitente | No se encontró la conversación <conversacion_id>. |
| La conversación ya está `escalada` | La conversación ya tiene un ticket. |
| La conversación está `resuelta` | La conversación ya fue marcada como resuelta y no puede escalarse. |

## Criterios de aceptación

- [ ] Se crea un ticket `nuevo` ligado a la conversación.
- [ ] La conversación pasa a `escalada`.
- [ ] El solicitante es el remitente.
- [ ] Una conversación escala como máximo a un ticket.
- [ ] El solicitante recibe el correo de confirmación.
