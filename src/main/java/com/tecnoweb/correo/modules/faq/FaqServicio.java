package com.tecnoweb.correo.modules.faq;

import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Faq;
import com.tecnoweb.correo.core.models.Usuario;

public class FaqServicio {
    public Pagina<Faq> listar(Boolean activo, String buscar, Paginacion paginacion) {
        return new Pagina<>(Faq.listarFiltrado(activo, buscar, paginacion.limite(), paginacion.desplazamiento()),
                Faq.contarFiltrado(activo, buscar), paginacion.pagina(), paginacion.limite());
    }

    public Faq ver(Long id) {
        return buscar(id);
    }

    /** El autor es el remitente del comando; no se recibe como parámetro. */
    public Faq insertar(String pregunta, String respuesta, String correoRemitente) {
        return Db.transaccion(() -> {
            Usuario autor = Usuario.buscarPorCorreo(correoRemitente)
                    .orElseThrow(() -> new ErrorNoEncontrado("El remitente no está registrado."));
            Faq faq = new Faq();
            faq.setUsuario(autor);
            faq.setPregunta(pregunta);
            faq.setRespuesta(respuesta);
            faq.setActivo(true);
            return faq.crear();
        });
    }

    public Faq actualizar(Long id, String pregunta, String respuesta, Boolean activo) {
        return Db.transaccion(() -> {
            Faq faq = buscar(id);
            if (pregunta != null) {
                faq.setPregunta(pregunta);
            }
            if (respuesta != null) {
                faq.setRespuesta(respuesta);
            }
            if (activo != null) {
                faq.setActivo(activo);
            }
            return faq.actualizar();
        });
    }

    /** No borra (RN-05): el bot deja de consultarla. */
    public Faq desactivar(Long id) {
        return Db.transaccion(() -> {
            Faq faq = buscar(id);
            faq.setActivo(false);
            return faq.actualizar();
        });
    }

    private Faq buscar(Long id) {
        return Faq.buscarPorId(id)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe una pregunta frecuente con id " + id + "."));
    }
}
