package com.gitlab.mcmarin21.sgbdhospital.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita las tareas periódicas (@Scheduled), p. ej. el vencimiento de líneas de pago.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
