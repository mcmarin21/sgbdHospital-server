package com.gitlab.mcmarin21.sgbdhospital.configuration;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/**
 * Autenticación con token JWT (Authorization: Bearer ...) que se obtiene en
 * POST /v1/paciente/login o POST /v1/empleado/login. Aquí se decide qué perfil puede usar
 * cada endpoint; que un paciente solo vea lo suyo se revisa en los controladores (Sesion).
 */
@Slf4j
@Configuration
public class SeguridadConfig {

    private static final String DOCTOR = "DOCTOR";
    private static final String PACIENTE = "PACIENTE";
    private static final String RECEPCIONISTA = "RECEPCIONISTA";
    private static final String ADMINISTRADOR = "ADMINISTRADOR";

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("perfil");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(roles);

        http.csrf(c -> c.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Públicos: registro, login y catálogos para agendar
                        .requestMatchers(HttpMethod.POST, "/v1/paciente", "/v1/paciente/login", "/v1/empleado/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v1/especialidad", "/v1/especialidad/*/doctor",
                                "/v1/doctor/*/fecha", "/v1/doctor/*/horario",
                                "/v1/alergia", "/v1/enfermedad-cronica", "/v1/tipo-sangre",
                                "/v1/tipo-alergia", "/v1/tipo-enfermedad-cronica").permitAll()
                        // Citas
                        .requestMatchers(HttpMethod.POST, "/v1/cita", "/v1/cita/*/pago").hasRole(PACIENTE)
                        .requestMatchers(HttpMethod.POST, "/v1/cita/*/cancelacion").hasAnyRole(PACIENTE, RECEPCIONISTA)
                        .requestMatchers(HttpMethod.GET, "/v1/cita/dia").hasRole(RECEPCIONISTA)
                        .requestMatchers(HttpMethod.GET, "/v1/cita/*").hasRole(PACIENTE)
                        .requestMatchers(HttpMethod.POST, "/v1/cita/*/atencion").hasRole(RECEPCIONISTA)
                        .requestMatchers("/v1/cita/*/receta", "/v1/doctor/agenda").hasRole(DOCTOR)
                        // Empleados: solicitudes (RF 1.2.8) y consultas de la recepción
                        .requestMatchers("/v1/doctor/vacaciones", "/v1/doctor/emergencia").hasRole(DOCTOR)
                        .requestMatchers("/v1/emergencia", "/v1/emergencia/**").hasRole(RECEPCIONISTA)
                        .requestMatchers("/v1/empleado/solicitud-cambio").hasAnyRole(DOCTOR, RECEPCIONISTA)
                        .requestMatchers(HttpMethod.GET, "/v1/empleado/yo").hasAnyRole(DOCTOR, RECEPCIONISTA, ADMINISTRADOR)
                        .requestMatchers(HttpMethod.GET, "/v1/doctor").hasAnyRole(RECEPCIONISTA, ADMINISTRADOR)
                        // Administración (RF 1.2.8.3)
                        .requestMatchers(HttpMethod.GET, "/v1/almacen/**").hasAnyRole(RECEPCIONISTA, ADMINISTRADOR)
                        .requestMatchers("/v1/almacen/**").hasRole(RECEPCIONISTA)
                        // Caja (RF 1.2.7): cobra la recepción; la administración consulta los tiques
                        .requestMatchers(HttpMethod.GET, "/v1/caja/tique", "/v1/caja/tique/*").hasAnyRole(RECEPCIONISTA, ADMINISTRADOR)
                        .requestMatchers("/v1/caja/**").hasRole(RECEPCIONISTA)
                        // Estudios (RF 1.2.5.4): solo el doctor registra la realización; la recepción entrega
                        .requestMatchers(HttpMethod.GET, "/v1/estudio").hasAnyRole(RECEPCIONISTA, DOCTOR, ADMINISTRADOR)
                        .requestMatchers(HttpMethod.POST, "/v1/estudio/*/realizacion").hasRole(DOCTOR)
                        .requestMatchers(HttpMethod.POST, "/v1/estudio/*/entrega").hasRole(RECEPCIONISTA)
                        .requestMatchers("/v1/admin/**").hasRole(ADMINISTRADOR)
                        // Historial médico y bitácoras (RF 1.2.9 a 1.2.11)
                        .requestMatchers("/v1/paciente/*/historial-medico").hasRole(DOCTOR)
                        .requestMatchers(HttpMethod.GET, "/v1/paciente/*/vacuna").hasAnyRole(PACIENTE, RECEPCIONISTA, ADMINISTRADOR, DOCTOR)
                        .requestMatchers(HttpMethod.GET, "/v1/paciente/*/estudio").hasAnyRole(PACIENTE, RECEPCIONISTA, ADMINISTRADOR, DOCTOR)
                        .requestMatchers(HttpMethod.GET, "/v1/bitacora/estatus-cita").hasRole(ADMINISTRADOR)
                        .requestMatchers(HttpMethod.GET, "/v1/bitacora/historial-cita").hasAnyRole(DOCTOR, ADMINISTRADOR)
                        // Pacientes
                        .requestMatchers(HttpMethod.GET, "/v1/paciente").hasAnyRole(RECEPCIONISTA, ADMINISTRADOR)
                        .requestMatchers(HttpMethod.GET, "/v1/paciente/*").hasAnyRole(PACIENTE, RECEPCIONISTA, ADMINISTRADOR)
                        .requestMatchers(HttpMethod.GET, "/v1/paciente/*/cita").hasAnyRole(PACIENTE, RECEPCIONISTA)
                        .requestMatchers("/v1/paciente/**").hasRole(PACIENTE)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint((req, res, e) -> error(res, HttpServletResponse.SC_UNAUTHORIZED,
                                "Inicia sesión para continuar (token ausente, inválido o vencido)"))
                        .accessDeniedHandler((req, res, e) -> error(res, HttpServletResponse.SC_FORBIDDEN,
                                "Tu perfil no tiene permiso para esta operación")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> error(res, HttpServletResponse.SC_UNAUTHORIZED,
                                "Inicia sesión para continuar (token ausente, inválido o vencido)"))
                        .accessDeniedHandler((req, res, ex) -> error(res, HttpServletResponse.SC_FORBIDDEN,
                                "Tu perfil no tiene permiso para esta operación")));
        return http.build();
    }

    /**
     * Llave para firmar los tokens (HS256, mínimo 32 caracteres). Si no se configura
     * hospital.seguridad.jwt-secreto se genera una al azar: las sesiones se pierden al reiniciar.
     */
    @Bean
    SecretKey llaveJwt(@Value("${hospital.seguridad.jwt-secreto:}") String secreto) {
        byte[] bytes;
        if (secreto == null || secreto.isBlank()) {
            log.warn("hospital.seguridad.jwt-secreto no está configurado: se usa una llave temporal "
                    + "y las sesiones se pierden al reiniciar la app");
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            bytes = secreto.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException("hospital.seguridad.jwt-secreto debe tener al menos 32 caracteres");
            }
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey llave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(llave));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey llave) {
        return NimbusJwtDecoder.withSecretKey(llave).macAlgorithm(MacAlgorithm.HS256).build();
    }

    private static void error(HttpServletResponse res, int status, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":true,\"mensaje\":\"" + mensaje + "\"}");
    }
}
