package com.tecnoweb.correo.core.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClienteGroqTest {

    @Test
    void extractsTrimmedReplyFromChatCompletion() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  Hola!  \"}}]}";

        assertEquals(Optional.of("Hola!"), ClienteGroq.extraerRespuesta(json));
    }

    @Test
    void returnsEmptyWhenContentIsBlank() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  \"}}]}";

        assertTrue(ClienteGroq.extraerRespuesta(json).isEmpty());
    }

    @Test
    void returnsEmptyWithoutApiKeyAndWithoutCallingTheNetwork() {
        ClienteGroq client = new ClienteGroq(null, null, "modelo");

        assertTrue(client.responder("instrucciones", java.util.List.of(MensajeChat.deUsuario("hola"))).isEmpty());
    }
}
