package com.tecnoweb.correo.core.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.pruebas.BaseDeDatosDePrueba;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DbTest {
    private static BaseDeDatosDePrueba baseDeDatos;

    @BeforeAll
    static void abrirLaBase() {
        baseDeDatos = BaseDeDatosDePrueba.abrir();
    }

    @AfterAll
    static void cerrarLaBase() {
        baseDeDatos.close();
    }

    @BeforeEach
    void vaciarLaBase() {
        baseDeDatos.limpiar();
    }

    @Test
    void cadaConsultaFueraDeUnaTransaccionSeConfirmaSola() {
        crearCategoria("Redes");

        assertEquals(1, Categoria.listar().size());
    }

    @Test
    void laTransaccionConfirmaTodoJuntoYDevuelveElResultado() {
        int total = Db.transaccion(() -> {
            crearCategoria("Redes");
            crearCategoria("Correo");
            return Categoria.listar().size();
        });

        assertEquals(2, total);
        assertEquals(2, Categoria.listar().size());
    }

    @Test
    void siAlgoFallaDentroDeLaTransaccionSeRevierteTodo() {
        assertThrows(IllegalStateException.class, () -> Db.transaccion(() -> {
            crearCategoria("Redes");
            throw new IllegalStateException("falló a la mitad");
        }));

        assertTrue(Categoria.listar().isEmpty());
    }

    @Test
    void unaTransaccionAnidadaSeUneALaExterior() {
        assertThrows(IllegalStateException.class, () -> Db.transaccion(() -> {
            Db.transaccion(() -> crearCategoria("Redes"));
            throw new IllegalStateException("falla la exterior");
        }));

        assertTrue(Categoria.listar().isEmpty());
    }

    @Test
    void unDatoDuplicadoSeTraduceAUnErrorClasificado() {
        crearCategoria("Redes");

        ErrorBaseDatos error = assertThrows(ErrorBaseDatos.class, () -> crearCategoria("Redes"));

        assertEquals(ErrorBaseDatos.Tipo.DATO_DUPLICADO, error.getTipo());
    }

    @Test
    void ejecutarDevuelveLasFilasAfectadas() {
        crearCategoria("Redes");

        assertEquals(1, Db.ejecutar("UPDATE categoria SET activo = ? WHERE nombre = ?", false, "Redes"));
        assertEquals(0, Db.ejecutar("UPDATE categoria SET activo = ? WHERE nombre = ?", false, "Nada"));
    }

    private static Categoria crearCategoria(String nombre) {
        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        return categoria.crear();
    }
}
