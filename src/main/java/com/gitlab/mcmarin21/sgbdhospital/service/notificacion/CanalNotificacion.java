package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

/**
 * Por dónde salen los avisos al paciente. Hoy solo existe {@link LogCanalNotificacion};
 * para mandar correos reales basta con otra implementación (p. ej. con spring-boot-starter-mail)
 * sin tocar los servicios que generan los avisos.
 */
public interface CanalNotificacion {

    void enviar(String para, String asunto, String mensaje);
}
