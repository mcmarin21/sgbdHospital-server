package com.gitlab.mcmarin21.sgbdhospital.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Tareas programadas (vencimiento de pagos e inasistencias). Llaman a procedimientos de
 * SQL Server, así que se apagan con hospital.tareas.habilitadas=false (p. ej. en pruebas con H2).
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "hospital.tareas.habilitadas", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
