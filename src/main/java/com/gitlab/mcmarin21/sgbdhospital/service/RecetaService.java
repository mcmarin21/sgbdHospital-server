package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Receta;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Tratamiento;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.RecetaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TratamientoRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecetaService {

    public static final String NOMBRE_HOSPITAL = "Hospital General \"Dr. Carlos Fernando Delgado Reyes\"";

    private final CitaRepository citaRepository;
    private final RecetaRepository recetaRepository;
    private final TratamientoRepository tratamientoRepository;
    private final EstadoCitaRepository estadoCitaRepository;

    @Transactional
    public RecetaResponse emitir(Integer idCita, RecetaRequest req) {
        String cedula = req.cedulaProfesional().trim();

        Cita cita = citaRepository.findById(idCita)
                .filter(c -> c.getCedulaProfesional().getCedulaProfesional().equals(cedula))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la cita " + idCita + " asignada al doctor con cédula " + cedula));

        String estadoActual = cita.getIdEstadoCita().getEstado();
        if (!EstadosCita.EN_ATENCION.equalsIgnoreCase(estadoActual)) {
            throw new OperacionNoPermitidaException(
                    "Solo se emite receta a una cita en atención; la cita está en estado '" + estadoActual + "'");
        }
        if (recetaRepository.existsByIdCita_Id(idCita)) {
            throw new OperacionNoPermitidaException("La cita " + idCita + " ya tiene receta");
        }

        Receta receta = new Receta();
        receta.setIdCita(cita);
        receta.setPeso(req.peso());
        receta.setEstatura(req.estatura());
        receta.setDiagnostico(req.diagnostico().trim());
        receta.setObservacion(textoOpcional(req.observacion()));
        receta.setFExpedicion(Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)));
        receta = recetaRepository.save(receta);

        List<Tratamiento> tratamientos = req.tratamientos().stream()
                .map(t -> {
                    Tratamiento tratamiento = new Tratamiento();
                    tratamiento.setMedicamento(t.medicamento().trim());
                    tratamiento.setDosis(t.dosis().trim());
                    tratamiento.setDuracion(t.duracion().trim());
                    tratamiento.setObservacion(textoOpcional(t.observacion()));
                    return tratamiento;
                })
                .toList();
        for (Tratamiento t : tratamientos) {
            t.setIdReceta(receta);
        }
        tratamientos = tratamientoRepository.saveAll(tratamientos);

        cita.setIdEstadoCita(estadoCita(EstadosCita.ATENDIDA));

        return toResponse(receta, tratamientos);
    }

    @Transactional(readOnly = true)
    public RecetaResponse consultar(Integer idCita, String cedulaProfesional) {
        String cedula = cedulaProfesional.trim();

        Cita cita = citaRepository.findById(idCita)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cita " + idCita));
        boolean loHaAtendido = citaRepository.tieneCitaConDoctorEnEstados(
                cita.getCurp().getCurp(), cedula, List.of(EstadosCita.EN_ATENCION, EstadosCita.ATENDIDA));
        if (!loHaAtendido) {
            throw new OperacionNoPermitidaException(
                    "Solo los doctores que han atendido o atienden al paciente pueden consultar sus recetas");
        }

        RecetaRepository.RecetaImpresion r = recetaRepository.findImpresionPorCita(idCita)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cita " + idCita + " no tiene receta"));

        return new RecetaResponse(
                r.getFolio(),
                r.getIdCita(),
                NOMBRE_HOSPITAL,
                r.getNombrePaciente(),
                r.getEdadPaciente(),
                r.getPeso(),
                r.getEstatura(),
                r.getNombreDoctor(),
                r.getCedulaProfesional(),
                r.getFechaConsulta(),
                r.getFechaExpedicion(),
                r.getDiagnostico(),
                r.getObservacion(),
                tratamientoRepository.findByIdReceta_IdOrderByIdAsc(r.getFolio()).stream()
                        .map(t -> new RecetaResponse.TratamientoResponse(
                                t.getMedicamento(), t.getDosis(), t.getDuracion(), t.getObservacion()))
                        .toList()
        );
    }

    private EstadoCita estadoCita(String nombre) {
        return estadoCitaRepository.findByEstadoIgnoreCase(nombre)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el estado de cita '" + nombre + "'"));
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static RecetaResponse toResponse(Receta receta, List<Tratamiento> tratamientos) {
        Cita cita = receta.getIdCita();
        LocalDateTime fechaConsulta = cita.getFecha().toLocalDateTime();
        Usuario paciente = cita.getCurp().getIdUsuario();
        Usuario doctor = cita.getCedulaProfesional().getIdEmpleado().getIdUsuario();

        return new RecetaResponse(
                receta.getId(),
                cita.getId(),
                NOMBRE_HOSPITAL,
                nombreCompleto(paciente),
                Period.between(cita.getCurp().getFNac(), fechaConsulta.toLocalDate()).getYears(),
                receta.getPeso(),
                receta.getEstatura(),
                nombreCompleto(doctor),
                cita.getCedulaProfesional().getCedulaProfesional(),
                fechaConsulta,
                receta.getFExpedicion().toLocalDateTime(),
                receta.getDiagnostico(),
                receta.getObservacion(),
                tratamientos.stream()
                        .map(t -> new RecetaResponse.TratamientoResponse(
                                t.getMedicamento(), t.getDosis(), t.getDuracion(), t.getObservacion()))
                        .toList()
        );
    }

    private static String nombreCompleto(Usuario u) {
        return String.join(" ", u.getNombre(), u.getApePat(), u.getApeMat());
    }
}
