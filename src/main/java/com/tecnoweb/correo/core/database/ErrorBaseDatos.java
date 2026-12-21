package com.tecnoweb.correo.core.database;

import java.net.ConnectException;
import java.net.SocketException;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLTransientConnectionException;
import java.util.regex.Pattern;

public class ErrorBaseDatos extends RuntimeException {
    public enum Tipo {
        CONEXION(null),
        CONCURRENCIA(null),
        TIEMPO_AGOTADO(null),
        DATO_DUPLICADO("Ya existe un registro con esos datos."),
        REFERENCIA_INVALIDA("La operación afecta a datos relacionados o hace referencia a datos que no existen."),
        DATO_OBLIGATORIO("Falta un dato obligatorio."),
        DATO_DEMASIADO_LARGO("Uno de los datos supera el largo permitido."),
        DATO_INVALIDO("Uno de los datos no tiene un valor válido."),
        DESCONOCIDO("Ocurrió un error, inténtalo nuevamente.");

        private final String mensajeParaUsuario;

        Tipo(String mensajeParaUsuario) {
            this.mensajeParaUsuario = mensajeParaUsuario;
        }

        public String getMensajeParaUsuario() {
            return mensajeParaUsuario;
        }

        public boolean esReintentable() {
            return mensajeParaUsuario == null;
        }
    }

    private static final Pattern DETALLE_CON_DATOS_DE_LA_FILA =
            Pattern.compile("(?m)^(\\s*Detail: Failing row contains ).*$");
    private static final String DATOS_OMITIDOS = "(datos omitidos)";

    private final Tipo tipo;

    public ErrorBaseDatos(Throwable causa, Tipo tipo) {
        super("Falló una operación con la base de datos (" + tipo + ")", sinDatosDeLaFila(causa));
        this.tipo = tipo;
    }

    public static ErrorBaseDatos desde(Throwable causa) {
        return new ErrorBaseDatos(causa, clasificar(causa));
    }

    private static Throwable sinDatosDeLaFila(Throwable causa) {
        if (!(causa instanceof SQLException sql) || sql.getMessage() == null
                || !DETALLE_CON_DATOS_DE_LA_FILA.matcher(sql.getMessage()).find()) {
            return causa;
        }
        String mensaje = DETALLE_CON_DATOS_DE_LA_FILA.matcher(sql.getMessage())
                .replaceAll("$1" + DATOS_OMITIDOS);
        SQLException sinDatos = new SQLException(mensaje, sql.getSQLState(), sql.getErrorCode(),
                sinDatosDeLaFila(sql.getCause()));
        sinDatos.setStackTrace(sql.getStackTrace());
        return sinDatos;
    }

