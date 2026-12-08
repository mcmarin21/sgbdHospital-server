package com.gitlab.mcmarin21.sgbdhospital.service.seguridad;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder jwtEncoder;

    @Value("${hospital.seguridad.duracion-sesion:8h}")
    private Duration duracion;

    public TokenEmitido emitir(Sesion sesion) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(duracion);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("sgbdHospital")
                .issuedAt(ahora)
                .expiresAt(expira)
                .subject(String.valueOf(sesion.idUsuario()))
                .claim(Sesion.PERFIL, sesion.perfil().name())
                .claim(Sesion.NOMBRE, sesion.nombre());
        if (sesion.curp() != null) {
            claims.claim(Sesion.CURP, sesion.curp());
        }
        if (sesion.idEmpleado() != null) {
            claims.claim(Sesion.ID_EMPLEADO, sesion.idEmpleado());
        }
        if (sesion.cedulaProfesional() != null) {
            claims.claim(Sesion.CEDULA, sesion.cedulaProfesional());
        }
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
        return new TokenEmitido(token, expira);
    }

    public record TokenEmitido(String token, Instant expiraEn) {
    }
}
