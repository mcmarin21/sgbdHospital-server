package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Canal provisional: escribe en el log el correo que se enviaría. */
@Slf4j
@Component
public class LogCanalNotificacion implements CanalNotificacion {

    @Override
    public void enviar(String para, String asunto, String mensaje) {
        log.info("[CORREO] para={} | asunto={}\n{}", para, asunto, mensaje);
    }
}
