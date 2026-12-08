package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Empleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolCambioDatos;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolDiasInhabile;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolEmergencia;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEmpleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.ConsultorioRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EspecialidadRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.RecepcionistaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.SolCambioDatosRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.SolDiasInhabileRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.SolEmergenciaRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaCanceladaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmergenciaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SolicitudCambioRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoAccionResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ResolucionCambioResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SolicitudCambioResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacacionesRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacacionesResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Solicitudes de los empleados (RF 1.2.8):
 * - cambios de datos sensibles (doctor o recepcionista pide, la administración resuelve);
 * - periodo vacacional (doctor pide, la administración resuelve);
 * - emergencia (doctor notifica, la recepción resuelve y al aprobar se cancelan sus citas de hoy).
 */
@Service
@RequiredArgsConstructor
public class SolicitudService {

    static final char PENDIENTE = 'P';
    static final char APROBADA = 'A';
    static final char RECHAZADA = 'R';

    private static final int MESES_MIN_VACACIONES = 1;
    private static final int MESES_MAX_VACACIONES = 5;

    private final SolCambioDatosRepository solCambioDatosRepository;
    private final SolDiasInhabileRepository solDiasInhabileRepository;
    private final SolEmergenciaRepository solEmergenciaRepository;
    private final EmpleadoRepository empleadoRepository;
    private final DoctorRepository doctorRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final EspecialidadRepository especialidadRepository;
    private final ConsultorioRepository consultorioRepository;
    private final CitaRepository citaRepository;
    private final EmpleadoAdminService empleadoAdminService;
    private final CitaService citaService;
    private final EntityManager entityManager;

    // ---------- Cambios de datos sensibles ----------

