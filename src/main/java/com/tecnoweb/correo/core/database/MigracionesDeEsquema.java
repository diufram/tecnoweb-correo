package com.tecnoweb.correo.core.database;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

public class MigracionesDeEsquema {
    private static final String UBICACION_DE_SCRIPTS = "classpath:db/migration";
    private static final String VERSION_DEL_ESQUEMA_INICIAL = "18";

    private final ConfiguracionBd configuracion;

    public MigracionesDeEsquema(ConfiguracionBd configuracion) {
        this.configuracion = configuracion;
    }

    public ConfiguracionBd configuracion() {
        return configuracion;
    }

    public int aplicar() {
        MigrateResult resultado = configurar().migrate();
        return resultado.migrationsExecuted;
    }

    private Flyway configurar() {
        return Flyway.configure()
                .dataSource(configuracion.url(), configuracion.usuario(), configuracion.contrasenia())
                .locations(UBICACION_DE_SCRIPTS)
                .baselineOnMigrate(true)
                .baselineVersion(VERSION_DEL_ESQUEMA_INICIAL)
                .load();
    }
}
