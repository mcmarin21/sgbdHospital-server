package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

/**
 * Por dónde salen los avisos al paciente: {@link ResendCanalNotificacion} (correo real) o
 * {@link LogCanalNotificacion} (solo log). CorreoConfig elige según haya RESEND_API_KEY.
 */
public interface CanalNotificacion {

    void enviar(String para, String asunto, String mensaje);
}
