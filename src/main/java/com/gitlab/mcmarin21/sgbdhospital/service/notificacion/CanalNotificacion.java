package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import java.util.Map;

/**
 * Por dónde salen los avisos al paciente: {@link ResendCanalNotificacion} (correo real) o
 * {@link LogCanalNotificacion} (solo log). CorreoConfig elige según haya RESEND_API_KEY.
 */
public interface CanalNotificacion {

    public void enviar(String para, String idTemplate, Map<String, Object> variables);
}
