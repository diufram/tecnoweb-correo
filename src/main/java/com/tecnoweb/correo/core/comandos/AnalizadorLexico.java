package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.dto.ValorParametro;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import com.tecnoweb.correo.core.logging.Bitacora;
import com.tecnoweb.correo.modules.asignacion.AsignacionServicio;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.conversacion.ConversacionServicio;
import com.tecnoweb.correo.modules.faq.FaqServicio;
import com.tecnoweb.correo.modules.indicador.IndicadorServicio;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.reporte.ReporteServicio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.ticket.TicketServicio;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AnalizadorLexico {
    private static final String ORIGEN_LOG = "ANALIZADOR";
    private static final String DIRECTOR = RolSistema.DIRECTOR.name();
    private static final String TECNICO = RolSistema.TECNICO.name();
    private static final String DOCENTE = RolSistema.DOCENTE.name();
    private static final String ESTUDIANTE = RolSistema.ESTUDIANTE.name();
    private static final String[] ENCABEZADO_AYUDA = {"Comando", "Acceso", "Uso"};
    private static final String[][] COMANDOS_AYUDA = {
        {"AYUDA", "Público", "AYUDA[*]"},
        {"REGISTRAR_SOLICITANTE", "Público",
            "REGISTRAR_SOLICITANTE[rol_id: entero, nombre: texto, apellido: texto, contrasenia: texto]"},
        {"REGISTRAR_TECNICO", DIRECTOR,
            "REGISTRAR_TECNICO[nombre: texto, apellido: texto, correo: correo, contrasenia: texto]"},
        {"LISTAR_USUARIO", DIRECTOR, "LISTAR_USUARIO[*]"},
        {"MOSTRAR_USUARIO", DIRECTOR, "MOSTRAR_USUARIO[usuario_id: entero]"},
        {"ACTUALIZAR_USUARIO", DIRECTOR,
            "ACTUALIZAR_USUARIO[usuario_id: entero, nombre?: texto, apellido?: texto, correo?: correo, "
                    + "contrasenia?: texto, activo?: booleano]"},
        {"DESACTIVAR_USUARIO", DIRECTOR, "DESACTIVAR_USUARIO[usuario_id: entero]"},
        {"LISTAR_ROL", DIRECTOR, "LISTAR_ROL[*]"},
        {"LISTAR_FAQ", DIRECTOR, "LISTAR_FAQ[*] o LISTAR_FAQ[activo?: booleano]"},
        {"MOSTRAR_FAQ", DIRECTOR, "MOSTRAR_FAQ[faq_id: entero]"},
        {"REGISTRAR_FAQ", DIRECTOR, "REGISTRAR_FAQ[pregunta: texto, respuesta: texto]"},
        {"ACTUALIZAR_FAQ", DIRECTOR,
            "ACTUALIZAR_FAQ[faq_id: entero, pregunta?: texto, respuesta?: texto, activo?: booleano]"},
        {"DESACTIVAR_FAQ", DIRECTOR, "DESACTIVAR_FAQ[faq_id: entero]"},
        {"LISTAR_CATEGORIA", DIRECTOR, "LISTAR_CATEGORIA[*] o LISTAR_CATEGORIA[activo?: booleano]"},
        {"MOSTRAR_CATEGORIA", DIRECTOR, "MOSTRAR_CATEGORIA[categoria_id: entero]"},
        {"REGISTRAR_CATEGORIA", DIRECTOR, "REGISTRAR_CATEGORIA[nombre: texto, descripcion?: texto]"},
        {"ACTUALIZAR_CATEGORIA", DIRECTOR,
            "ACTUALIZAR_CATEGORIA[categoria_id: entero, nombre?: texto, descripcion?: texto, activo?: booleano]"},
        {"DESACTIVAR_CATEGORIA", DIRECTOR, "DESACTIVAR_CATEGORIA[categoria_id: entero]"},
        {"CREAR_TICKET", DOCENTE + ", " + ESTUDIANTE,
            "CREAR_TICKET[conversacion_id: entero, asunto: texto, descripcion: texto]"},
        {"ASIGNAR_TICKET", DIRECTOR, "ASIGNAR_TICKET[ticket_id: entero, tecnico_id: entero]"},
        {"RESPONDER_TICKET", TECNICO + ", " + DOCENTE + ", " + ESTUDIANTE,
            "RESPONDER_TICKET[ticket_id: entero, texto: texto]"},
        {"CLASIFICAR_TICKET", TECNICO, "CLASIFICAR_TICKET[ticket_id: entero, categoria_id: entero]"},
        {"RESOLVER_TICKET", TECNICO, "RESOLVER_TICKET[ticket_id: entero]"},
        {"CERRAR_TICKET", DOCENTE + ", " + ESTUDIANTE, "CERRAR_TICKET[ticket_id: entero]"},
        {"LISTAR_NOTIFICACION", DIRECTOR, "LISTAR_NOTIFICACION[*] o LISTAR_NOTIFICACION[ticket_id?: entero]"},
        {"LISTAR_TICKET", TECNICO + ", " + DOCENTE + ", " + ESTUDIANTE + ", " + DIRECTOR,
            "LISTAR_TICKET[*] o LISTAR_TICKET[estado?: texto, categoria_id?: entero, tecnico_id?: entero]"},
        {"MOSTRAR_TICKET", TECNICO + ", " + DOCENTE + ", " + ESTUDIANTE + ", " + DIRECTOR,
            "MOSTRAR_TICKET[ticket_id: entero]"},
        {"LISTAR_CONVERSACION", DIRECTOR, "LISTAR_CONVERSACION[*] o LISTAR_CONVERSACION[estado?: texto, faq_id?: entero]"},
        {"MOSTRAR_CONVERSACION", DIRECTOR, "MOSTRAR_CONVERSACION[conversacion_id: entero]"},
        {"CALCULAR_FRT", DIRECTOR + ", " + TECNICO,
            "CALCULAR_FRT[*] o CALCULAR_FRT[desde?: fecha, hasta?: fecha]"},
        {"CALCULAR_MTTR", DIRECTOR + ", " + TECNICO,
            "CALCULAR_MTTR[*] o CALCULAR_MTTR[desde?: fecha, hasta?: fecha]"},
        {"REPORTE_TICKET", DIRECTOR + ", " + TECNICO,
            "REPORTE_TICKET[*] o REPORTE_TICKET[agrupar?: texto, desde?: fecha, hasta?: fecha]"},
        {"REPORTE_BOT", DIRECTOR + ", " + TECNICO,
            "REPORTE_BOT[*] o REPORTE_BOT[desde?: fecha, hasta?: fecha]"}
    };

    private final UsuarioServicio usuarioServicio;
    private final RolServicio rolServicio;
    private final FaqServicio faqServicio;
    private final CategoriaServicio categoriaServicio;
    private final TicketServicio ticketServicio;
    private final AsignacionServicio asignacionServicio;
    private final NotificacionServicio notificacionServicio;
    private final ConversacionServicio conversacionServicio;
    private final IndicadorServicio indicadorServicio;
    private final ReporteServicio reporteServicio;

    public AnalizadorLexico(UsuarioServicio usuarioServicio, RolServicio rolServicio, FaqServicio faqServicio,
            CategoriaServicio categoriaServicio, TicketServicio ticketServicio,
            AsignacionServicio asignacionServicio, NotificacionServicio notificacionServicio,
            ConversacionServicio conversacionServicio, IndicadorServicio indicadorServicio,
            ReporteServicio reporteServicio) {
        this.indicadorServicio = indicadorServicio;
        this.reporteServicio = reporteServicio;
        this.conversacionServicio = conversacionServicio;
        this.ticketServicio = ticketServicio;
        this.asignacionServicio = asignacionServicio;
        this.notificacionServicio = notificacionServicio;
        this.usuarioServicio = usuarioServicio;
        this.rolServicio = rolServicio;
        this.faqServicio = faqServicio;
        this.categoriaServicio = categoriaServicio;
    }

    public RespuestaDTO analizar(CorreoEntrante correo) {
        try {
            ComandoDTO comando = leerComando(correo.asunto()).conRemitente(correo.remitente());
            RespuestaDTO respuesta = ejecutar(comando);
            Bitacora.informar(ORIGEN_LOG, "analizar: el comando '" + comando.getComando() + "' enviado por "
                    + correo.remitente() + " se ejecutó correctamente");
            return respuesta;
        } catch (ErrorComando ex) {
            Bitacora.advertir(ORIGEN_LOG, "analizar: el asunto '" + correo.asunto() + "' enviado por "
                    + correo.remitente() + " fue rechazado: " + ex.getMessage());
            return new RespuestaDTO("Error", null, ex.getMessage());
        } catch (RuntimeException ex) {
            Bitacora.error(ORIGEN_LOG, "analizar: falló de forma inesperada el asunto '" + correo.asunto()
                    + "' enviado por " + correo.remitente() + ". Detalle: " + ex.getMessage(), ex);
            return new RespuestaDTO("Error", null, "Error inesperado del sistema: " + ex.getMessage());
        }
    }

    private RespuestaDTO ejecutar(ComandoDTO comando) {
        String remitente = comando.getRemitente();
        return switch (comando.getComando()) {
            case "AYUDA" -> listarAyuda();
            case "REGISTRAR_SOLICITANTE" -> usuarioServicio.registrarSolicitante(comando);
            case "REGISTRAR_TECNICO" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield usuarioServicio.registrarTecnico(comando);
            }
            case "LISTAR_USUARIO" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield usuarioServicio.listar(comando);
            }
            case "MOSTRAR_USUARIO" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield usuarioServicio.mostrar(comando);
            }
            case "ACTUALIZAR_USUARIO" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield usuarioServicio.actualizar(comando);
            }
            case "DESACTIVAR_USUARIO" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield usuarioServicio.desactivar(comando);
            }
            case "LISTAR_ROL" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield rolServicio.listar(comando);
            }
            case "LISTAR_FAQ" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield faqServicio.listar(comando);
            }
            case "MOSTRAR_FAQ" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield faqServicio.mostrar(comando);
            }
            case "REGISTRAR_FAQ" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield faqServicio.registrar(comando);
            }
            case "ACTUALIZAR_FAQ" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield faqServicio.actualizar(comando);
            }
            case "DESACTIVAR_FAQ" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield faqServicio.desactivar(comando);
            }
            case "LISTAR_CATEGORIA" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield categoriaServicio.listar(comando);
            }
            case "MOSTRAR_CATEGORIA" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield categoriaServicio.mostrar(comando);
            }
            case "REGISTRAR_CATEGORIA" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield categoriaServicio.registrar(comando);
            }
            case "ACTUALIZAR_CATEGORIA" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield categoriaServicio.actualizar(comando);
            }
            case "DESACTIVAR_CATEGORIA" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield categoriaServicio.desactivar(comando);
            }
            case "CREAR_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, DOCENTE, ESTUDIANTE);
                yield ticketServicio.crear(comando);
            }
            case "ASIGNAR_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield asignacionServicio.asignar(comando);
            }
            case "RESPONDER_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, TECNICO, DOCENTE, ESTUDIANTE);
                yield ticketServicio.responder(comando);
            }
            case "CLASIFICAR_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, TECNICO);
                yield ticketServicio.clasificar(comando);
            }
            case "RESOLVER_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, TECNICO);
                yield ticketServicio.resolver(comando);
            }
            case "CERRAR_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, DOCENTE, ESTUDIANTE);
                yield ticketServicio.cerrar(comando);
            }
            case "LISTAR_NOTIFICACION" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield notificacionServicio.listar(comando);
            }
            case "LISTAR_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR, TECNICO, DOCENTE, ESTUDIANTE);
                yield ticketServicio.listar(comando);
            }
            case "MOSTRAR_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR, TECNICO, DOCENTE, ESTUDIANTE);
                yield ticketServicio.mostrar(comando);
            }
            case "LISTAR_CONVERSACION" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield conversacionServicio.listar(comando);
            }
            case "MOSTRAR_CONVERSACION" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR);
                yield conversacionServicio.mostrar(comando);
            }
            case "CALCULAR_FRT" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR, TECNICO);
                yield indicadorServicio.calcularFrt(comando);
            }
            case "CALCULAR_MTTR" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR, TECNICO);
                yield indicadorServicio.calcularMttr(comando);
            }
            case "REPORTE_TICKET" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR, TECNICO);
                yield reporteServicio.reporteTicket(comando);
            }
            case "REPORTE_BOT" -> {
                usuarioServicio.verificarAcceso(remitente, DIRECTOR, TECNICO);
                yield reporteServicio.reporteBot(comando);
            }
            default -> throw new ErrorComando("El comando '" + comando.getComando()
                    + "' no existe. Usa AYUDA[*] para ver los comandos disponibles.");
        };
    }

    private static RespuestaDTO listarAyuda() {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_AYUDA);
        filas.addAll(List.of(COMANDOS_AYUDA));
        return new RespuestaDTO("Ayuda de Comandos", filas.toArray(new String[0][]), null);
    }

    public static ComandoDTO leerComando(String asunto) {
        if (asunto == null || asunto.isBlank()) {
            throw new ErrorComando("El asunto está vacío. Se esperaba COMANDO[valor, ...] o AYUDA[*].");
        }
        return new Lector(asunto).leerComando();
    }

    private static final class Lector {
        private final String texto;
        private int posicion;

        Lector(String texto) {
            this.texto = texto;
        }

        ComandoDTO leerComando() {
            saltarEspacios();
            String nombre = leerNombre();
            saltarEspacios();
            esperar('[');
            List<ValorParametro> valores = leerValores(nombre);
            leerFinal();
            return new ComandoDTO(nombre, valores);
        }

        private String leerNombre() {
            int inicio = posicion;
            if (posicion >= texto.length() || !esLetra(texto.charAt(posicion))) {
                throw new ErrorComando("El comando debe empezar con una letra en la posición " + posicion + ".");
            }
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            return texto.substring(inicio, posicion).toUpperCase(Locale.ROOT);
        }

        private List<ValorParametro> leerValores(String nombre) {
            saltarEspacios();
            if (consumir('*')) {
                saltarEspacios();
                esperar(']');
                return List.of();
            }
            if (consumir(']')) {
                return List.of();
            }
            List<ValorParametro> valores = new ArrayList<>();
            while (true) {
                saltarEspacios();
                valores.add(esDelimitador(actual(nombre)) ? ValorParametro.vacio() : leerValor());
                saltarEspacios();
                char delimitador = actual(nombre);
                posicion++;
                if (delimitador == ']') {
                    return valores;
                }
                if (delimitador != ',') {
                    throw new ErrorComando("Se esperaba ',' o ']' después del valor " + valores.size()
                            + " en la posición " + (posicion - 1) + ", pero se encontró '" + delimitador + "'.");
                }
            }
        }

        private ValorParametro leerValor() {
            char inicial = texto.charAt(posicion);
            if (inicial == '"') {
                return leerTexto();
            }
            if (Character.isDigit(inicial) || inicial == '-') {
                return leerEntero();
            }
            if (esLetra(inicial)) {
                return leerBooleano();
            }
            throw new ErrorComando("Valor no válido en la posición " + posicion
                    + ". Usa \"texto\", 123 o true/false.");
        }

        private ValorParametro leerTexto() {
            posicion++;
            StringBuilder valor = new StringBuilder();
            while (posicion < texto.length()) {
                char actual = texto.charAt(posicion);
                if (actual == '"') {
                    posicion++;
                    return ValorParametro.deTexto(valor.toString());
                }
                if (actual == '\\') {
                    valor.append(leerEscape());
                } else {
                    valor.append(actual);
                    posicion++;
                }
            }
            throw new ErrorComando("Falta cerrar las comillas de un texto.");
        }

        private char leerEscape() {
            if (posicion + 1 >= texto.length()) {
                throw new ErrorComando("Falta cerrar las comillas de un texto.");
            }
            char escapado = texto.charAt(posicion + 1);
            posicion += 2;
            return switch (escapado) {
                case 'n' -> '\n';
                case 't' -> '\t';
                case '"', '\\' -> escapado;
                default -> throw new ErrorComando("Secuencia de escape no válida '\\" + escapado + "'.");
            };
        }

        private ValorParametro leerEntero() {
            int inicio = posicion;
            if (texto.charAt(posicion) == '-') {
                posicion++;
            }
            int inicioDigitos = posicion;
            while (posicion < texto.length() && Character.isDigit(texto.charAt(posicion))) {
                posicion++;
            }
            boolean sinDigitos = posicion == inicioDigitos;
            boolean sigueTexto = posicion < texto.length()
                    && (texto.charAt(posicion) == '.' || esCaracterDeNombre(texto.charAt(posicion)));
            if (sinDigitos || sigueTexto) {
                throw new ErrorComando("Entero no válido en la posición " + inicio
                        + ". No se permiten decimales ni letras.");
            }
            return ValorParametro.deEntero(texto.substring(inicio, posicion));
        }

        private ValorParametro leerBooleano() {
            int inicio = posicion;
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            String palabra = texto.substring(inicio, posicion).toLowerCase(Locale.ROOT);
            if (palabra.equals("true") || palabra.equals("false")) {
                return ValorParametro.deBooleano(palabra);
            }
            throw new ErrorComando("Valor no válido '" + texto.substring(inicio, posicion) + "' en la posición "
                    + inicio + ". Los textos van entre comillas \"...\".");
        }

        private void leerFinal() {
            saltarEspacios();
            if (posicion < texto.length() && texto.charAt(posicion) == ';') {
                posicion++;
            }
            saltarEspacios();
            if (posicion < texto.length()) {
                throw new ErrorComando("Texto inesperado después de ']' en la posición " + posicion + ".");
            }
        }

        private char actual(String nombre) {
            if (posicion >= texto.length()) {
                throw new ErrorComando("Falta cerrar ']' en el comando '" + nombre + "'.");
            }
            return texto.charAt(posicion);
        }

        private void esperar(char esperado) {
            if (!consumir(esperado)) {
                throw new ErrorComando("Se esperaba '" + esperado + "' en la posición " + posicion + ".");
            }
        }

        private boolean consumir(char esperado) {
            if (posicion < texto.length() && texto.charAt(posicion) == esperado) {
                posicion++;
                return true;
            }
            return false;
        }

        private void saltarEspacios() {
            while (posicion < texto.length() && Character.isWhitespace(texto.charAt(posicion))) {
                posicion++;
            }
        }

        private static boolean esDelimitador(char caracter) {
            return caracter == ',' || caracter == ']';
        }

        private static boolean esLetra(char caracter) {
            return (caracter >= 'a' && caracter <= 'z') || (caracter >= 'A' && caracter <= 'Z');
        }

        private static boolean esCaracterDeNombre(char caracter) {
            return esLetra(caracter) || Character.isDigit(caracter) || caracter == '_';
        }
    }
}
