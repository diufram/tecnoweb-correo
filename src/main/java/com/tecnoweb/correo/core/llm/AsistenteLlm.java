package com.tecnoweb.correo.core.llm;

import java.util.List;
import java.util.Optional;

public interface AsistenteLlm {
    Optional<String> responder(String instrucciones, List<MensajeChat> mensajes);
}
