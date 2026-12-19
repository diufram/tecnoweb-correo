package com.tecnoweb.correo;

import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.database.ConexionDatabase;
import com.tecnoweb.correo.core.database.ConfiguracionBd;
import com.tecnoweb.correo.core.database.ManejadorErrorBd;
import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.email.ProveedoresDeCorreo;
import com.tecnoweb.correo.core.email.gmail.ProveedorGmail;
import com.tecnoweb.correo.core.email.propio.ProveedorPropio;
import com.tecnoweb.correo.core.errores.ManejadorDeErrores;
import com.tecnoweb.correo.core.errores.ManejadorErrorAplicacion;
import com.tecnoweb.correo.core.errores.ManejadorErrorInesperado;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.modules.usuario.UsuarioComandos;
import com.tecnoweb.correo.modules.usuario.UsuarioControlador;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public record Sistema(
        ConexionDatabase conexion,
        ProcesadorDeComandos procesador,
        ManejadorDeErrores manejadorDeErrores,
        ProveedorDeCorreo correo) {
    public static Sistema construir(Function<String, String> entorno, Logger logger) {
        ConexionDatabase conexion = new ConexionDatabase(ConfiguracionBd.desde(entorno), logger.paraOrigen("DATABASE"));
        Transacciones transacciones = new Transacciones(conexion);
        UsuarioRepositorio usuarios = new UsuarioRepositorio(transacciones);
        RolRepositorio roles = new RolRepositorio(transacciones);

        RegistradorDeComandos registrador = new RegistradorDeComandos();
        UsuarioServicio usuarioServicio = new UsuarioServicio(transacciones, usuarios, roles, new HashContrasenia());
        registrador.registrar(new UsuarioComandos(new UsuarioControlador(usuarioServicio)));

        ManejadorDeErrores manejadorDeErrores = new ManejadorDeErrores(List.of(
                new ManejadorErrorBd(),
                new ManejadorErrorAplicacion(),
                new ManejadorErrorInesperado()), logger.paraOrigen("ERRORES"));

        return new Sistema(conexion, new ProcesadorDeComandos(registrador, usuarios), manejadorDeErrores,
                proveedoresDeCorreo().crearElConfigurado(entorno, logger));
    }

    public static ProveedoresDeCorreo proveedoresDeCorreo() {
        return new ProveedoresDeCorreo(Map.of(
                "propio", ProveedorPropio::new,
                "gmail", ProveedorGmail::new));
    }
}
