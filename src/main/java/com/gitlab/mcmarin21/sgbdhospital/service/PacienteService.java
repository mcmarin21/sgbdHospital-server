package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.CredencialesInvalidasException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.util.PacienteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final DireccionRepository direccionRepository;
    private final TipoSangreRepository tipoSangreRepository;

    @Transactional
    public PacienteResponse registrar(RegistroPacienteRequest req) {
        String curp = req.curp().toUpperCase(Locale.ROOT);
        String correo = req.correo().trim().toLowerCase(Locale.ROOT);

        if (pacienteRepository.existsById(curp)) {
            throw new RecursoDuplicadoException("Ya existe un paciente con la CURP " + curp);
        }
        if (pacienteRepository.existsByCorreoIgnoreCase(correo)) {
            throw new RecursoDuplicadoException("Ya existe un paciente con el correo " + correo);
        }

        TipoSangre tipoSangre = tipoSangreRepository.findByTipoIgnoreCase(req.tipoSangre().trim())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el tipo de sangre " + req.tipoSangre()));

        Usuario usuario = new Usuario();
        usuario.setNombre(req.nombre().trim());
        usuario.setApePat(req.apePat().trim());
        usuario.setApeMat(req.apeMat().trim());
        usuario.setContrasena(req.contrasena());
        usuario.setTipoUsuario(TipoUsuario.PACIENTE);
        usuario = usuarioRepository.save(usuario);

        Direccion direccion = direccionRepository.save(PacienteMapper.toDireccion(req.direccion()));

        Paciente paciente = new Paciente();
        paciente.setCurp(curp);
        paciente.setIdUsuario(usuario);
        paciente.setIdDireccion(direccion);
        paciente.setIdTipoSangre(tipoSangre);
        paciente.setFNac(req.fNac());
        paciente.setTutor(req.tutor() == null || req.tutor().isBlank() ? null : req.tutor().trim());
        paciente.setTelefono(req.telefono());
        paciente.setCorreo(correo);
        paciente = pacienteRepository.save(paciente);

        return PacienteMapper.toResponse(paciente);
    }

    @Transactional(readOnly = true)
    public PacienteResponse login(LoginPacienteRequest req) {
        Paciente paciente = pacienteRepository.findById(req.curp().trim().toUpperCase(Locale.ROOT))
                .orElseThrow(CredencialesInvalidasException::new);

        if (paciente.getFBaja() != null || !coincide(req.contrasena(), paciente.getIdUsuario().getContrasena())) {
            throw new CredencialesInvalidasException();
        }
        return PacienteMapper.toResponse(paciente);
    }

    private static boolean coincide(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
