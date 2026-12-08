package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.MotivoBaja;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.MotivoBajaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CorreccionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResumenResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Lo que la administración hace con los pacientes (RF 1.2.8.3): corregir CURP, nombre y fecha de
 * nacimiento, y darlos de baja de forma permanente. La cancelación de sus citas pendientes (sin
 * devolución) la hace el trigger tr_paciente_baja_administracion. La búsqueda la usa también la recepción.
 */
@Service
@RequiredArgsConstructor
public class PacienteAdminService {

    /** Los otros motivos los pone el sistema (5 faltas) o el propio paciente (baja voluntaria). */
    static final Set<String> MOTIVOS_ADMINISTRACION = Set.of("Situación legal", "Fallecimiento");

    private final PacienteRepository pacienteRepository;
    private final EmpleadoRepository empleadoRepository;
    private final MotivoBajaRepository motivoBajaRepository;
    private final PacienteService pacienteService;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<PacienteResumenResponse> buscar(String texto) {
        String t = texto == null ? "" : texto.trim().toUpperCase(Locale.ROOT);
        return pacienteRepository.buscar(t).stream().map(PacienteResumenResponse::de).toList();
    }

    @Transactional
    public PacienteResponse corregir(String curpActual, CorreccionPacienteRequest req) {
        Paciente paciente = buscar(curpActual, true);
        Usuario usuario = paciente.getIdUsuario();
        if (req.nombre() != null) {
            usuario.setNombre(req.nombre().trim());
        }
        if (req.apePat() != null) {
            usuario.setApePat(req.apePat().trim());
        }
        if (req.apeMat() != null) {
            usuario.setApeMat(req.apeMat().trim());
        }
        if (req.fNac() != null) {
            paciente.setFNac(req.fNac());
        }
        pacienteRepository.flush();

        String curp = paciente.getCurp();
        if (req.curp() != null) {
            String nueva = req.curp().trim().toUpperCase(Locale.ROOT);
            if (!nueva.equals(curp)) {
                if (pacienteRepository.existsById(nueva)) {
                    throw new RecursoDuplicadoException("Ya existe un paciente con la CURP " + nueva);
                }
                if (empleadoRepository.existsByCurpEmplIgnoreCaseAndActivoTrue(nueva)) {
                    throw new OperacionNoPermitidaException("La CURP " + nueva
                            + " es de un empleado; un empleado no puede ser paciente");
                }
                pacienteRepository.cambiarCurp(curp, nueva);
                // La llave primaria cambió por fuera de JPA: se descarta lo que había en memoria
                entityManager.clear();
                curp = nueva;
            }
        }
        return pacienteService.consultar(curp);
    }

    @Transactional
    public PacienteResponse darDeBaja(String curpPaciente, Integer idMotivoBaja) {
        Paciente paciente = buscar(curpPaciente, false);
        MotivoBaja motivo = motivoBajaRepository.findById(idMotivoBaja)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el motivo de baja " + idMotivoBaja));
        if (!MOTIVOS_ADMINISTRACION.contains(motivo.getMotivo())) {
            throw new OperacionNoPermitidaException(
                    "La administración da de baja por situación legal o fallecimiento; '" + motivo.getMotivo()
                            + "' lo registra el sistema o el paciente");
        }
        paciente.setFBaja(LocalDate.now());
        paciente.setIdMotivoBaja(motivo);
        pacienteRepository.flush();
        // El trigger canceló sus citas pendientes por fuera de JPA
        entityManager.clear();
        return pacienteService.consultar(paciente.getCurp());
    }

    private Paciente buscar(String curp, boolean permitirBaja) {
        String c = curp.trim().toUpperCase(Locale.ROOT);
        Paciente paciente = pacienteRepository.findById(c)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el paciente con CURP " + c));
        if (!permitirBaja && paciente.getFBaja() != null) {
            throw new OperacionNoPermitidaException("El paciente con CURP " + c + " ya está dado de baja");
        }
        return paciente;
    }
}
