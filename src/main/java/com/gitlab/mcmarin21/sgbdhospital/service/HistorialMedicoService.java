package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.HistorialMedico;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.HistorialMedicoRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionHistorialRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.HistorialMedicoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Historial médico del paciente (RF 1.1.11 y 1.2.11). Lo crea la BD en la primera consulta;
 * solo lo ven los doctores que atienden o atendieron al paciente, y solo lo edita el doctor
 * que lo tiene en consulta (cita "En atención").
 */
@Service
@RequiredArgsConstructor
public class HistorialMedicoService {

    private final HistorialMedicoRepository historialMedicoRepository;
    private final CitaRepository citaRepository;
    private final PacienteService pacienteService;

    @Transactional(readOnly = true)
    public HistorialMedicoResponse consultar(Sesion sesion, String curpPaciente) {
        String curp = normalizar(curpPaciente);
        if (!Boolean.TRUE.equals(historialMedicoRepository.doctorAtiendePaciente(sesion.cedulaProfesional(), curp))) {
            throw new AccesoDenegadoException(
                    "Solo los doctores que atienden o atendieron al paciente pueden ver su historial médico");
        }
        return respuesta(curp, pacienteService.consultar(curp));
    }

    @Transactional
    public HistorialMedicoResponse actualizar(Sesion sesion, String curpPaciente, ActualizacionHistorialRequest req) {
        String curp = normalizar(curpPaciente);
        if (!citaRepository.existsByCedulaProfesional_CedulaProfesionalAndCurp_CurpAndIdEstadoCita_Estado(
                sesion.cedulaProfesional(), curp, EstadosCita.EN_ATENCION)) {
            throw new AccesoDenegadoException(
                    "Solo el doctor que tiene al paciente en consulta (cita en atención) puede actualizar su historial");
        }
        HistorialMedico historial = historialMedicoRepository.findByCurp(curp)
                .orElseThrow(() -> new RecursoNoEncontradoException("El paciente " + curp + " no tiene historial médico"));

        boolean cambio = false;
        if (req.padecimientosPrevios() != null) {
            String texto = req.padecimientosPrevios().trim();
            historial.setPadecimientosPrevios(texto.isEmpty() ? null : texto);
            cambio = true;
        }
        if (req.peso() != null) {
            historial.setPeso(req.peso());
            cambio = true;
        }
        if (req.estatura() != null) {
            historial.setEstatura(req.estatura());
            cambio = true;
        }

        // Se guardan en el perfil del paciente para que historial y perfil no se desincronicen
        PacienteResponse paciente;
        if (req.tipoSangre() != null || req.alergias() != null || req.enfermedadesCronicas() != null) {
            paciente = pacienteService.actualizar(curp, new ActualizacionPacienteRequest(
                    null, null, req.tipoSangre(), null, req.alergias(), req.enfermedadesCronicas()));
            cambio = true;
        } else {
            paciente = pacienteService.consultar(curp);
        }

        if (cambio) {
            historial.setFActualizacion(Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)));
            historialMedicoRepository.flush();
        }
        return respuesta(curp, paciente);
    }

    private HistorialMedicoResponse respuesta(String curp, PacienteResponse paciente) {
        HistorialMedicoRepository.Historial h = historialMedicoRepository.findHistorial(curp)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El paciente " + curp + " todavía no tiene historial médico; se crea en su primera consulta"));
        return new HistorialMedicoResponse(h.getIdHistorial(), h.getCurp(), h.getNombrePaciente(), h.getFNac(),
                h.getEdad(), h.getTipoSangre(), paciente.alergias(), paciente.enfermedadesCronicas(),
                h.getPadecimientosPrevios(), h.getPeso(), h.getEstatura(),
                h.getFCreacion(), h.getFActualizacion());
    }

    private static String normalizar(String curp) {
        return curp.trim().toUpperCase(Locale.ROOT);
    }
}
