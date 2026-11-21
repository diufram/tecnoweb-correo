package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.validacion.Campo;
import com.tecnoweb.correo.core.validacion.TipoCampo;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Declaración de un comando: nombre, quién lo ejecuta, sus campos y el método que lo atiende. */
public final class Comando {

    private final String nombre;
    private final Acceso acceso;
    private final List<Campo> campos;
    private final Function<Solicitud, RespuestaDTO> ejecutor;

    private Comando(String nombre, Acceso acceso, List<Campo> campos, Function<Solicitud, RespuestaDTO> ejecutor) {
        this.nombre = nombre;
        this.acceso = acceso;
        this.campos = List.copyOf(campos);
        this.ejecutor = ejecutor;
    }

    public static Constructor de(String nombre) {
        return new Constructor(nombre);
    }

    public String nombre() {
        return nombre;
    }

    public Acceso acceso() {
        return acceso;
    }

    public List<Campo> campos() {
        return campos;
    }

    public RespuestaDTO ejecutar(Solicitud solicitud) {
        return ejecutor.apply(solicitud);
    }

    /** Línea {@code Uso:} generada desde el esquema; un {@code ?} marca un campo opcional. */
    public String uso() {
        if (campos.isEmpty()) {
            return nombre + "[*]";
        }
        String lista = campos.stream()
                .map(campo -> campo.nombre() + (campo.obligatorio() ? "" : "?") + ": " + campo.tipo().nombreUso())
                .collect(Collectors.joining(", "));
        boolean todosOpcionales = campos.stream().noneMatch(Campo::obligatorio);
        return todosOpcionales ? nombre + "[*] o " + nombre + "[" + lista + "]" : nombre + "[" + lista + "]";
    }

    public static final class Constructor {

        private final String nombre;
        private Acceso acceso = Acceso.PUBLICO;
        private final List<Campo> campos = new ArrayList<>();

        private Constructor(String nombre) {
            this.nombre = nombre;
        }

        public Constructor acceso(Acceso acceso) {
            this.acceso = acceso;
            return this;
        }

        public Constructor campo(String nombreCampo, TipoCampo tipo) {
            campos.add(new Campo(nombreCampo, tipo, false));
            return this;
        }

        /** Marca como obligatorio el último campo declarado. */
        public Constructor obligatorio() {
            if (campos.isEmpty()) {
                throw new IllegalStateException("Declara un campo antes de marcarlo como obligatorio");
            }
            int ultimo = campos.size() - 1;
            campos.set(ultimo, campos.get(ultimo).comoObligatorio());
            return this;
        }

        public Comando ejecuta(Function<Solicitud, RespuestaDTO> ejecutor) {
            return new Comando(nombre, acceso, campos, ejecutor);
        }
    }
}
