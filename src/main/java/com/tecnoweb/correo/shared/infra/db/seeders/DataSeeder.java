package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;

/**
 * Coordinates database seeders for initial roles, system user, FAQs, categories, and priorities.
 */
public final class DataSeeder {

    private static volatile boolean seeded = false;

    private DataSeeder() {
    }

    public static void seedIfEmpty() {
        if (seeded) {
            return;
        }
        synchronized (DataSeeder.class) {
            if (seeded) {
                return;
            }
            AppLogger.boxStart("Running Database Seeders");
            try {
                RoleSeeder.seedIfEmpty();
                UserSeeder.seedIfEmpty();
                FaqSeeder.seedIfEmpty();
                CategorySeeder.seedIfEmpty();
                PrioritySeeder.seedIfEmpty();
                seeded = true;
                AppLogger.boxEnd("SUCCESS", "Seeders completed (Role, User, Faq, Category, Priority)");
            } catch (RuntimeException ex) {
                AppLogger.error("DATABASE", "Seeder error: " + ex.getMessage());
                throw ex;
            }
        }
    }
}
