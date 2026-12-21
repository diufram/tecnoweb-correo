package com.tecnoweb.correo.core.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class ConexionBd implements AutoCloseable {
    private static final int TAMANO_MAXIMO_DEL_POOL = 5;
    private static final int TAMANO_MINIMO_DEL_POOL = 1;
    private static final long TIEMPO_ESPERA_CONEXION_MS = 5_000L;
    private static final long SIN_VERIFICAR_AL_CREAR = -1L;

    private final HikariDataSource pool;
    private final TunelSshBd tunelSsh;

    public ConexionBd(ConfiguracionBd configuracion) {
        this(configuracion, null);
    }

    public ConexionBd(ConfiguracionBd configuracion, TunelSshBd tunelSsh) {
        HikariConfig ajustes = new HikariConfig();
        ajustes.setJdbcUrl(configuracion.url());
        ajustes.setUsername(configuracion.usuario());
        ajustes.setPassword(configuracion.contrasenia());
        ajustes.setMinimumIdle(TAMANO_MINIMO_DEL_POOL);
        ajustes.setMaximumPoolSize(TAMANO_MAXIMO_DEL_POOL);
        ajustes.setConnectionTimeout(TIEMPO_ESPERA_CONEXION_MS);
        ajustes.setInitializationFailTimeout(SIN_VERIFICAR_AL_CREAR);
        ajustes.addDataSourceProperty("reWriteBatchedInserts", "true");
        this.pool = new HikariDataSource(ajustes);
        this.tunelSsh = tunelSsh;
    }

    public Connection abrir() throws SQLException {
        return pool.getConnection();
    }

    @Override
    public void close() {
        try {
            pool.close();
        } finally {
            if (tunelSsh != null) {
                tunelSsh.close();
            }
        }
    }
}
