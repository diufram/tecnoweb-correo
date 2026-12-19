package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.comandos.ComandoLeido;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.Validador;
import com.tecnoweb.correo.core.validacion.reglas.Longitud;
import com.tecnoweb.correo.core.validacion.reglas.Minimo;
import com.tecnoweb.correo.core.validacion.reglas.Obligatorio;
import com.tecnoweb.correo.core.validacion.reglas.SoloLetras;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UsuarioControlador {
    private final UsuarioServicio servicio;
    
    public UsuarioControlador(UsuarioServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta registrarSolicitante(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(4);
        Validador validador = new Validador();
        Long rolId = validador.numero("rol_id", comando.valor(0), new Obligatorio<>(), new Minimo(1));
        String nombre = validador.texto("nombre", comando.valor(1), new Obligatorio<>(),
                new Longitud(Usuario.NOMBRE_MIN, Usuario.NOMBRE_MAX), new SoloLetras());
        String apellido = validador.texto("apellido", comando.valor(2), new Obligatorio<>(),
                new Longitud(Usuario.APELLIDO_MIN, Usuario.APELLIDO_MAX), new SoloLetras());
        String contrasenia = validador.texto("contrasenia", comando.valor(3), new Obligatorio<>(),
                new Longitud(Usuario.CONTRASENIA_MIN, Usuario.CONTRASENIA_MAX));
        validador.verificar();
        return detalleDe("Solicitante Registrado",
                servicio.registrarSolicitante(rolId, nombre, apellido, contrasenia, correoRemitente));
    }

    public Respuesta registrarTecnico(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(4);
        Validador validador = new Validador();
        String nombre = validador.texto("nombre", comando.valor(0), new Obligatorio<>(),
                new Longitud(Usuario.NOMBRE_MIN, Usuario.NOMBRE_MAX), new SoloLetras());
        String apellido = validador.texto("apellido", comando.valor(1), new Obligatorio<>(),
                new Longitud(Usuario.APELLIDO_MIN, Usuario.APELLIDO_MAX), new SoloLetras());
        String correo = validador.correo("correo", comando.valor(2), new Obligatorio<>(),
                new Longitud(Usuario.CORREO_MIN, Usuario.CORREO_MAX));
        String contrasenia = validador.texto("contrasenia", comando.valor(3), new Obligatorio<>(),
                new Longitud(Usuario.CONTRASENIA_MIN, Usuario.CONTRASENIA_MAX));
        validador.verificar();
        return detalleDe("Técnico Registrado",
                servicio.registrarTecnico(nombre, apellido, correo, contrasenia));
    }

    public Respuesta listar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(0);
        return tablaDeUsuarios("Usuarios", servicio.listar());
    }

    public Respuesta mostrar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(1);
        return detalleDe("Usuario", servicio.mostrar(leerUsuarioId(comando)));
    }

    public Respuesta actualizar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(6);
        Validador validador = new Validador();
        Long usuarioId = validador.numero("usuario_id", comando.valor(0), new Obligatorio<>(), new Minimo(1));
        String nombre = validador.texto("nombre", comando.valor(1),
                new Longitud(Usuario.NOMBRE_MIN, Usuario.NOMBRE_MAX), new SoloLetras());
        String apellido = validador.texto("apellido", comando.valor(2),
                new Longitud(Usuario.APELLIDO_MIN, Usuario.APELLIDO_MAX), new SoloLetras());
        String correo = validador.correo("correo", comando.valor(3),
                new Longitud(Usuario.CORREO_MIN, Usuario.CORREO_MAX));
        String contrasenia = validador.texto("contrasenia", comando.valor(4),
                new Longitud(Usuario.CONTRASENIA_MIN, Usuario.CONTRASENIA_MAX));
        Boolean activo = validador.booleano("activo", comando.valor(5));
        validador.verificar();
        return detalleDe("Usuario Actualizado",
                servicio.actualizar(usuarioId, nombre, apellido, correo, contrasenia, activo));
    }

    public Respuesta desactivar(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(1);
        Usuario usuario = servicio.desactivar(leerUsuarioId(comando));
        return new Respuesta.Mensaje("Usuario Desactivado", "El usuario " + usuario.getNombre() + " "
                + usuario.getApellido() + " (" + usuario.getCorreo() + ") fue desactivado.");
    }

    public Respuesta listarRoles(ComandoLeido comando, String correoRemitente) {
        comando.verificarCantidad(0);
        return tablaDeRoles("Roles", servicio.listarRoles());
    }

    private Long leerUsuarioId(ComandoLeido comando) {
        Validador validador = new Validador();
        Long usuarioId = validador.numero("usuario_id", comando.valor(0), new Obligatorio<>(), new Minimo(1));
        validador.verificar();
        return usuarioId;
    }

    private Respuesta detalleDe(String titulo, Usuario usuario) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("ID", String.valueOf(usuario.getId()));
        campos.put("Nombre", usuario.getNombre());
        campos.put("Apellido", usuario.getApellido());
        campos.put("Correo", usuario.getCorreo());
        campos.put("Rol", usuario.getRol().getNombre());
        campos.put("Activo", String.valueOf(usuario.isActivo()));
        return new Respuesta.Detalle(titulo, campos);
    }

    private Respuesta tablaDeUsuarios(String titulo, List<Usuario> usuarios) {
        List<List<String>> filas = usuarios.stream()
                .map(usuario -> List.of(String.valueOf(usuario.getId()), usuario.getNombre(), usuario.getApellido(),
                        usuario.getCorreo(), usuario.getRol().getNombre(), String.valueOf(usuario.isActivo())))
                .toList();
        return new Respuesta.Tabla(titulo, List.of("ID", "Nombre", "Apellido", "Correo", "Rol", "Activo"), filas);
    }

    private Respuesta tablaDeRoles(String titulo, List<Rol> roles) {
        List<List<String>> filas = roles.stream()
                .map(rol -> List.of(String.valueOf(rol.getId()), rol.getNombre()))
                .toList();
        return new Respuesta.Tabla(titulo, List.of("ID", "Nombre"), filas);
    }
}
