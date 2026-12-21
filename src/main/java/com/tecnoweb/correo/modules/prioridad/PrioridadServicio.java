package com.tecnoweb.correo.modules.prioridad;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Prioridad;
import java.util.List;

public class PrioridadServicio {
    public List<Prioridad> listar(Boolean activo) {
        return Prioridad.listarPorPeso(activo);
    }

    public Prioridad ver(String codigo) {
        return buscar(codigo);
    }

    public Prioridad insertar(String codigo, String nombre, int pesoNivel, int slaHoras) {
        return Db.transaccion(() -> {
            if (Prioridad.buscarPorCodigo(codigo).isPresent()) {
                throw new ErrorAplicacion("Ya existe una prioridad con código '" + codigo + "'.");
            }
            exigirPesoLibre(pesoNivel, null);
            Prioridad prioridad = new Prioridad();
            prioridad.setCodigo(codigo);
            prioridad.setNombre(nombre);
            prioridad.setPesoNivel(pesoNivel);
            prioridad.setSlaHorasResolucion(slaHoras);
            prioridad.setActivo(true);
            return prioridad.crear();
        });
    }

    /** El código no cambia. El peso solo se revisa si cambia o si la prioridad vuelve a quedar activa. */
    public Prioridad actualizar(String codigo, String nombre, Integer pesoNivel, Integer slaHoras, Boolean activo) {
        return Db.transaccion(() -> {
            Prioridad prioridad = buscar(codigo);
            if (nombre != null) {
                prioridad.setNombre(nombre);
            }
            if (pesoNivel != null) {
                prioridad.setPesoNivel(pesoNivel);
            }
            if (slaHoras != null) {
                prioridad.setSlaHorasResolucion(slaHoras);
            }
            if (activo != null) {
                prioridad.setActivo(activo);
            }
            if (prioridad.isActivo()) {
                exigirPesoLibre(prioridad.getPesoNivel(), codigo);
            }
            return prioridad.actualizar();
        });
    }

    /** No borra (RN-05): la prioridad sigue en los tickets antiguos. */
    public Prioridad desactivar(String codigo) {
        return Db.transaccion(() -> {
            Prioridad prioridad = buscar(codigo);
            prioridad.setActivo(false);
            return prioridad.actualizar();
        });
    }

    private Prioridad buscar(String codigo) {
        return Prioridad.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe una prioridad con código '" + codigo + "'."));
    }

    private void exigirPesoLibre(int pesoNivel, String codigoPropio) {
        Prioridad.buscarActivaConPeso(pesoNivel, codigoPropio).ifPresent(existente -> {
            throw new ErrorAplicacion("El peso_nivel " + pesoNivel + " ya lo usa la prioridad activa '"
                    + existente.getCodigo() + "'. Cada prioridad activa necesita un peso distinto.");
        });
    }
}
