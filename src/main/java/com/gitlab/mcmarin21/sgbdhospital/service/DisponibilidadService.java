package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EspecialidadRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.DoctorDisponibleResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EspecialidadResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.HorarioDisponibleResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Flujo para agendar (Reglas de negocio 1.2.2): especialidad -> doctor -> fecha -> horario.
 * La ventana (48 h a 3 meses), el horario laboral y las vacaciones se aplican en las funciones de BD.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DisponibilidadService {

    private static final int MESES_MAXIMOS = 3;

    private final EspecialidadRepository especialidadRepository;
    private final DoctorRepository doctorRepository;

    /** Especialidades con su costo. */
    public List<EspecialidadResponse> especialidades() {
        return especialidadRepository.findAllByOrderByNombreAsc().stream()
                .map(e -> new EspecialidadResponse(e.getId(), e.getNombre(), e.getPrecio()))
                .toList();
    }

    /** Doctores de la especialidad con al menos un horario libre en los próximos 3 meses. */
    public List<DoctorDisponibleResponse> doctores(Integer idEspecialidad) {
        if (!especialidadRepository.existsById(idEspecialidad)) {
            throw new RecursoNoEncontradoException("No existe la especialidad " + idEspecialidad);
        }
        LocalDate hoy = LocalDate.now();
        return doctorRepository.findDisponibles(idEspecialidad, hoy, hoy.plusMonths(MESES_MAXIMOS)).stream()
                .map(d -> new DoctorDisponibleResponse(d.getCedulaProfesional(), d.getNombreCompleto(),
                        d.getIdEspecialidad(), d.getEspecialidad(), d.getPrecio(), d.getPiso(), d.getConsultorio()))
                .toList();
    }

    /** Fechas (próximos 3 meses) en las que el doctor tiene al menos un horario libre. */
    public List<LocalDate> fechas(String cedulaProfesional) {
        String cedula = doctorExistente(cedulaProfesional);
        return doctorRepository.findFechasDisponibles(cedula);
    }

    /** Horarios libres del doctor en una fecha. */
    public List<HorarioDisponibleResponse> horarios(String cedulaProfesional, LocalDate fecha) {
        String cedula = doctorExistente(cedulaProfesional);
        return doctorRepository.findHorariosDisponibles(cedula, fecha, fecha).stream()
                .map(h -> new HorarioDisponibleResponse(h.getInicio(), h.getFin()))
                .toList();
    }

    private String doctorExistente(String cedulaProfesional) {
        String cedula = cedulaProfesional.trim();
        if (!doctorRepository.existsById(cedula)) {
            throw new RecursoNoEncontradoException("No existe el doctor con cédula " + cedula);
        }
        return cedula;
    }
}
