package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.errores.CodigoError;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class RegistradorDeComandos {
    public record ComandoRegistrado(String nombre, String uso, boolean publico, Set<RolSistema> roles,
            AccionDeComando accion) {
        /** Un rol está permitido si su código coincide con el de un rol del comando y su es_interno es el esperado. */
        public boolean permite(Rol rol) {
            return publico || rol != null && roles.stream().anyMatch(permitido ->
                    permitido.getCodigo().equals(rol.getCodigo()) && permitido.esInterno() == rol.isEsInterno());
        }

        public boolean permite(String nombreDeRol) {
            return publico || roles.stream().anyMatch(rol -> rol.name().equalsIgnoreCase(nombreDeRol));
        }
    }

    public class Declaracion {
        private final String nombre;
        private final Set<RolSistema> roles = EnumSet.noneOf(RolSistema.class);
        private String uso;
        private boolean publico;

        private Declaracion(String nombre) {
            this.nombre = nombre;
            this.uso = nombre + "[]";
        }

        public Declaracion publico() {
            this.publico = true;
            return this;
        }

        public Declaracion roles(RolSistema... permitidos) {
            roles.addAll(Set.of(permitidos));
            return this;
        }

        public Declaracion uso(String uso) {
            this.uso = uso;
            return this;
        }

        public void ejecuta(AccionDeComando accion) {
            if (comandos.containsKey(nombre)) {
                throw new IllegalStateException("El comando '" + nombre + "' ya está registrado.");
            }
            comandos.put(nombre, new ComandoRegistrado(nombre, uso, publico, Set.copyOf(roles), accion));
        }
    }

    private final Map<String, ComandoRegistrado> comandos = new LinkedHashMap<>();

    public Declaracion comando(String nombre) {
        return new Declaracion(nombre.toUpperCase(Locale.ROOT));
    }

    public void registrar(ModuloDeComandos modulo) {
        modulo.declarar(this);
    }

    public ComandoRegistrado buscar(String nombre) {
        ComandoRegistrado comando = comandos.get(nombre.toUpperCase(Locale.ROOT));
        if (comando == null) {
            throw new ErrorComando(CodigoError.E02,
                    "El comando '" + nombre + "' no existe. Envía HELP[] para ver los disponibles.");
        }
        return comando;
    }

    public List<ComandoRegistrado> listar() {
        return comandos.values().stream().sorted(Comparator.comparing(ComandoRegistrado::nombre)).toList();
    }
}
