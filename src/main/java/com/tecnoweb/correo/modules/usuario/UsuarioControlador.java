package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UsuarioControlador {
    private final UsuarioServicio servicio;

    public UsuarioControlador(UsuarioServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta registrarSolicitante(Comando comando, String correoRemitente) {
        comando.verificarParametros("rol_codigo", "ci", "nombre", "apellido", "contrasenia");
        Validador v = new Validador(comando::valor);
        String rolCodigo = v.campo("rol_codigo").texto().requerido()
                .minCaracteres(1).maxCaracteres(Rol.CODIGO_MAX).valor();
        String ci = v.campo("ci").texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        String nombre = v.campo("nombre").texto().requerido()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido").texto().requerido()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String contrasenia = v.campo("contrasenia").texto().requerido()
                .minCaracteres(Usuario.CONTRASENIA_MIN).maxCaracteres(Usuario.CONTRASENIA_MAX).valor();
        v.verificar();
        return detalleDe("Solicitante Registrado",
                servicio.registrarSolicitante(rolCodigo, ci, nombre, apellido, contrasenia, correoRemitente));
    }

    public Respuesta registrarTecnico(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci", "nombre", "apellido", "correo", "contrasenia");
        Validador v = new Validador(comando::valor);
        String ci = v.campo("ci").texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        String nombre = v.campo("nombre").texto().requerido()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido").texto().requerido()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String correo = v.campo("correo").correo().requerido()
                .minCaracteres(Usuario.CORREO_MIN).maxCaracteres(Usuario.CORREO_MAX).valor();
        String contrasenia = v.campo("contrasenia").texto().requerido()
                .minCaracteres(Usuario.CONTRASENIA_MIN).maxCaracteres(Usuario.CONTRASENIA_MAX).valor();
        v.verificar();
        return detalleDe("Técnico Registrado",
                servicio.registrarTecnico(ci, nombre, apellido, correo, contrasenia));
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros();
        return tablaDeUsuarios("Usuarios", servicio.listar());
    }

    public Respuesta mostrar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci");
        return detalleDe("Usuario", servicio.mostrar(leerCi(comando)));
    }

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci", "nombre", "apellido", "correo", "contrasenia", "activo");
        Validador v = new Validador(comando::valor);
        String ci = v.campo("ci").texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        String nombre = v.campo("nombre").texto()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido").texto()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String correo = v.campo("correo").correo()
                .minCaracteres(Usuario.CORREO_MIN).maxCaracteres(Usuario.CORREO_MAX).valor();
        String contrasenia = v.campo("contrasenia").texto()
                .minCaracteres(Usuario.CONTRASENIA_MIN).maxCaracteres(Usuario.CONTRASENIA_MAX).valor();
        Boolean activo = v.campo("activo").booleano().valor();
        v.verificar();
        return detalleDe("Usuario Actualizado",
                servicio.actualizar(ci, nombre, apellido, correo, contrasenia, activo));
    }

    public Respuesta desactivar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ci");
        Usuario usuario = servicio.desactivar(leerCi(comando));
        return new Respuesta.Mensaje("Usuario Desactivado", "El usuario " + usuario.getNombre() + " "
                + usuario.getApellido() + " (" + usuario.getCorreo() + ") fue desactivado.");
    }

    public Respuesta listarRoles(Comando comando, String correoRemitente) {
        comando.verificarParametros();
        return tablaDeRoles("Roles", servicio.listarRoles());
    }

    private String leerCi(Comando comando) {
        Validador v = new Validador(comando::valor);
        String ci = v.campo("ci").texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        v.verificar();
        return ci;
    }

    private Respuesta detalleDe(String titulo, Usuario usuario) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("CI", usuario.getCi());
        campos.put("Nombre", usuario.getNombre());
        campos.put("Apellido", usuario.getApellido());
        campos.put("Correo", usuario.getCorreo());
        campos.put("Rol", usuario.getRol().getNombre());
        campos.put("Activo", String.valueOf(usuario.isActivo()));
        return new Respuesta.Detalle(titulo, campos);
    }

    private Respuesta tablaDeUsuarios(String titulo, List<Usuario> usuarios) {
        List<List<String>> filas = usuarios.stream()
                .map(usuario -> List.of(usuario.getCi(), usuario.getNombre(), usuario.getApellido(), usuario.getCorreo(),
                        usuario.getRol().getNombre(), String.valueOf(usuario.isActivo())))
                .toList();
        return new Respuesta.Tabla(titulo, List.of("CI", "Nombre", "Apellido", "Correo", "Rol", "Activo"), filas);
    }

    private Respuesta tablaDeRoles(String titulo, List<Rol> roles) {
        List<List<String>> filas = roles.stream()
                .map(rol -> List.of(rol.getCodigo(), rol.getNombre()))
                .toList();
        return new Respuesta.Tabla(titulo, List.of("Código", "Nombre"), filas);
    }
}
