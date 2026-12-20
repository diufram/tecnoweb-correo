package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.models.UsuarioCategoria;
import com.tecnoweb.correo.core.models.UsuarioPrioridad;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import com.tecnoweb.correo.core.validacion.Validador;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class UsuarioControlador {
    private static final String ROLES = "^(DIRECTOR|TECNICO|DOCENTE|ESTUDIANTE|VISITANTE)$";
    private static final String MENSAJE_ROL = "debe ser DIRECTOR, TECNICO, DOCENTE, ESTUDIANTE o VISITANTE";
    private static final int LIMITE_POR_DEFECTO = 20;
    private static final int LIMITE_MAXIMO = 100;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UsuarioServicio servicio;

    public UsuarioControlador(UsuarioServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("rol", "activo", "categoria_id", "prioridad_codigo", "buscar", "pagina",
                "limite");
        Validador v = new Validador(comando::valor);
        String rol = v.campo("rol").texto().patron(ROLES, MENSAJE_ROL).valor();
        Boolean activo = v.campo("activo").booleano().valor();
        Long categoriaId = v.campo("categoria_id").numero().minimo(1).valor();
        String prioridad = v.campo("prioridad_codigo").texto().minCaracteres(1).maxCaracteres(20).valor();
        String buscar = v.campo("buscar").texto().minCaracteres(1).maxCaracteres(150).valor();
        Long pagina = v.campo("pagina").numero().minimo(1).valor();
        Long limite = v.campo("limite").numero().minimo(1).maximo(LIMITE_MAXIMO).valor();
        v.verificar();

        UsuarioServicio.Pagina resultado = servicio.listar(
                new Usuario.Filtro(rol, activo, categoriaId, prioridad, buscar),
                pagina == null ? 1 : pagina.intValue(),
                limite == null ? LIMITE_POR_DEFECTO : limite.intValue());
        List<List<String>> filas = resultado.usuarios().stream()
                .map(u -> List.of(u.getCi(), u.getNombre(), nvl(u.getApellido()), u.getCorreo(),
                        u.getRol().getNombre(), si(u.isActivo())))
                .toList();
        String titulo = "Usuarios (Página " + resultado.pagina() + " de " + resultado.totalPaginas() + ", "
                + resultado.total() + " registros)";
        return new Respuesta.Tabla(titulo, List.of("CI", "Nombre", "Apellido", "Correo", "Rol", "Activo"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci");
        String ci = leerCi(comando);
        Usuario remitente = servicio.remitente(correoRemitente);
        boolean esTecnico = RolSistema.TECNICO.name().equalsIgnoreCase(remitente.getRol().getNombre());
        if (esTecnico && !remitente.getCi().equals(ci)) {
            throw new ErrorPermiso();
        }
        return detalleDe("Usuario", servicio.mostrar(ci));
    }

    public Respuesta insertar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci", "nombre", "apellido", "correo", "rol", "categoria_ids",
                "prioridad_codigos");
        Validador v = new Validador(comando::valor);
        String ci = v.campo("ci").texto().requerido().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX)
                .valor();
        String nombre = v.campo("nombre").texto().requerido()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido").texto().requerido()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String correo = v.campo("correo").correo().requerido()
                .minCaracteres(Usuario.CORREO_MIN).maxCaracteres(Usuario.CORREO_MAX).valor();
        String rol = v.campo("rol").texto().requerido().patron(ROLES, MENSAJE_ROL).valor();
        List<Long> categorias = v.campo("categoria_ids").listaDeNumeros().valor();
        List<String> prioridades = v.campo("prioridad_codigos").listaDeTextos().valor();
        v.verificar();
        Usuario usuario = servicio.insertar(ci, nombre, apellido, correo, rol, categorias, prioridades);
        return detalleDe("Usuario Registrado", usuario);
    }

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci", "nombre", "apellido", "correo", "rol", "activo",
                "reiniciar_contrasenia", "categoria_ids", "prioridad_codigos");
        Validador v = new Validador(comando::valor);
        String ci = v.campo("ci").texto().requerido().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX)
                .valor();
        String nombre = v.campo("nombre").texto()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido").texto()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String correo = v.campo("correo").correo()
                .minCaracteres(Usuario.CORREO_MIN).maxCaracteres(Usuario.CORREO_MAX).valor();
        String rol = v.campo("rol").texto().patron(ROLES, MENSAJE_ROL).valor();
        Boolean activo = v.campo("activo").booleano().valor();
        Boolean reiniciar = v.campo("reiniciar_contrasenia").booleano().valor();
        List<Long> categorias = v.campo("categoria_ids").listaDeNumeros().valor();
        List<String> prioridades = v.campo("prioridad_codigos").listaDeTextos().valor();
        v.verificar();
        Usuario usuario = servicio.actualizar(ci, new UsuarioServicio.DatosActualizacion(nombre, apellido, correo,
                rol, activo, Boolean.TRUE.equals(reiniciar), categorias, prioridades), correoRemitente);
        return detalleDe("Usuario Actualizado", usuario);
    }

    public Respuesta desactivar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci");
        Usuario usuario = servicio.desactivar(leerCi(comando), correoRemitente);
        return new Respuesta.Mensaje("Usuario Desactivado", "El usuario " + usuario.getNombre() + " "
                + nvl(usuario.getApellido()) + " (CI " + usuario.getCi() + ") fue desactivado.");
    }

    public Respuesta listarRoles(Comando comando, String correoRemitente) {
        comando.verificarParametros();
        List<List<String>> filas = servicio.listarRoles().stream()
                .map(rol -> List.of(rol.getNombre(), rol.getCodigo(), si(rol.isEsInterno())))
                .toList();
        return new Respuesta.Tabla("Roles", List.of("Rol", "Código", "Es interno"), filas);
    }

    private String leerCi(Comando comando) {
        Validador v = new Validador(comando::valor);
        String ci = v.campo("ci").texto().requerido().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX)
                .valor();
        v.verificar();
        return ci;
    }

    private Respuesta detalleDe(String titulo, Usuario usuario) {
        UsuarioServicio.Competencias competencias = servicio.competenciasDe(usuario.getCi());
        Rol rol = usuario.getRol();
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("CI", usuario.getCi());
        campos.put("Nombre", usuario.getNombre());
        campos.put("Apellido", nvl(usuario.getApellido()));
        campos.put("Correo", usuario.getCorreo());
        campos.put("Rol", rol.getNombre() + (rol.isEsInterno() ? " (interno)" : " (externo)"));
        campos.put("Puede iniciar sesión", si(usuario.isSesion()));
        campos.put("Activo", si(usuario.isActivo()));
        campos.put("Categorías", competencias.categorias().isEmpty() ? "—"
                : competencias.categorias().stream().map(this::describir).collect(Collectors.joining("; ")));
        campos.put("Prioridades", competencias.prioridades().isEmpty() ? "—"
                : competencias.prioridades().stream().map(this::describir).collect(Collectors.joining("; ")));
        return new Respuesta.Detalle(titulo, campos);
    }

    private String describir(UsuarioCategoria asignada) {
        String nombre = asignada.getCategoria() == null ? "" : " " + asignada.getCategoria().getNombre();
        return asignada.getCategoriaId() + nombre + " (asignado " + fecha(asignada.getAsignadoEn()) + ")";
    }

    private String describir(UsuarioPrioridad asignada) {
        return asignada.getPrioridadCodigo() + " (asignado " + fecha(asignada.getAsignadoEn()) + ")";
    }

    private String fecha(OffsetDateTime fecha) {
        return fecha == null ? "—" : fecha.format(FORMATO_FECHA);
    }

    private String si(boolean valor) {
        return valor ? "Sí" : "No";
    }

    private String nvl(String texto) {
        return texto == null ? "" : texto;
    }
}
