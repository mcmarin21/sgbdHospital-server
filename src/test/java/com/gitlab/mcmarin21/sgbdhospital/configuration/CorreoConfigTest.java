package com.gitlab.mcmarin21.sgbdhospital.configuration;

import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.LogCanalNotificacion;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.ResendCanalNotificacion;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CorreoConfigTest {

    private final CorreoConfig config = new CorreoConfig();

    @Test
    void sinLlaveLosCorreosSoloVanAlLog() {
        assertThat(config.canalNotificacion(" ", "Hospital <onboarding@resend.dev>"))
                .isInstanceOf(LogCanalNotificacion.class);
    }

    @Test
    void conLlaveSeMandanConResend() {
        assertThat(config.canalNotificacion("re_prueba", "Hospital <onboarding@resend.dev>"))
                .isInstanceOf(ResendCanalNotificacion.class);
    }
}
