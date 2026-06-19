package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;

public class DataSeeder {

    private static volatile boolean seeded = false;

    public static void seedIfEmpty() {
        if (seeded) {
            return;
        }
        synchronized (DataSeeder.class) {
            if (seeded) {
                return;
            }

            AppLogger.boxStart("DATABASE - Iniciando seeders...");

            try {
                ClienteSeeder.seedIfEmpty();
                AppLogger.boxLine("Clientes", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Clientes", "Error: " + e.getMessage());
            }

            try {
                PropietarioSeeder.seedIfEmpty();
                AppLogger.boxLine("Propietario", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Propietario", "Error: " + e.getMessage());
            }

            try {
                ProveedorSeeder.seedIfEmpty();
                AppLogger.boxLine("Proveedores", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Proveedores", "Error: " + e.getMessage());
            }

            try {
                ProductoSeeder.seedIfEmpty();
                AppLogger.boxLine("Productos", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Productos", "Error: " + e.getMessage());
            }

            try {
                LoteSeeder.seedIfEmpty();
                AppLogger.boxLine("Lotes", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Lotes", "Error: " + e.getMessage());
            }

            try {
                InventarioSeeder.seedIfEmpty();
                AppLogger.boxLine("Inventarios", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Inventarios", "Error: " + e.getMessage());
            }

            try {
                CompraSeeder.seedIfEmpty();
                AppLogger.boxLine("Compras", "Completado");
            } catch (Exception e) {
                AppLogger.boxLine("Compras", "Error: " + e.getMessage());
            }

            seeded = true;
            AppLogger.boxEnd("SUCCESS", "Seeders completados");
        }
    }
}
