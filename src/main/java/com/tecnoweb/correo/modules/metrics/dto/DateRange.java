package com.tecnoweb.correo.modules.metrics.dto;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Optional creation-date window of a metrics/report command. {@code from} is inclusive and
 * {@code toExclusive} is the start of the day after {@code hasta}; either bound may be {@code null}.
 */
public record DateRange(LocalDateTime from, LocalDateTime toExclusive) {

    public static final String FROM_KEY = "desde";
    public static final String TO_KEY = "hasta";

    public static DateRange parse(CommandDTO command, String signature) {
        LocalDate from = parseDate(command, FROM_KEY, signature);
        LocalDate to = parseDate(command, TO_KEY, signature);
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "Parameter 'desde' cannot be after 'hasta'. Expected format: " + signature);
        }
        return new DateRange(
                from == null ? null : from.atStartOfDay(),
                to == null ? null : to.plusDays(1).atStartOfDay());
    }

    private static LocalDate parseDate(CommandDTO command, String key, String signature) {
        String raw = CommandInputValidator.optionalString(command, key, signature);
        if (raw == null) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be a date \"yyyy-MM-dd\", received '" + raw
                            + "'. Expected format: " + signature);
        }
    }
}
