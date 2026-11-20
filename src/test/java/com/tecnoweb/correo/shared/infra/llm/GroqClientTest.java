package com.tecnoweb.correo.shared.infra.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class GroqClientTest {

    @Test
    void extractsTrimmedReplyFromChatCompletion() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  Hola!  \"}}]}";

        assertEquals(Optional.of("Hola!"), GroqClient.extraerRespuesta(json));
    }

    @Test
    void returnsEmptyWhenContentIsBlank() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  \"}}]}";

        assertTrue(GroqClient.extraerRespuesta(json).isEmpty());
    }

    @Test
    void returnsEmptyWithoutApiKeyAndWithoutCallingTheNetwork() {
        GroqClient client = new GroqClient(null, null, "modelo");

        assertTrue(client.responder("instrucciones", java.util.List.of(MensajeChat.deUsuario("hola"))).isEmpty());
    }
}
