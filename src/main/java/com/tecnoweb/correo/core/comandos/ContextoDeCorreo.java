package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.adjuntos.AdjuntoRecibido;
import com.tecnoweb.correo.core.adjuntos.ArchivoAdjunto;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lo que un comando puede necesitar del correo que lo trajo (el cuerpo, los adjuntos, su Message-ID) y lo que puede
 * pedir para la respuesta (un Message-ID propio para el hilo, archivos para adjuntar). Lo fija el procesador mientras
 * ejecuta el comando y se lee con {@link #actual()}, así las acciones que no lo usan no cambian.
 */
public final class ContextoDeCorreo {
    private static final ThreadLocal<ContextoDeCorreo> ACTUAL = new ThreadLocal<>();

    private final String cuerpo;
    private final List<AdjuntoRecibido> adjuntos;
    private final String idMensaje;
    private final List<ArchivoAdjunto> archivosParaLaRespuesta = new ArrayList<>();
    private String idMensajeDeLaRespuesta;
    private String asuntoDeLaRespuesta;
    private boolean iniciaHilo;

    public ContextoDeCorreo(String cuerpo, List<AdjuntoRecibido> adjuntos, String idMensaje) {
        this.cuerpo = cuerpo == null ? "" : cuerpo;
        this.adjuntos = adjuntos == null ? List.of() : List.copyOf(adjuntos);
        this.idMensaje = idMensaje;
    }

    /** El contexto del comando que se está ejecutando; vacío si no viene de un correo. */
    public static Optional<ContextoDeCorreo> actual() {
        return Optional.ofNullable(ACTUAL.get());
    }

    static void fijar(ContextoDeCorreo contexto) {
        ACTUAL.set(contexto);
    }

    static void limpiar() {
        ACTUAL.remove();
    }

    public String cuerpo() {
        return cuerpo;
    }

    public List<AdjuntoRecibido> adjuntos() {
        return adjuntos;
    }

    public String idMensaje() {
        return idMensaje;
    }

    /**
     * Pide que la respuesta sea el primer correo de un hilo nuevo: sale con este Message-ID y este asunto, y no como
     * contestación al correo del comando. Lo usa el ticket, que reconoce después las respuestas por ese Message-ID.
     */
    public void iniciarHilo(String idMensaje, String asunto) {
        this.idMensajeDeLaRespuesta = idMensaje;
        this.asuntoDeLaRespuesta = asunto;
        this.iniciaHilo = true;
    }

    public boolean iniciaHilo() {
        return iniciaHilo;
    }

    public Optional<String> idDeLaRespuesta() {
        return Optional.ofNullable(idMensajeDeLaRespuesta);
    }

    public Optional<String> asuntoDeLaRespuesta() {
        return Optional.ofNullable(asuntoDeLaRespuesta);
    }

    public void adjuntarALaRespuesta(ArchivoAdjunto archivo) {
        archivosParaLaRespuesta.add(archivo);
    }

    public List<ArchivoAdjunto> archivosParaLaRespuesta() {
        return List.copyOf(archivosParaLaRespuesta);
    }
}
