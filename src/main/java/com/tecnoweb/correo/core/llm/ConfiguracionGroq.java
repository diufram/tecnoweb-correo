package com.tecnoweb.correo.core.llm;

import java.util.function.Function;

public record ConfiguracionGroq(String apiKey, String modelo) {
    private static final String MODELO_POR_DEFECTO = "openai/gpt-oss-20b";

    public static ConfiguracionGroq desde(Function<String, String> entorno) {
        String modelo = valorOpcional(entorno, "GROQ_MODEL");
        return new ConfiguracionGroq(valorOpcional(entorno, "GROQ_API_KEY"),
                modelo == null ? MODELO_POR_DEFECTO : modelo);
    }

    public boolean tieneApiKey() {
        return apiKey != null;
    }

    private static String valorOpcional(Function<String, String> entorno, String variable) {
        String valor = entorno.apply(variable);
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
