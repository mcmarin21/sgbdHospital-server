package com.gitlab.mcmarin21.sgbdhospital.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Reloj del sistema como bean: en producción es la hora real; las pruebas usan uno fijo. */
@Configuration
public class RelojConfig {

    @Bean
    Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
