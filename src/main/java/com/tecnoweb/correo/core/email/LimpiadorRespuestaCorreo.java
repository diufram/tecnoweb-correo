package com.tecnoweb.correo.core.email;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts only the newly written text from an email reply, stripping quoted
 * thread history added by clients such as Gmail, Outlook, Apple Mail, or Thunderbird.
 */
public final class LimpiadorRespuestaCorreo {

    private static final List<Pattern> QUOTE_START_PATTERNS = List.of(
            // Gmail / Spanish clients: "El vie, 20 nov 2026 a la(s) 2:03 a.m., <...> escribió:"
            Pattern.compile(
                    "(?is)(?:^|\\s)El\\s+(?:lun|mar|mi[eé]|jue|vie|s[aá]b|dom)[\\.,]?\\s+\\d{1,2}\\b.{0,220}?escribi[oó]\\s*:"),
            // Spanish full date format: "El 20 de noviembre de 2026 ... escribió:"
            Pattern.compile(
                    "(?is)(?:^|\\s)El\\s+\\d{1,2}\\s+(?:de\\s+)?[a-záéíóúñ]+\\b.{0,220}?escribi[oó]\\s*:"),
            // Gmail / Apple Mail / English clients: "On Fri, Nov 20, 2026 at 2:03 AM ... wrote:"
            Pattern.compile(
                    "(?is)(?:^|\\s)On\\s+(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)[\\.,]?\\s+.{0,220}?wrote\\s*:"),
            Pattern.compile(
                    "(?is)(?:^|\\s)On\\s+\\d{1,2}\\s+[A-Za-z]+\\b.{0,220}?wrote\\s*:"),
            // Outlook / webmail dividers
            Pattern.compile("(?im)^\\s*-{2,}\\s*(?:Original Message|Mensaje original)\\s*-{2,}\\s*$"),
            Pattern.compile("(?m)^\\s*_{5,}\\s*$"),
            Pattern.compile("(?is)(?:^|\\n)\\s*(?:De|From)\\s*:\\s*[^\\n]+\\n\\s*(?:Enviado(?:\\s+el)?|Sent|Fecha|Date)\\s*:"),
            // Collapsed inline quoted blocks (e.g. from HTML-stripped replies: "... > Mesa de ayuda > > ...")
            Pattern.compile("(?s)\\s+>\\s+.*>\\s*"));

    private LimpiadorRespuestaCorreo() {
    }

    /**
     * Returns the reply text with quoted email history removed, or an empty string
     * if nothing remains after cleaning.
     */
    public static String extraerTextoRespuestaLimpio(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return "";
        }

        String normalized = rawBody.replace("\r\n", "\n").replace("\r", "\n");
        int cutIndex = normalized.length();

        for (Pattern pattern : QUOTE_START_PATTERNS) {
            Matcher matcher = pattern.matcher(normalized);
            if (matcher.find() && matcher.start() < cutIndex) {
                cutIndex = matcher.start();
            }
        }

        String beforeQuoteHeader = normalized.substring(0, cutIndex);
        String withoutQuotedLines = quitarLineasCitadasAlFinal(beforeQuoteHeader);
        return withoutQuotedLines.trim();
    }

    private static String quitarLineasCitadasAlFinal(String text) {
        String[] lines = text.split("\n", -1);
        List<String> kept = new ArrayList<>(lines.length);
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith(">")) {
                break;
            }
            kept.add(line);
        }
        return String.join("\n", kept);
    }
}
