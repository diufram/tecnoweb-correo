package com.tecnoweb.correo.modules.metrics.services;

import com.tecnoweb.correo.modules.metrics.repositories.TicketStatsRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.infra.db.models.User;

/**
 * Restricts indicators and reports to active users with an internal role.
 */
public class StatsAccessGuard {

    private static final String INTERNAL_ONLY_ERROR = "Only internal roles can view metrics and reports";

    private final TicketStatsRepository repository;

    public StatsAccessGuard(TicketStatsRepository repository) {
        this.repository = repository;
    }

    /** @throws IllegalArgumentException when the sender is unknown, inactive or not internal */
    public void requireInternal(CommandDTO command) {
        User sender = repository.findActiveUserWithRole(command.getSender())
                .orElseThrow(() -> new IllegalArgumentException("Active user not found: " + command.getSender()));
        boolean internal = sender.getRole() != null && Boolean.TRUE.equals(sender.getRole().getInternal());
        if (!internal) {
            throw new IllegalArgumentException(INTERNAL_ONLY_ERROR);
        }
    }
}
