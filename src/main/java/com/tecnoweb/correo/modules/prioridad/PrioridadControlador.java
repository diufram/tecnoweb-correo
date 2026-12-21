package com.tecnoweb.correo.modules.prioridad;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.siNo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PrioridadControlador {
    private static final String FORMATO_CODIGO = "^[A-Z][A-Z0-9_]*$";
    private static final String MENSAJE_CODIGO = "debe estar en mayúsculas, sin espacios (letras, números y guion bajo)";

    private final PrioridadServicio servicio;

    public PrioridadControlador(PrioridadServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("activo");
        Validador v = new Validador(comando::valor);
        Boolean activo = v.campo("activo").booleano().valor();
        v.verificar();
        List<List<String>> filas = servicio.listar(activo).stream()
                .map(p -> List.of(p.getCodigo(), p.getNombre(), String.valueOf(p.getPesoNivel()),
                        String.valueOf(p.getSlaHorasResolucion()), siNo(p.isActivo())))
                .toList();
        return new Respuesta.Tabla("Prioridades",
                List.of("Código", "Nombre", "Peso (1 = más urgente)", "SLA (horas)", "Activa"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo");
        return detalleDe("Prioridad", servicio.ver(leerCodigo(comando)));
    }

    public Respuesta insertar(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo", "nombre", "peso_nivel", "sla_horas_resolucion");
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("codigo").texto().requerido().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .patron(FORMATO_CODIGO, MENSAJE_CODIGO).valor();
        String nombre = v.campo("nombre").texto().requerido()
                .minCaracteres(Prioridad.NOMBRE_MIN).maxCaracteres(Prioridad.NOMBRE_MAX).valor();
        Long peso = v.campo("peso_nivel").numero().requerido().minimo(1).maximo(Prioridad.PESO_NIVEL_MAX).valor();
        Long sla = v.campo("sla_horas_resolucion").numero().requerido().minimo(1).maximo(Prioridad.SLA_HORAS_MAX)
                .valor();
        v.verificar();
        return detalleDe("Prioridad Creada", servicio.insertar(codigo, nombre, peso.intValue(), sla.intValue()));
    }

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo", "nombre", "peso_nivel", "sla_horas_resolucion", "activo");
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("codigo").texto().requerido().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .patron(FORMATO_CODIGO, MENSAJE_CODIGO).valor();
        String nombre = v.campo("nombre").texto()
                .minCaracteres(Prioridad.NOMBRE_MIN).maxCaracteres(Prioridad.NOMBRE_MAX).valor();
        Long peso = v.campo("peso_nivel").numero().minimo(1).maximo(Prioridad.PESO_NIVEL_MAX).valor();
        Long sla = v.campo("sla_horas_resolucion").numero().minimo(1).maximo(Prioridad.SLA_HORAS_MAX).valor();
        Boolean activo = v.campo("activo").booleano().valor();
        v.verificar();
        return detalleDe("Prioridad Actualizada", servicio.actualizar(codigo, nombre,
                peso == null ? null : peso.intValue(), sla == null ? null : sla.intValue(), activo));
    }

    public Respuesta desactivar(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo");
        return detalleDe("Prioridad Desactivada", servicio.desactivar(leerCodigo(comando)));
    }

    private String leerCodigo(Comando comando) {
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("codigo").texto().requerido().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .valor();
        v.verificar();
        return codigo;
    }

    private Respuesta detalleDe(String titulo, Prioridad prioridad) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Código", prioridad.getCodigo());
        campos.put("Nombre", prioridad.getNombre());
        campos.put("Peso (1 = más urgente)", String.valueOf(prioridad.getPesoNivel()));
        campos.put("SLA (horas)", String.valueOf(prioridad.getSlaHorasResolucion()));
        campos.put("Activa", siNo(prioridad.isActivo()));
        campos.put("Creada", fecha(prioridad.getFechaCreacion()));
        campos.put("Actualizada", fecha(prioridad.getFechaActualizacion()));
        return new Respuesta.Detalle(titulo, campos);
    }
}
