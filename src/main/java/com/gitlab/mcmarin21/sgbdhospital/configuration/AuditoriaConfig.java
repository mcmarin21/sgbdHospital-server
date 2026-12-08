package com.gitlab.mcmarin21.sgbdhospital.configuration;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Cada vez que la app toma una conexión del pool le dice a SQL Server quién es el usuario de
 * la sesión (sp_set_session_context 'id_usuario'). Los triggers de bitácora lo leen con
 * SESSION_CONTEXT; en las tareas automáticas no hay sesión, se manda NULL y queda "Sistema".
 * Se manda siempre (también NULL) porque las conexiones del pool se reutilizan.
 */
@Configuration
public class AuditoriaConfig {

    @Bean
    static BeanPostProcessor usuarioEnSesionSql() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof DataSource ds && !(bean instanceof UsuarioEnSesionDataSource)) {
                    return new UsuarioEnSesionDataSource(ds);
                }
                return bean;
            }
        };
    }

    static class UsuarioEnSesionDataSource extends DelegatingDataSource {

        private volatile Boolean sqlServer;

        UsuarioEnSesionDataSource(DataSource destino) {
            super(destino);
        }

        @Override
        public Connection getConnection() throws SQLException {
            return conUsuario(super.getConnection());
        }

        @Override
        public Connection getConnection(String username, String password) throws SQLException {
            return conUsuario(super.getConnection(username, password));
        }

        private Connection conUsuario(Connection conexion) throws SQLException {
            try {
                if (sqlServer == null) {
                    sqlServer = conexion.getMetaData().getDatabaseProductName().toLowerCase().contains("microsoft");
                }
                if (sqlServer) {
                    try (PreparedStatement ps = conexion.prepareStatement(
                            "EXEC sys.sp_set_session_context @key = N'id_usuario', @value = ?")) {
                        Integer idUsuario = usuarioActual();
                        if (idUsuario == null) {
                            ps.setNull(1, Types.INTEGER);
                        } else {
                            ps.setInt(1, idUsuario);
                        }
                        ps.execute();
                    }
                }
                return conexion;
            } catch (SQLException | RuntimeException e) {
                conexion.close();
                throw e;
            }
        }

        private static Integer usuarioActual() {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                return Integer.valueOf(jwt.getSubject());
            }
            return null;
        }
    }
}
