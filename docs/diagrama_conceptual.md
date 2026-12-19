```mermaid
---
title: Diagrama Conceptual
---
classDiagram
    class notificacion_destinatario {
        -leida
        -fecha_leida
    }
    class notificacion {
        -id
        -tipo
        -titulo
        -mensaje
        -datos
        -fecha_creacion
    }
    class faq {
        -id
        -pregunta
        -respuesta
        -activo
        -fecha_creacion
        -fecha_actualizacion
    }
    class rol {
        -codigo
        -nombre
        -descripcion
        -es_interno
        -fecha_creacion
        -fecha_actualizacion
    }
    class usuario_categoria {
        -asignado_en
    }
    class categoria {
        -id
        -nombre
        -descripcion
        -activo
        -fecha_creacion
        -fecha_actualizacion
    }
    class usuario_prioridad {
        -asignado_en
    }
    class prioridad {
        -codigo
        -nombre
        -peso_nivel
        -sla_horas_resolucion
        -activo
        -fecha_creacion
        -fecha_actualizacion
    }
    class ticket_categoria
    class usuario {
        -ci
        -nombre
        -apellido
        -correo
        -contrasenia
        -sesion
        -activo
        -fecha_creacion
        -fecha_actualizacion
    }
    class interaccion_bot {
        -id
        -estado
        -fecha_creacion
    }
    class interaccion_mensaje {
        -id
        -orden
        -origen
        -contenido
        -fecha_creacion
    }
    class usuario_asignacion {
        -rol_participacion
        -fecha_accion
    }
    class asignacion {
        -id
        -estado
        -tipo_origen
        -motivo_solicitud
        -motivo_resolucion
        -fecha_creacion
        -fecha_actualizacion
    }
    class ticket {
        -codigo
        -asunto
        -descripcion
        -estado
        -correo_hilo
        -fecha_creacion
        -fecha_respuesta
        -fecha_resuelto
        -fecha_cierre
        -fecha_actualizacion
    }
    class ticket_historial {
        -id
        -mensaje
        -fecha_creacion
        -fecha_actualizacion
        -tipo_evento
    }
    class ticket_mensaje {
        -id
        -tipo_emisor
        -canal_origen
        -remitente_correo
        -remitente_nombre
        -cuerpo_mensaje
        -fecha_creacion
    }
    class ticket_adjuntos {
        -id
        -nombre_original
        -extension
        -nombre_almacenado
        -ruta_almacenado
        -fecha_creacion
    }

    usuario "1" -- "0..*" faq : redacta
    rol "1" -- "0..*" usuario : tiene
    usuario "1..*" -- "0..*" notificacion
    usuario "0..*" -- "0..*" categoria
    usuario "0..*" -- "0..*" prioridad
    prioridad "1" -- "0..*" ticket : clasifica
    ticket "0..*" -- "0..*" categoria
    interaccion_bot "1" -- "0..1" usuario : asocia
    interaccion_bot "1" -- "1..*" interaccion_mensaje : tiene
    usuario "1..*" -- "0..*" asignacion
    ticket "1" -- "0..*" asignacion : tiene
    usuario "1" -- "0..*" ticket : atiende
    usuario "1" -- "0..*" ticket : Solicita
    usuario "0..1" -- "0..*" ticket_mensaje : envia
    ticket "1" -- "0..*" ticket_mensaje : contiene
    ticket "0..*" -- "1" ticket_historial : tiene
    ticket_mensaje "1" -- "0..*" ticket_adjuntos : adjunta
    notificacion_destinatario .. notificacion
    usuario_categoria .. categoria
    usuario_prioridad .. prioridad
    ticket_categoria .. categoria
    usuario_asignacion .. asignacion
```
