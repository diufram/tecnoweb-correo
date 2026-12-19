package com.tecnoweb.correo.modules.faq;

import com.tecnoweb.correo.core.dto.Limites;
import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Faq;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FaqServicio {
    private static final String[] ENCABEZADO = {"Id", "Pregunta", "Respuesta", "Activo"};

    private final FaqRepositorio repositorio;

    public FaqServicio(FaqRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        Optional<Boolean> activo = comando.campo(0, "activo").opcional().booleano();
        List<Faq> faqs = activo.isPresent() ? repositorio.listarPorActivo(activo.get()) : repositorio.listar();
        return armarRespuesta("Faqs", faqs);
    }

    public RespuestaDTO mostrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long id = comando.campo(0, "faq_id").entero();
        Faq faq = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró la FAQ con id " + id + "."));
        return armarRespuesta("Faq " + id, List.of(faq));
    }

    public RespuestaDTO registrar(ComandoDTO comando) {
        comando.verificarCantidad(2);
        String pregunta = comando.campo(0, "pregunta").texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);
        String respuesta = comando.campo(1, "respuesta").texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);

        Faq faq = new Faq();
        faq.setPregunta(pregunta);
        faq.setRespuesta(respuesta);
        faq.setActivo(true);
        return armarRespuesta("Faq Registrada", List.of(repositorio.crear(faq)));
    }

    public RespuestaDTO actualizar(ComandoDTO comando) {
        comando.verificarCantidad(4);
        long id = comando.campo(0, "faq_id").entero();
        Optional<String> pregunta = comando.campo(1, "pregunta").opcional().texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);
        Optional<String> respuesta = comando.campo(2, "respuesta").opcional().texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);
        Optional<Boolean> activo = comando.campo(3, "activo").opcional().booleano();
        if (pregunta.isEmpty() && respuesta.isEmpty() && activo.isEmpty()) {
            throw new ErrorComando("Indica al menos un campo para actualizar.");
        }
        Faq faq = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró la FAQ con id " + id + "."));

        pregunta.ifPresent(faq::setPregunta);
        respuesta.ifPresent(faq::setRespuesta);
        if (activo.isPresent()) {
            faq.setActivo(activo.get());
        }
        repositorio.actualizar(faq);
        return armarRespuesta("Faq Actualizada", List.of(faq));
    }

    public RespuestaDTO desactivar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long id = comando.campo(0, "faq_id").entero();
        Faq faq = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró la FAQ con id " + id + "."));

        repositorio.desactivar(id);
        faq.setActivo(false);
        return armarRespuesta("Faq Desactivada", List.of(faq));
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Faq> faqs) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        for (Faq faq : faqs) {
            filas.add(new String[] {
                    String.valueOf(faq.getId()), faq.getPregunta(), faq.getRespuesta(), faq.isActivo() ? "sí" : "no"
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }
}
