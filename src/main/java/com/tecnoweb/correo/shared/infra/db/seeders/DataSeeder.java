package com.tecnoweb.correo.shared.infra.db.seeders;

import java.util.logging.Level;
import java.util.logging.Logger;

public class DataSeeder {

    private static final Logger LOGGER = Logger.getLogger(DataSeeder.class.getName());
    private static volatile boolean seeded = false;

    public static void seedIfEmpty() {
        if (seeded) {
            return;
        }
        synchronized (DataSeeder.class) {
            if (seeded) {
                return;
            }

            LOGGER.info("=== Iniciando seeders de datos ===");

            try {
                ClienteSeeder.seedIfEmpty();
                LOGGER.info("Seeder clientes completado");
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error en seeder clientes", e);
            }

            try {
                ProductoSeeder.seedIfEmpty();
                LOGGER.info("Seeder productos completado");
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error en seeder productos", e);
            }

            try {
                LoteSeeder.seedIfEmpty();
                LOGGER.info("Seeder lotes completado");
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error en seeder lotes", e);
            }

            try {
                InventarioSeeder.seedIfEmpty();
                LOGGER.info("Seeder inventarios completado");
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error en seeder inventarios", e);
            }

            seeded = true;
            LOGGER.info("=== Seeders completados ===");
        }
    }
}