    public static Tipo clasificar(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            Tipo tipo = clasificarEslabon(actual);
            if (tipo != Tipo.DESCONOCIDO) {
                return tipo;
            }
        }
        return Tipo.DESCONOCIDO;
    }

    public Tipo getTipo() {
        return tipo;
    }

    /** Devuelve la clase y mensaje de la causa más profunda con información útil. */
    public static String describirCausaRaiz(Throwable error) {
        Throwable raiz = error;
        Throwable seleccionada = error;
        while (raiz != null) {
            if (raiz.getMessage() != null && !raiz.getMessage().isBlank()) {
                seleccionada = raiz;
            }
            raiz = raiz.getCause();
        }
        if (seleccionada == null) {
            return "sin detalle";
        }
        String detalle = seleccionada.getMessage();
        return detalle == null || detalle.isBlank()
                ? seleccionada.getClass().getSimpleName()
                : seleccionada.getClass().getSimpleName() + ": " + detalle.replaceAll("\\s+", " ").trim();
    }

    /** Devuelve la primera ubicación de archivo y línea relevante del proyecto (o de la excepción). */
    public static String ubicacionDe(Throwable error) {
        StackTraceElement primero = null;
        StackTraceElement respaldoProyecto = null;
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            for (StackTraceElement frame : actual.getStackTrace()) {
                if (primero == null) {
                    primero = frame;
                }
                String clase = frame.getClassName();
                if (clase.startsWith("com.tecnoweb.correo.")) {
                    if (respaldoProyecto == null) {
                        respaldoProyecto = frame;
                    }
                    if (!clase.equals(ErrorBaseDatos.class.getName())
                            && !clase.equals(Db.class.getName())
                            && !clase.equals(ConexionBd.class.getName())) {
                        return formatearFrame(frame);
                    }
                }
            }
        }
        if (respaldoProyecto != null) {
            return formatearFrame(respaldoProyecto);
        }
        return primero != null ? formatearFrame(primero) : "ubicación desconocida";
    }

    /** Arma un mensaje claro para consola cuando falla la conexión a la base de datos. */
    public static String describirFalloDeConexion(Throwable error, ConfiguracionBd configuracion) {
        String destino = configuracion != null
                ? configuracion.url() + ", usuario=" + configuracion.usuario()
                : "base de datos configurada";
        String estadoSql = buscarEstadoSql(error);
        String sugerencia = sugerenciaPara(error, estadoSql);
        return "No se pudo conectar correctamente a la base de datos (" + destino + ") en "
                + ubicacionDe(error) + " | Causa: " + describirCausaRaiz(error) + " | " + sugerencia;
    }

    public static boolean esErrorDeConexionODestino(Throwable error) {
        if (clasificar(error) == Tipo.CONEXION) {
            return true;
        }
        String estado = buscarEstadoSql(error);
        return estado != null && (estado.startsWith("28") || "3D000".equals(estado));
    }

    private static String formatearFrame(StackTraceElement frame) {
        String archivo = frame.getFileName() != null ? frame.getFileName() : frame.getClassName();
        return frame.getLineNumber() > 0 ? archivo + ":" + frame.getLineNumber() : archivo;
    }

    private static String buscarEstadoSql(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            if (actual instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return null;
    }

    private static String sugerenciaPara(Throwable error, String estadoSql) {
        if (estadoSql != null && estadoSql.startsWith("28")) {
            return "Revisa DB_USER y DB_PASS en .env.";
        }
        if ("3D000".equals(estadoSql)) {
            return "La base de datos indicada en DB_DATABASE no existe.";
        }
        if (clasificar(error) == Tipo.CONEXION) {
            return "Verifica que PostgreSQL esté iniciado y que DB_HOST y DB_PORT sean correctos en .env.";
        }
        return "Verifica que PostgreSQL esté activo y revisa DB_HOST, DB_PORT, DB_DATABASE, DB_USER y DB_PASS en .env.";
    }

    private static Tipo clasificarEslabon(Throwable eslabon) {
        if (esFalloDeConexion(eslabon)) {
            return Tipo.CONEXION;
        }
        if (eslabon instanceof SQLException sql && sql.getSQLState() != null) {
            return clasificarPorEstadoSql(sql.getSQLState());
        }
        return Tipo.DESCONOCIDO;
    }

    private static Tipo clasificarPorEstadoSql(String estado) {
        return switch (estado) {
            case "23505" -> Tipo.DATO_DUPLICADO;
            case "23503" -> Tipo.REFERENCIA_INVALIDA;
            case "23502" -> Tipo.DATO_OBLIGATORIO;
            case "22001" -> Tipo.DATO_DEMASIADO_LARGO;
            case "23514", "22003", "22P02", "22007", "22008" -> Tipo.DATO_INVALIDO;
            case "40001", "40P01" -> Tipo.CONCURRENCIA;
            case "57014" -> Tipo.TIEMPO_AGOTADO;
            case "57P01", "57P02", "57P03" -> Tipo.CONEXION;
            default -> estado.startsWith("08") ? Tipo.CONEXION : Tipo.DESCONOCIDO;
        };
    }

    private static boolean esFalloDeConexion(Throwable error) {
        return error instanceof SQLTransientConnectionException
                || error instanceof SQLNonTransientConnectionException
                || error instanceof ConnectException
                || error instanceof SocketException;
    }
}
