package com.gitlab.mcmarin21.sgbdhospital.service.seguridad;

import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Quién hace la petición, leído del token. Los controladores la reciben como parámetro
 * (ver SesionArgumentResolver) en lugar de confiar en la CURP o la cédula que mande el cliente.
 */
public record Sesion(
        Integer idUsuario,
        Perfil perfil,
        String nombre,
        String curp,
        Integer idEmpleado,
        String cedulaProfesional
) {
    static final String PERFIL = "perfil";
    static final String NOMBRE = "nombre";
    static final String CURP = "curp";
    static final String ID_EMPLEADO = "idEmpleado";
    static final String CEDULA = "cedulaProfesional";

    public static Sesion de(Jwt jwt) {
        Number idEmpleado = jwt.getClaim(ID_EMPLEADO);
        return new Sesion(
                Integer.valueOf(jwt.getSubject()),
                Perfil.valueOf(jwt.getClaimAsString(PERFIL)),
                jwt.getClaimAsString(NOMBRE),
                jwt.getClaimAsString(CURP),
                idEmpleado == null ? null : idEmpleado.intValue(),
                jwt.getClaimAsString(CEDULA));
    }

    public boolean es(Perfil p) {
        return perfil == p;
    }

    /** Un paciente solo puede actuar sobre sus propios datos y citas; otros perfiles no se limitan aquí. */
    public void exigirMismoPaciente(String curpSolicitada) {
        if (es(Perfil.PACIENTE) && (curpSolicitada == null || !curp.equalsIgnoreCase(curpSolicitada.trim()))) {
            throw new AccesoDenegadoException("Solo puedes consultar o modificar tus propios datos y citas");
        }
    }

    /** Un doctor solo atiende y consulta recetas de sus propias citas. */
    public void exigirMismoDoctor(String cedulaSolicitada) {
        if (es(Perfil.DOCTOR) && (cedulaSolicitada == null || !cedulaProfesional.equalsIgnoreCase(cedulaSolicitada.trim()))) {
            throw new AccesoDenegadoException("Solo puedes registrar o consultar recetas de tus propias citas");
        }
    }
}
