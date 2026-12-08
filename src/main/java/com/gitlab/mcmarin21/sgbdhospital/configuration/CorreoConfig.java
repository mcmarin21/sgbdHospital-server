package com.gitlab.mcmarin21.sgbdhospital.configuration;

import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.CanalNotificacion;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.LogCanalNotificacion;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.ResendCanalNotificacion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Canal de los avisos: con la variable de entorno RESEND_API_KEY se mandan correos reales con Resend; sin ella (pruebas,
 * desarrollo) solo se escriben en el log.
 */
@Slf4j
@Configuration
public class CorreoConfig {

    @Bean
    CanalNotificacion canalNotificacion(@Value("${resend.api-key:}") String apiKey,
                                        @Value("${hospital.correo.remitente}") String remitente) {
        if (apiKey.isBlank()) {
            log.warn("Sin RESEND_API_KEY: los correos solo se escriben en el log");
            return new LogCanalNotificacion();
        }
        log.info("Correos con Resend, remitente {}", remitente);
        return new ResendCanalNotificacion(apiKey, remitente);
    }
}