    @Transactional
    public List<SolicitudCambioResponse> solicitarCambio(Integer idEmpleado, SolicitudCambioRequest req) {
        Empleado empleado = empleadoActivo(idEmpleado);
        boolean esDoctor = empleado.getTipoEmpleado() == TipoEmpleado.DOCTOR;
        boolean esRecepcion = empleado.getTipoEmpleado() == TipoEmpleado.RECEPCIONISTA;
        if (!esDoctor && !esRecepcion) {
            throw new AccesoDenegadoException("Solo doctores y recepcionistas solicitan cambios de datos");
        }

        Map<String, String> cambios = new LinkedHashMap<>();
        poner(cambios, "nombre", req.nombre());
        poner(cambios, "ape_pat", req.apePat());
        poner(cambios, "ape_mat", req.apeMat());
        if (req.curp() != null) {
            String curp = EmpleadoAdminService.curp(req.curp());
            empleadoAdminService.exigirCurpLibre(curp);
            cambios.put("curp", curp);
        }
        if (req.fNac() != null) {
            cambios.put("f_nac", req.fNac().toString());
        }
        if (req.cedulaProfesional() != null || req.idEspecialidad() != null || req.idConsultorio() != null) {
            if (!esDoctor) {
                throw new OperacionNoPermitidaException("Cédula, especialidad y consultorio solo aplican a doctores");
            }
            if (req.cedulaProfesional() != null) {
                exigirCedulaLibre(req.cedulaProfesional().trim());
                cambios.put("cedula", req.cedulaProfesional().trim());
            }
            if (req.idEspecialidad() != null) {
                especialidadRepository.findById(req.idEspecialidad()).orElseThrow(
                        () -> new RecursoNoEncontradoException("No existe la especialidad " + req.idEspecialidad()));
                cambios.put("especialidad", req.idEspecialidad().toString());
            }
            if (req.idConsultorio() != null) {
                consultorioRepository.findById(req.idConsultorio()).orElseThrow(
                        () -> new RecursoNoEncontradoException("No existe el consultorio " + req.idConsultorio()));
                cambios.put("consultorio", req.idConsultorio().toString());
            }
        }
        if (req.ventanilla() != null) {
            if (!esRecepcion) {
                throw new OperacionNoPermitidaException("La ventanilla solo aplica a recepcionistas");
            }
            cambios.put("ventanilla", req.ventanilla().toString());
        }
        if (req.turno() != null) {
            String actual = empleadoRepository.turnoDe(idEmpleado);
            if (String.valueOf(req.turno().codigo()).equals(actual)) {
                throw new OperacionNoPermitidaException(
                        "Ya estás en el turno " + EmpleadoAdminService.nombre(req.turno()));
            }
            cambios.put("turno", String.valueOf(req.turno().codigo()));
        }
        if (cambios.isEmpty()) {
            throw new OperacionNoPermitidaException("Indica al menos un dato a cambiar");
        }

        LocalDateTime ahora = ahora();
        List<SolCambioDatos> nuevas = new ArrayList<>();
        cambios.forEach((campo, valor) -> {
            if (solCambioDatosRepository.existsByIdEmpleado_IdAndCampoAndEstado(idEmpleado, campo, PENDIENTE)) {
                throw new OperacionNoPermitidaException("Ya tienes una solicitud pendiente para cambiar " + campo);
            }
            SolCambioDatos s = new SolCambioDatos();
            s.setIdEmpleado(empleado);
            s.setCampo(campo);
            s.setValorNuevo(valor);
            s.setEstado(PENDIENTE);
            s.setFSolicitud(ahora);
            nuevas.add(s);
        });
        return solCambioDatosRepository.saveAll(nuevas).stream().map(SolicitudService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitudCambioResponse> cambiosDe(Integer idEmpleado) {
        return solCambioDatosRepository.delEmpleado(idEmpleado).stream()
                .map(SolicitudService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitudCambioResponse> cambios(boolean soloPendientes) {
        return (soloPendientes
                ? solCambioDatosRepository.pendientes(PENDIENTE)
                : solCambioDatosRepository.todas()).stream()
                .map(SolicitudService::toResponse).toList();
    }

    /** Al aprobar se vuelven a revisar los conflictos (pudieron cambiar desde que se pidió). */
    @Transactional
    public ResolucionCambioResponse resolverCambio(Integer idSolicitud, boolean aprobar, Integer idAdministrador) {
        SolCambioDatos s = solCambioDatosRepository.findById(idSolicitud)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud " + idSolicitud));
        exigirPendiente(s.getEstado());
        Integer idEmpleado = s.getIdEmpleado().getId();

        if (!aprobar) {
            s.setEstado(RECHAZADA);
            s.setIdResolvio(empleadoRepository.getReferenceById(idAdministrador));
            s.setFResolucion(ahora());
            return new ResolucionCambioResponse(toResponse(s), List.of());
        }

        empleadoActivo(idEmpleado);
        if ("turno".equals(s.getCampo())) {
            // Mismo cambio que hace la administración directamente: revisa consultorio o ventanilla y cancela
            // las citas del doctor fuera del nuevo turno.
            EmpleadoAccionResponse r = empleadoAdminService.cambiarTurno(
                    idEmpleado, Turno.deCodigo(s.getValorNuevo().charAt(0)));
            s.setEstado(APROBADA);
            s.setIdResolvio(empleadoRepository.getReferenceById(idAdministrador));
            s.setFResolucion(ahora());
            return new ResolucionCambioResponse(toResponse(s), r.citasCanceladas());
        }
        Turno turno = empleadoAdminService.turnoDe(idEmpleado);
        switch (s.getCampo()) {
            case "curp" -> empleadoAdminService.exigirCurpLibre(s.getValorNuevo());
            case "cedula" -> exigirCedulaLibre(s.getValorNuevo());
            case "consultorio" -> {
                if (turno != null) {
                    empleadoAdminService.exigirConsultorioLibre(Integer.valueOf(s.getValorNuevo()), turno, idEmpleado);
                }
            }
            case "ventanilla" -> {
                if (turno != null) {
                    empleadoAdminService.exigirVentanillaLibre(Integer.valueOf(s.getValorNuevo()), turno, idEmpleado);
                }
            }
            case "especialidad" -> {
                Doctor doctor = doctorDe(idEmpleado);
                if (citaRepository.existsByCedulaProfesional_CedulaProfesionalAndIdEstadoCita_EstadoIn(
                        doctor.getCedulaProfesional(), EstadosCita.PENDIENTES)) {
                    throw new OperacionNoPermitidaException(
                            "El doctor tiene citas pendientes; no se puede cambiar su especialidad hasta que terminen");
                }
            }
            default -> {
            }
        }
        solCambioDatosRepository.aplicar(idSolicitud, idAdministrador);
        // El procedimiento cambió la BD por fuera de JPA: se vuelve a leer la solicitud
        entityManager.refresh(s);
        return new ResolucionCambioResponse(toResponse(s), List.of());
    }

    // ---------- Vacaciones ----------

    @Transactional
    public VacacionesResponse solicitarVacaciones(Integer idEmpleado, VacacionesRequest req) {
        Empleado empleado = empleadoActivo(idEmpleado);
        Doctor doctor = doctorDe(idEmpleado);
        LocalDate hoy = LocalDate.now();
        if (req.fFin().isBefore(req.fInicio())) {
            throw new OperacionNoPermitidaException("La fecha de fin no puede ser anterior a la de inicio");
        }
        if (req.fInicio().isBefore(hoy.plusMonths(MESES_MIN_VACACIONES))
                || req.fInicio().isAfter(hoy.plusMonths(MESES_MAX_VACACIONES))) {
            throw new OperacionNoPermitidaException(
                    "Las vacaciones se piden con mínimo 1 mes y máximo 5 meses de anticipación");
        }
        if (solDiasInhabileRepository.seTraslapa(idEmpleado, req.fInicio(), req.fFin())) {
            throw new OperacionNoPermitidaException("Ya tienes una solicitud pendiente o aprobada en esas fechas");
        }
        exigirSinCitas(doctor, req.fInicio(), req.fFin());

        SolDiasInhabile s = new SolDiasInhabile();
        s.setIdEmpleado(empleado);
        s.setEstado(PENDIENTE);
        s.setFInicio(req.fInicio());
        s.setFFin(req.fFin());
        return toResponse(solDiasInhabileRepository.save(s));
    }

    @Transactional(readOnly = true)
    public List<VacacionesResponse> vacacionesDe(Integer idEmpleado) {
        return solDiasInhabileRepository.delEmpleado(idEmpleado).stream()
                .map(SolicitudService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<VacacionesResponse> vacaciones(boolean soloPendientes) {
        return (soloPendientes
                ? solDiasInhabileRepository.pendientes(PENDIENTE)
                : solDiasInhabileRepository.todas()).stream()
                .map(SolicitudService::toResponse).toList();
    }

    /** Mientras estaba pendiente pudieron agendarse citas en el periodo: al aprobar se vuelve a revisar. */
    @Transactional
    public VacacionesResponse resolverVacaciones(Integer idSolicitud, boolean aprobar) {
        SolDiasInhabile s = solDiasInhabileRepository.findById(idSolicitud)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud " + idSolicitud));
        exigirPendiente(s.getEstado());
        if (aprobar) {
            Integer idEmpleado = s.getIdEmpleado().getId();
            empleadoActivo(idEmpleado);
            if (s.getFInicio().isBefore(LocalDate.now())) {
                throw new OperacionNoPermitidaException("El periodo ya empezó; la solicitud solo puede rechazarse");
            }
            doctorRepository.findByIdEmpleado_Id(idEmpleado)
                    .ifPresent(d -> exigirSinCitas(d, s.getFInicio(), s.getFFin()));
        }
        s.setEstado(aprobar ? APROBADA : RECHAZADA);
        return toResponse(s);
    }

    // ---------- Emergencias ----------

    @Transactional
    public EmergenciaResponse notificarEmergencia(Integer idEmpleado, String motivo) {
        Empleado empleado = empleadoActivo(idEmpleado);
        doctorDe(idEmpleado);
        LocalDate hoy = LocalDate.now();
        if (solEmergenciaRepository.existsByIdEmpleado_IdAndFechaAndEstadoIn(
                idEmpleado, hoy, List.of(PENDIENTE, APROBADA))) {
            throw new OperacionNoPermitidaException("Ya notificaste una emergencia hoy");
        }
        SolEmergencia s = new SolEmergencia();
        s.setIdEmpleado(empleado);
        s.setFecha(hoy);
        s.setMotivo(motivo.trim());
        s.setEstado(PENDIENTE);
        s.setFSolicitud(ahora());
        return toResponse(solEmergenciaRepository.save(s), null);
    }

    @Transactional(readOnly = true)
    public List<EmergenciaResponse> emergenciasDe(Integer idEmpleado) {
        return solEmergenciaRepository.delEmpleado(idEmpleado).stream()
                .map(s -> toResponse(s, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<EmergenciaResponse> emergencias(boolean soloPendientes) {
        return (soloPendientes
                ? solEmergenciaRepository.pendientes(PENDIENTE)
                : solEmergenciaRepository.todas()).stream()
                .map(s -> toResponse(s, null)).toList();
    }

    /** Al aprobar se cancelan como "Cancelada Doctor" las citas pendientes de hoy del doctor. */
    @Transactional
    public EmergenciaResponse resolverEmergencia(Integer idSolicitud, boolean aprobar, Integer idRecepcionista) {
        SolEmergencia s = solEmergenciaRepository.findById(idSolicitud)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud " + idSolicitud));
        exigirPendiente(s.getEstado());
        if (aprobar && !s.getFecha().equals(LocalDate.now())) {
            throw new OperacionNoPermitidaException("La emergencia era del " + s.getFecha()
                    + "; ya no puede aprobarse, solo rechazarse");
        }
        s.setEstado(aprobar ? APROBADA : RECHAZADA);
        s.setIdResolvio(empleadoRepository.getReferenceById(idRecepcionista));
        s.setFResolucion(ahora());
        solEmergenciaRepository.flush();

        List<CitaCanceladaResponse> canceladas = aprobar
                ? citaService.emergenciaDoctor(doctorDe(s.getIdEmpleado().getId()).getCedulaProfesional())
                : null;
        return toResponse(s, canceladas);
    }

    // ---------- Auxiliares ----------

    private Empleado empleadoActivo(Integer idEmpleado) {
        Empleado empleado = empleadoRepository.findById(idEmpleado)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el empleado " + idEmpleado));
        if (!Boolean.TRUE.equals(empleado.getActivo())) {
            throw new OperacionNoPermitidaException("El empleado " + idEmpleado + " está dado de baja");
        }
        return empleado;
    }

    private Doctor doctorDe(Integer idEmpleado) {
        return doctorRepository.findByIdEmpleado_Id(idEmpleado)
                .orElseThrow(() -> new AccesoDenegadoException("El empleado " + idEmpleado + " no es doctor"));
    }

    private void exigirCedulaLibre(String cedula) {
        if (doctorRepository.existsById(cedula)) {
            throw new RecursoDuplicadoException("Ya existe un doctor con la cédula " + cedula);
        }
    }

    private void exigirSinCitas(Doctor doctor, LocalDate desde, LocalDate hasta) {
        if (citaRepository.doctorTieneCitasEntre(doctor.getCedulaProfesional(),
                Timestamp.valueOf(desde.atStartOfDay()), Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()),
                EstadosCita.PENDIENTES)) {
            throw new OperacionNoPermitidaException("Hay citas pendientes en ese periodo");
        }
    }

    private static void exigirPendiente(Character estado) {
        if (estado == null || estado != PENDIENTE) {
            throw new OperacionNoPermitidaException("La solicitud ya fue resuelta (" + descripcion(estado) + ")");
        }
    }

    private static void poner(Map<String, String> cambios, String campo, String valor) {
        if (valor != null && !valor.isBlank()) {
            cambios.put(campo, valor.trim());
        }
    }

    private static LocalDateTime ahora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    static String descripcion(Character estado) {
        if (estado == null) {
            return null;
        }
        return switch (estado) {
            case PENDIENTE -> "Pendiente";
            case APROBADA -> "Aprobada";
            case RECHAZADA -> "Rechazada";
            default -> String.valueOf(estado);
        };
    }

    private static String nombre(Empleado e) {
        Usuario u = e.getIdUsuario();
        return String.join(" ", u.getNombre(), u.getApePat(), u.getApeMat());
    }

    private static Integer id(Empleado e) {
        return e == null ? null : e.getId();
    }

    private static SolicitudCambioResponse toResponse(SolCambioDatos s) {
        return new SolicitudCambioResponse(s.getId(), s.getIdEmpleado().getId(), nombre(s.getIdEmpleado()),
                s.getCampo(), s.getValorNuevo(), descripcion(s.getEstado()), s.getFSolicitud(),
                id(s.getIdResolvio()), s.getFResolucion());
    }

    private static VacacionesResponse toResponse(SolDiasInhabile s) {
        return new VacacionesResponse(s.getId(), s.getIdEmpleado().getId(), nombre(s.getIdEmpleado()),
                s.getFInicio(), s.getFFin(), descripcion(s.getEstado()));
    }

    private static EmergenciaResponse toResponse(SolEmergencia s, List<CitaCanceladaResponse> canceladas) {
        return new EmergenciaResponse(s.getId(), s.getIdEmpleado().getId(), nombre(s.getIdEmpleado()),
                s.getFecha(), s.getMotivo(), descripcion(s.getEstado()), s.getFSolicitud(),
                id(s.getIdResolvio()), s.getFResolucion(), canceladas);
    }
}
