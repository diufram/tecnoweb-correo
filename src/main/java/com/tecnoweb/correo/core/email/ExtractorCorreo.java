package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.adjuntos.AdjuntoRecibido;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.mail.Address;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Part;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeUtility;

public class ExtractorCorreo {
    private static final String PREFIJO_ID_SIN_ENCABEZADO = "sin-id-";
    private static final List<String> CABECERAS_DE_INTERES = List.of(
            "Auto-Submitted", "Precedence", "List-Unsubscribe", "List-Id", "X-Autoreply", "X-Auto-Response-Suppress",
            "Return-Path", "In-Reply-To", "References");

    private final long maximoBytesPorAdjunto;

    public ExtractorCorreo() {
        this(Long.MAX_VALUE - 1);
    }

    /** Un adjunto que pese más de {@code maximoBytesPorAdjunto} no se lee: se informa su tamaño y nada más. */
    public ExtractorCorreo(long maximoBytesPorAdjunto) {
        this.maximoBytesPorAdjunto = maximoBytesPorAdjunto;
    }

    public CorreoRecibido extraer(Message mensaje) throws MessagingException, IOException {
        StringBuilder texto = new StringBuilder();
        StringBuilder html = new StringBuilder();
        List<AdjuntoRecibido> adjuntos = new ArrayList<>();
        recolectarCuerpo(mensaje, texto, html, adjuntos);
        String cuerpo = texto.isEmpty() ? quitarHtml(html.toString()) : texto.toString().trim();
        return new CorreoRecibido(extraerIdMensaje(mensaje), extraerRemitente(mensaje), extraerAsunto(mensaje), cuerpo,
                extraerCabeceras(mensaje), adjuntos);
    }

    private Map<String, String> extraerCabeceras(Message mensaje) throws MessagingException {
        Map<String, String> cabeceras = new LinkedHashMap<>();
        for (String nombre : CABECERAS_DE_INTERES) {
            String[] valores = mensaje.getHeader(nombre);
            if (valores != null && valores.length > 0 && valores[0] != null) {
                cabeceras.put(nombre, MimeUtility.unfold(valores[0]).trim());
            }
        }
        return cabeceras;
    }

    String extraerAsunto(Message mensaje) throws MessagingException {
        String[] encabezados = mensaje.getHeader("Subject");
        String crudo = (encabezados != null && encabezados.length > 0) ? encabezados[0] : null;
        return decodificarAsunto(crudo, mensaje.getSubject());
    }

    static String decodificarAsunto(String encabezadoCrudo, String asuntoAlternativo) {
        String origen = encabezadoCrudo != null ? encabezadoCrudo : asuntoAlternativo;
        if (origen == null) {
            return "";
        }
        String sinPlegar = MimeUtility.unfold(origen);
        if (sinPlegar.contains("=?")) {
            try {
                return MimeUtility.decodeText(sinPlegar).trim();
            } catch (UnsupportedEncodingException ex) {
                return sinPlegar.trim();
            }
        }
        return recuperarUtf8Crudo(sinPlegar).trim();
    }

    private String extraerIdMensaje(Message mensaje) throws MessagingException {
        String[] encabezados = mensaje.getHeader("Message-ID");
        boolean sinEncabezado = encabezados == null || encabezados.length == 0 || encabezados[0] == null
                || encabezados[0].isBlank();
        return sinEncabezado ? PREFIJO_ID_SIN_ENCABEZADO + UUID.randomUUID() : encabezados[0].trim();
    }

    private String extraerRemitente(Message mensaje) throws MessagingException {
        Address[] remitentes = mensaje.getFrom();
        if (remitentes == null || remitentes.length == 0) {
            return "";
        }
        if (remitentes[0] instanceof InternetAddress direccion) {
            return direccion.getAddress() == null ? "" : direccion.getAddress().trim();
        }
        String crudo = remitentes[0].toString();
        int inicio = crudo.indexOf('<');
        int fin = crudo.indexOf('>');
        return inicio >= 0 && fin > inicio ? crudo.substring(inicio + 1, fin).trim() : crudo.trim();
    }

    private void recolectarCuerpo(Part parte, StringBuilder texto, StringBuilder html, List<AdjuntoRecibido> adjuntos)
            throws MessagingException, IOException {
        if (parte.isMimeType("multipart/*")) {
            recolectarMultiparte(parte, texto, html, adjuntos);
            return;
        }
        if (esAdjunto(parte)) {
            adjuntos.add(leerAdjunto(parte));
            return;
        }
        if (parte.isMimeType("text/plain")) {
            agregar(texto, parte.getContent());
        } else if (parte.isMimeType("text/html")) {
            agregar(html, parte.getContent());
        }
    }

    private void recolectarMultiparte(Part parte, StringBuilder texto, StringBuilder html,
            List<AdjuntoRecibido> adjuntos) throws MessagingException, IOException {
        if (parte.getContent() instanceof Multipart multiparte) {
            for (int i = 0; i < multiparte.getCount(); i++) {
                recolectarCuerpo(multiparte.getBodyPart(i), texto, html, adjuntos);
            }
        }
    }

    private AdjuntoRecibido leerAdjunto(Part parte) throws MessagingException, IOException {
        String nombre = parte.getFileName();
        nombre = nombre == null ? "adjunto" : MimeUtility.decodeText(nombre);
        try (InputStream entrada = parte.getInputStream()) {
            byte[] contenido = entrada.readNBytes((int) Math.min(maximoBytesPorAdjunto + 1, Integer.MAX_VALUE - 8));
            if (contenido.length > maximoBytesPorAdjunto) {
                long restante = entrada.transferTo(OutputStream.nullOutputStream());
                return new AdjuntoRecibido(nombre, contenido.length + restante, null);
            }
            return new AdjuntoRecibido(nombre, contenido.length, contenido);
        }
    }

    private boolean esAdjunto(Part parte) throws MessagingException {
        String nombreArchivo = parte.getFileName();
        return Part.ATTACHMENT.equalsIgnoreCase(parte.getDisposition())
                || (nombreArchivo != null && !nombreArchivo.isBlank());
    }

    private void agregar(StringBuilder destino, Object contenido) {
        if (contenido == null) {
            return;
        }
        if (!destino.isEmpty()) {
            destino.append("\n");
        }
        destino.append(contenido);
    }

    private String quitarHtml(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return html.replaceAll("(?is)<style.*?>.*?</style>", " ")
                .replaceAll("(?is)<script.*?>.*?</script>", " ")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>", "\n")
                .replaceAll("<[^>]+>", " ")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\n\\s+", "\n")
                .trim();
    }

    private static String recuperarUtf8Crudo(String valor) {
        boolean tieneBytesAltos = false;
        for (int i = 0; i < valor.length(); i++) {
            char caracter = valor.charAt(i);
            if (caracter > 0xFF) {
                return valor;
            }
            if (caracter >= 0x80) {
                tieneBytesAltos = true;
            }
        }
        if (!tieneBytesAltos) {
            return valor;
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(valor.getBytes(StandardCharsets.ISO_8859_1)))
                    .toString();
        } catch (CharacterCodingException ex) {
            return valor;
        }
    }
}
