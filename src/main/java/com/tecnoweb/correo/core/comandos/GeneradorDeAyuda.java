package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.comandos.RegistradorDeComandos.ComandoRegistrado;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GeneradorDeAyuda {
    public static final String NOMBRE_COMANDO = "AYUDA";

    private static final String[] ENCABEZADO = {"Comando", "Acceso", "Uso"};
    private static final String ACCESO_PUBLICO = "Público";
    private static final String TITULO = "Ayuda de Comandos";

    private final RegistradorDeComandos registrador;

    public GeneradorDeAyuda(RegistradorDeComandos registrador) {
        this.registrador = registrador;
    }

    public Respuesta generar() {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        filas.add(new String[] {NOMBRE_COMANDO, ACCESO_PUBLICO, NOMBRE_COMANDO + "[*]"});
        registrador.listar().forEach(comando -> filas.add(describir(comando)));
        return new Respuesta(TITULO, filas.toArray(new String[0][]));
    }

    private String[] describir(ComandoRegistrado comando) {
        return new String[] {comando.nombre(), describirAcceso(comando), comando.uso()};
    }

    private String describirAcceso(ComandoRegistrado comando) {
        if (comando.publico()) {
            return ACCESO_PUBLICO;
        }
        return comando.roles().stream().map(RolSistema::name).sorted().collect(Collectors.joining(", "));
    }
}
