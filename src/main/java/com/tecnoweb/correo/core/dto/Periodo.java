package com.tecnoweb.correo.core.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public record Periodo(Optional<LocalDate> desde, Optional<LocalDate> hasta) {
    public boolean contiene(LocalDateTime fecha) {
        boolean despuesDelInicio = desde.map(inicio -> !fecha.isBefore(inicio.atStartOfDay())).orElse(true);
        boolean antesDelFin = hasta.map(fin -> fecha.isBefore(fin.plusDays(1).atStartOfDay())).orElse(true);
        return despuesDelInicio && antesDelFin;
    }
}
