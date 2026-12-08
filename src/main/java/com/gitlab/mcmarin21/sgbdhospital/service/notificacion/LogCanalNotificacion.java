package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/** Canal sin envío real: escribe en el log el correo que se enviaría (cuando no hay RESEND_API_KEY). */
@Slf4j
public class LogCanalNotificacion implements CanalNotificacion {

    @Override
    public void enviar(String para, String idTemplate, Map<String, Object> variables) {
        log.info("[CORREO] enviado a {} | con template {}", para, idTemplate);
    }
}
