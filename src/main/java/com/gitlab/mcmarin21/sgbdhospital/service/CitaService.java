package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CitaService {

    private static final String ESTADO_INICIAL = "Pago pendiente";

    private final CitaRepository citaRepository;
    private final DoctorRepository doctorRepository;
    private final PacienteRepository pacienteRepository;
    private final EstadoCitaRepository estadoCitaRepository;

    @Transactional
    public CitaResponse registrar(RegistroCitaRequest req) {
        String cedula = req.cedulaProfesional().trim();
        String curp = req.curp().trim().toUpperCase(Locale.ROOT);

        Timestamp fecha = Timestamp.valueOf(req.fecha().truncatedTo(ChronoUnit.MINUTES));

        Doctor doctor = doctorRepository.findById(cedula)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el doctor con cédula " + cedula));

        Paciente paciente = pacienteRepository.findById(curp)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el paciente con CURP " + curp));
        if (paciente.getFBaja() != null) {
            throw new RecursoNoEncontradoException("El paciente con CURP " + curp + " está dado de baja");
        }

        if (citaRepository.doctorOcupado(cedula, fecha)) {
            throw new RecursoDuplicadoException("El doctor ya tiene una cita en ese horario");
        }
        if (citaRepository.pacienteOcupado(curp, fecha)) {
            throw new RecursoDuplicadoException("El paciente ya tiene una cita en ese horario");
        }

        EstadoCita estado = estadoCitaRepository.findByEstadoIgnoreCase(ESTADO_INICIAL)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el estado de cita '" + ESTADO_INICIAL + "'"));

        Cita cita = new Cita();
        cita.setCedulaProfesional(doctor);
        cita.setCurp(paciente);
        cita.setFecha(fecha);
        cita.setFAgendada(Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)));
        cita.setIdEstadoCita(estado);
        cita = citaRepository.save(cita);

        return toResponse(cita);
    }

    private static CitaResponse toResponse(Cita cita) {
        return new CitaResponse(
                cita.getId(),
                cita.getCedulaProfesional().getCedulaProfesional(),
                cita.getCurp().getCurp(),
                cita.getFecha().toLocalDateTime(),
                cita.getFAgendada().toLocalDateTime(),
                cita.getIdEstadoCita().getEstado()
        );
    }
}
