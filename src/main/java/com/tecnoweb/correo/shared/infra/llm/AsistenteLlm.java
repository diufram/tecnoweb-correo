package com.tecnoweb.correo.shared.infra.llm;

import java.util.List;
import java.util.Optional;

/**
 * Chat model that answers a conversation following the given instructions.
 */
public interface AsistenteLlm {

    /**
     * Returns the model reply, or empty when the model is unavailable or fails.
     */
    Optional<String> responder(String instrucciones, List<MensajeChat> mensajes);
}
