package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import lombok.extern.slf4j.Slf4j;

/** Manda los avisos como correo real con la API de Resend (https://resend.com/docs/api-reference/emails/send-email). */
@Slf4j
public class ResendCanalNotificacion implements CanalNotificacion {

    private final Resend resend;
    private final String remitente;

    public ResendCanalNotificacion(String apiKey, String remitente) {
        this.resend = new Resend(apiKey);
        this.remitente = remitente;
    }

    @Override
    public void enviar(String para, String asunto, String mensaje) {
        CreateEmailOptions correo = CreateEmailOptions.builder()
                .from(remitente)
                .to(para)
                .subject(asunto)
                .text(mensaje)
                .build();
        try {
            String id = resend.emails().send(correo).getId();
            log.info("[CORREO] enviado a {} | asunto={} | id={}", para, asunto, id);
        } catch (ResendException e) {
            // NotificacionService registra el fallo sin deshacer la operación que generó el aviso
            throw new IllegalStateException("Resend rechazó el correo: " + e.getMessage(), e);
        }
    }
}
