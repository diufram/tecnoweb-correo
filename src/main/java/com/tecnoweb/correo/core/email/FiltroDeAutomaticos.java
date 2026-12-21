package com.tecnoweb.correo.core.email;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Detecta los correos a los que el sistema no debe responder (rebotes, respuestas automáticas, listas y los
 * enviados por el propio sistema), para no entrar en un bucle de respuestas. Es igual para todos los proveedores.
 */
public class FiltroDeAutomaticos {
    private static final List<String> REMITENTES_DE_SISTEMA = List.of("mailer-daemon", "postmaster");
    private static final Set<String> PRECEDENCIAS_MASIVAS = Set.of("bulk", "junk", "list", "auto_reply");

    private final String correoDelSistema;

    public FiltroDeAutomaticos(String correoDelSistema) {
        this.correoDelSistema = correoDelSistema == null ? "" : correoDelSistema.trim().toLowerCase(Locale.ROOT);
    }

    public Optional<String> motivoParaDescartar(CorreoRecibido correo) {
        String remitente = correo.remitenteNormalizado();
        if (!correoDelSistema.isEmpty() && remitente.equals(correoDelSistema)) {
            return Optional.of("lo envió el propio sistema");
        }
        if (REMITENTES_DE_SISTEMA.stream().anyMatch(remitente::startsWith)) {
            return Optional.of("es un rebote del servidor de correo");
        }
        if (correo.cabecera("Auto-Submitted").filter(valor -> !valor.equalsIgnoreCase("no")).isPresent()
                || correo.cabecera("X-Autoreply").isPresent()) {
            return Optional.of("es una respuesta automática");
        }
        if (correo.cabecera("Precedence").map(valor -> valor.toLowerCase(Locale.ROOT))
                .filter(PRECEDENCIAS_MASIVAS::contains).isPresent()
                || correo.cabecera("List-Unsubscribe").isPresent()
                || correo.cabecera("List-Id").isPresent()) {
            return Optional.of("es un correo masivo o de una lista");
        }
        if (correo.cabecera("Return-Path").filter(valor -> valor.equals("<>")).isPresent()) {
            return Optional.of("no tiene dirección de retorno (rebote)");
        }
        return Optional.empty();
    }
}
