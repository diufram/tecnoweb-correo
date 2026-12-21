package com.tecnoweb.correo.core.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HashContraseniaTest {
    private final HashContrasenia hash = new HashContrasenia();

    @Test
    void elHashNoContieneLaContraseniaYCoincideSoloConLaOriginal() {
        String guardado = hash.hashear("clave-secreta");

        assertFalse(guardado.contains("clave-secreta"));
        assertTrue(hash.coincide("clave-secreta", guardado));
        assertFalse(hash.coincide("otra-clave", guardado));
    }

    @Test
    void cadaHashLlevaUnaSalDistinta() {
        assertNotEquals(hash.hashear("clave-secreta"), hash.hashear("clave-secreta"));
    }

    @Test
    void elHashCabeEnLaColumnaDeContrasenia() {
        assertTrue(hash.hashear("x".repeat(50)).length() <= 255);
    }
}
