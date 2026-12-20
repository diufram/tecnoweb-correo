package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.comandos.RegistradorDeComandos.ComandoRegistrado;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GeneradorDeAyuda {
    public static final String NOMBRE_COMANDO = "HELP";

    private static final List<String> ENCABEZADO = List.of("Comando", "Acceso", "Uso");
    private static final String ACCESO_PUBLICO = "Público";
    private static final String TITULO = "Ayuda de Comandos";
    private static final String USO_DE_AYUDA = NOMBRE_COMANDO
            + "[]  (en los demás comandos, los parámetros con ? son opcionales y los demás son obligatorios)";

    private final RegistradorDeComandos registrador;

    public GeneradorDeAyuda(RegistradorDeComandos registrador) {
        this.registrador = registrador;
    }

    public Respuesta generar() {
        List<List<String>> filas = new ArrayList<>();
        filas.add(List.of(NOMBRE_COMANDO, ACCESO_PUBLICO, USO_DE_AYUDA));
        registrador.listar().forEach(comando -> filas.add(describir(comando)));
        return new Respuesta.Tabla(TITULO, ENCABEZADO, filas);
    }

    private List<String> describir(ComandoRegistrado comando) {
        return List.of(comando.nombre(), describirAcceso(comando), comando.uso());
    }

    private String describirAcceso(ComandoRegistrado comando) {
        if (comando.publico()) {
            return ACCESO_PUBLICO;
        }
        return comando.roles().stream().map(RolSistema::name).sorted().collect(Collectors.joining(", "));
    }
}
