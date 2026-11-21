package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import com.tecnoweb.correo.core.validacion.MotorValidacion;
import com.tecnoweb.correo.core.validacion.Parametros;
import com.tecnoweb.correo.core.validacion.ReglaNegocioError;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Base de los servicios que atienden comandos. Cada servicio declara sus comandos y, al recibir uno,
 * {@link #ejecutar} aplica siempre los mismos tres pasos: acceso, campos y regla de negocio.
 * El servicio solo arma la respuesta; quien la envía por correo es quien recibió el mensaje.
 */
public abstract class ComandosServicio {

    static final String MENSAJE_SIN_PERMISO = "No tienes permiso para ejecutar este comando.";

    private final MotorValidacion motorValidacion = new MotorValidacion();
    private Map<String, Comando> comandosPorNombre;

    /** Comandos que atiende este servicio. */
    public abstract List<Comando> comandos();

    /** Rol del remitente si es un usuario activo; vacío en cualquier otro caso. */
    protected abstract Optional<String> rolActivoDe(String correo);

    public final boolean atiende(String nombreComando) {
        return buscar(nombreComando).isPresent();
    }

    public final RespuestaDTO ejecutar(ComandoDTO solicitado) {
        Comando comando = buscar(solicitado.getComando()).orElseThrow(
                () -> new IllegalArgumentException("ComandosServicio.ejecutar: el servicio "
                        + getClass().getSimpleName() + " no declara el comando '" + solicitado.getComando() + "'"));

        try {
            verificarAcceso(comando, solicitado);
            Parametros parametros = verificarCampos(comando, solicitado);
            return comando.ejecutar(new Solicitud(solicitado.getRemitente(), parametros));
        } catch (ErrorValidacion | ReglaNegocioError ex) {
            return respuestaError(ex.getMessage(), comando.uso());
        }
    }

    /** Respuesta de error con el mensaje y, si se indica, la línea {@code Uso:} del comando. */
    public static RespuestaDTO respuestaError(String mensaje, String uso) {
        String texto = uso == null ? mensaje : mensaje + "\nUso: " + uso;
        return new RespuestaDTO("Error", null, texto);
    }

    /** Primer paso: un comando público no pide nada; los demás exigen que el remitente sea un usuario activo con el rol indicado. */
    private void verificarAcceso(Comando comando, ComandoDTO solicitado) {
        if (comando.acceso().esPublico()) {
            return;
        }
        if (!comando.acceso().permite(rolActivoDe(solicitado.getRemitente()))) {
            throw new ErrorValidacion(MENSAJE_SIN_PERMISO);
        }
    }

    /** Segundo paso: cada campo del comando debe venir (si es obligatorio) y ser del tipo correcto. */
    private Parametros verificarCampos(Comando comando, ComandoDTO solicitado) {
        return motorValidacion.validar(comando.campos(), solicitado);
    }

    private Optional<Comando> buscar(String nombreComando) {
        if (comandosPorNombre == null) {
            Map<String, Comando> indice = new LinkedHashMap<>();
            comandos().forEach(comando -> indice.put(comando.nombre(), comando));
            comandosPorNombre = indice;
        }
        return Optional.ofNullable(comandosPorNombre.get(nombreComando));
    }
}
