package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.Template;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/** Manda los avisos como correo real con la API de Resend (https://resend.com/docs/api-reference/emails/send-email). */
@Slf4j
public class ResendCanalNotificacion implements CanalNotificacion {

    private final Resend resend;

    public ResendCanalNotificacion(String apiKey) {
        this.resend = new Resend(apiKey);
    }

    @Override
    public void enviar(String para, String idTemplate, Map<String, Object> variables) {
        Template template = Template.builder()
                .id(idTemplate)
                .variables(variables)
                .build();
        CreateEmailOptions correo = CreateEmailOptions.builder()
                .to(para)
                .template(template)
                .build();
        try {
            String id = resend.emails().send(correo).getId();
            log.info("[CORREO] enviado a {} | con template {} | id={}", para, idTemplate, id);
        } catch (ResendException e) {
            // NotificacionService registra el fallo sin deshacer la operación que generó el aviso
            throw new IllegalStateException("Resend rechazó el correo: " + e.getMessage(), e);
        }
    }
}
