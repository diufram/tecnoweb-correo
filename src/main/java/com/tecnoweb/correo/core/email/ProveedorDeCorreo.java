package com.tecnoweb.correo.core.email;

/**
 * Estrategia de protocolo de correo, elegida con MAIL_PROVIDER. Cada implementación decide solo cómo se abre el
 * buzón, cómo se marca lo procesado y cómo se transmite la respuesta; el flujo (leer, decidir, ejecutar y
 * responder) es el mismo para todas y vive en {@link ServicioDeCorreo} y {@link ProcesadorDeCorreo}.
 */
public interface ProveedorDeCorreo {
    LectorDeCorreo lector();

    EnviadorDeCorreo enviador();

    /** Dirección con la que el sistema envía; sirve para no responderse a sí mismo. */
    String correoDelSistema();
}
