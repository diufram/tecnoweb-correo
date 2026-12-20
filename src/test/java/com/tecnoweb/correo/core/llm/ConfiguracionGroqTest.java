package com.tecnoweb.correo.core.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfiguracionGroqTest {
    @Test
    void leeLaClaveYElModeloDelEntorno() {
        ConfiguracionGroq configuracion = ConfiguracionGroq.desde(
                Map.of("GROQ_API_KEY", " gsk_clave ", "GROQ_MODEL", "llama-3.3-70b-versatile")::get);

        assertEquals("gsk_clave", configuracion.apiKey());
        assertEquals("llama-3.3-70b-versatile", configuracion.modelo());
        assertTrue(configuracion.tieneApiKey());
    }

    @Test
    void sinModeloUsaElPorDefecto() {
        ConfiguracionGroq configuracion = ConfiguracionGroq.desde(Map.of("GROQ_API_KEY", "gsk_clave")::get);

        assertEquals("openai/gpt-oss-20b", configuracion.modelo());
    }

    @Test
    void unaClaveVaciaOAusenteDejaElAsistenteDesactivado() {
        assertFalse(ConfiguracionGroq.desde(Map.of("GROQ_API_KEY", "  ")::get).tieneApiKey());
        assertNull(ConfiguracionGroq.desde(Map.<String, String>of()::get).apiKey());
    }
}
