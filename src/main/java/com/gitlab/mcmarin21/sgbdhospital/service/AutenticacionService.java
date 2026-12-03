package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Empleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Recepcionista;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoUsuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.RecepcionistaRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginEmpleadoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SesionResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.CredencialesInvalidasException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
public class AutenticacionService {

    private final PacienteService pacienteService;
    private final EmpleadoRepository empleadoRepository;
    private final DoctorRepository doctorRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public SesionResponse loginPaciente(LoginPacienteRequest req) {
        PacienteResponse paciente = pacienteService.login(req);
        String nombre = String.join(" ", paciente.nombre(), paciente.apePat(), paciente.apeMat());
        Sesion sesion = new Sesion(paciente.idUsuario(), Perfil.PACIENTE, nombre, paciente.curp(), null, null);
        TokenService.TokenEmitido token = tokenService.emitir(sesion);
        return new SesionResponse(token.token(), "Bearer", token.expiraEn(), Perfil.PACIENTE.name(),
                paciente.idUsuario(), nombre, paciente.curp(), null, null, null, null, paciente);
    }

    /**
     * RF 1.2.8: login con número de empleado y contraseña; el perfil sale de tipo_empleado.
     * Un empleado dado de baja (activo = 0) no puede entrar. Cualquier fallo responde igual
     * para no revelar qué números de empleado existen.
     */
    @Transactional(readOnly = true)
    public SesionResponse loginEmpleado(LoginEmpleadoRequest req) {
        Empleado empleado = empleadoRepository.findById(req.numeroEmpleado())
                .orElseThrow(CredencialesInvalidasException::new);
        Usuario usuario = empleado.getIdUsuario();
        if (!Boolean.TRUE.equals(empleado.getActivo())
                || usuario.getTipoUsuario() != TipoUsuario.EMPLEADO
                || !coincide(req.contrasena(), usuario.getContrasena())) {
            throw new CredencialesInvalidasException();
        }

        Perfil perfil = Perfil.de(empleado.getTipoEmpleado());
        String nombre = String.join(" ", usuario.getNombre(), usuario.getApePat(), usuario.getApeMat());
        String cedula = null;
        String especialidad = null;
        Integer ventanilla = null;
        if (perfil == Perfil.DOCTOR) {
            Doctor doctor = doctorRepository.findByIdEmpleado_Id(empleado.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "El empleado " + empleado.getId() + " es doctor pero no tiene registro en dbo.doctor"));
            cedula = doctor.getCedulaProfesional();
            especialidad = doctor.getIdEspecialidad().getNombre();
        } else if (perfil == Perfil.RECEPCIONISTA) {
            ventanilla = recepcionistaRepository.findByIdEmpleado_Id(empleado.getId())
                    .map(Recepcionista::getVentanilla)
                    .orElse(null);
        }

        Sesion sesion = new Sesion(usuario.getId(), perfil, nombre, null, empleado.getId(), cedula);
        TokenService.TokenEmitido token = tokenService.emitir(sesion);
        return new SesionResponse(token.token(), "Bearer", token.expiraEn(), perfil.name(),
                usuario.getId(), nombre, null, empleado.getId(), cedula, especialidad, ventanilla, null);
    }

    private static boolean coincide(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
