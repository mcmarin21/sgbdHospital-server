package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import lombok.extern.slf4j.Slf4j;

/** Canal sin envío real: escribe en el log el correo que se enviaría (cuando no hay RESEND_API_KEY). */
@Slf4j
public class LogCanalNotificacion implements CanalNotificacion {

    @Override
    public void enviar(String para, String asunto, String mensaje) {
        log.info("[CORREO] para={} | asunto={}\n{}", para, asunto, mensaje);
    }
}
