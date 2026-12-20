package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.comandos.ComandoLeido;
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

    public Respuesta registrarSolicitante(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(5);
        Validador v = new Validador();
        String rolCodigo = v.campo("rol_codigo", comando.valor(0)).texto().requerido()
                .minCaracteres(1).maxCaracteres(Rol.CODIGO_MAX).valor();
        String ci = v.campo("ci", comando.valor(1)).texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        String nombre = v.campo("nombre", comando.valor(2)).texto().requerido()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido", comando.valor(3)).texto().requerido()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String contrasenia = v.campo("contrasenia", comando.valor(4)).texto().requerido()
                .minCaracteres(Usuario.CONTRASENIA_MIN).maxCaracteres(Usuario.CONTRASENIA_MAX).valor();
        v.verificar();
        return detalleDe("Solicitante Registrado",
                servicio.registrarSolicitante(rolCodigo, ci, nombre, apellido, contrasenia, correoRemitente));
    }

    public Respuesta registrarTecnico(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(5);
        Validador v = new Validador();
        String ci = v.campo("ci", comando.valor(0)).texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        String nombre = v.campo("nombre", comando.valor(1)).texto().requerido()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido", comando.valor(2)).texto().requerido()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String correo = v.campo("correo", comando.valor(3)).correo().requerido()
                .minCaracteres(Usuario.CORREO_MIN).maxCaracteres(Usuario.CORREO_MAX).valor();
        String contrasenia = v.campo("contrasenia", comando.valor(4)).texto().requerido()
                .minCaracteres(Usuario.CONTRASENIA_MIN).maxCaracteres(Usuario.CONTRASENIA_MAX).valor();
        v.verificar();
        return detalleDe("Técnico Registrado",
                servicio.registrarTecnico(ci, nombre, apellido, correo, contrasenia));
    }

    public Respuesta listar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(0);
        return tablaDeUsuarios("Usuarios", servicio.listar());
    }

    public Respuesta mostrar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(1);
        return detalleDe("Usuario", servicio.mostrar(leerCi(comando)));
    }

    public Respuesta actualizar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(6);
        Validador v = new Validador();
        String ci = v.campo("ci", comando.valor(0)).texto().requerido()
                .minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        String nombre = v.campo("nombre", comando.valor(1)).texto()
                .minCaracteres(Usuario.NOMBRE_MIN).maxCaracteres(Usuario.NOMBRE_MAX).soloLetras().valor();
        String apellido = v.campo("apellido", comando.valor(2)).texto()
                .minCaracteres(Usuario.APELLIDO_MIN).maxCaracteres(Usuario.APELLIDO_MAX).soloLetras().valor();
        String correo = v.campo("correo", comando.valor(3)).correo()
                .minCaracteres(Usuario.CORREO_MIN).maxCaracteres(Usuario.CORREO_MAX).valor();
        String contrasenia = v.campo("contrasenia", comando.valor(4)).texto()
                .minCaracteres(Usuario.CONTRASENIA_MIN).maxCaracteres(Usuario.CONTRASENIA_MAX).valor();
        Boolean activo = v.campo("activo", comando.valor(5)).booleano().valor();
        v.verificar();
        return detalleDe("Usuario Actualizado",
                servicio.actualizar(ci, nombre, apellido, correo, contrasenia, activo));
    }

    public Respuesta desactivar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(1);
        Usuario usuario = servicio.desactivar(leerCi(comando));
        return new Respuesta.Mensaje("Usuario Desactivado", "El usuario " + usuario.getNombre() + " "
                + usuario.getApellido() + " (" + usuario.getCorreo() + ") fue desactivado.");
    }

    public Respuesta listarRoles(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(0);
        return tablaDeRoles("Roles", servicio.listarRoles());
    }

    private String leerCi(ComandoLeido comando) {
        Validador v = new Validador();
        String ci = v.campo("ci", comando.valor(0)).texto().requerido()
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
