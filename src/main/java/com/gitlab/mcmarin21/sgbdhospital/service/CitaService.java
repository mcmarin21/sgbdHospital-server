package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Consultorio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CancelacionCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaCanceladaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaDelDiaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPendienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ComprobanteCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PagoCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import org.springframework.dao.DataIntegrityViolationException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CitaService {

    private static final Duration ANTICIPACION_MINIMA = Duration.ofHours(48);
    private static final int MESES_MAXIMOS = 3;

    private static final Duration ANTICIPACION_PAGO_CORTO = Duration.ofHours(72);
    private static final Duration PLAZO_PAGO_CORTO = Duration.ofHours(1);
    private static final Duration PLAZO_PAGO_NORMAL = Duration.ofHours(8);

    private static final Duration REEMBOLSO_TOTAL = Duration.ofHours(48);
    private static final Duration REEMBOLSO_PARCIAL = Duration.ofHours(24);
    private static final BigDecimal PORCENTAJE_PARCIAL = new BigDecimal("0.50");

    private static final Duration ATENCION_ANTICIPADA = Duration.ofMinutes(5);
    public static final Duration LIMITE_ASISTENCIA = Duration.ofMinutes(16);

    private static final Duration DURACION_CITA = Duration.ofHours(1);

    /** Se imprime en el comprobante de pago; debe coincidir con montoReembolso(). */
    public static final List<String> POLITICA_CANCELACION = List.of(
            "Cancelación con 48 horas o más de anticipación: devolución del 100% del pago",
            "Cancelación desde 24 horas y hasta menos de 48 horas de anticipación: devolución del 50% del pago",
            "Cancelación con menos de 24 horas de anticipación: sin devolución",
            "Cita cancelada por el doctor: devolución del 100% del pago",
            "Si no se presenta dentro de los 15 minutos de tolerancia, la cita se marca como 'No acudió' y no hay devolución");

    private final CitaRepository citaRepository;
    private final DoctorRepository doctorRepository;
    private final PacienteRepository pacienteRepository;
    private final EstadoCitaRepository estadoCitaRepository;
    private final LineaPagoRepository lineaPagoRepository;
    private final NotificacionService notificacionService;
    private final EntityManager entityManager;
    /** Hora actual; es un bean para que las pruebas fijen la hora (ver RelojConfig). */
    private final Clock clock;

    @Transactional
    public CitaResponse registrar(RegistroCitaRequest req) {
        String cedula = req.cedulaProfesional().trim();
        String curp = req.curp().trim().toUpperCase(Locale.ROOT);
        LocalDateTime inicio = req.fecha().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        if (inicio.getMinute() != 0) {
            throw new OperacionNoPermitidaException("Las citas son en horas cerradas (ej. 8:00, 9:00)");
        }
        if (Duration.between(ahora, inicio).compareTo(ANTICIPACION_MINIMA) < 0) {
            throw new OperacionNoPermitidaException("Las citas se agendan con al menos 48 horas de anticipación");
        }
        if (inicio.isAfter(ahora.plusMonths(MESES_MAXIMOS))) {
            throw new OperacionNoPermitidaException("Las citas se agendan con máximo 3 meses de anticipación");
        }

        Doctor doctor = doctorRepository.findById(cedula)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el doctor con cédula " + cedula));

        Paciente paciente = pacienteRepository.findById(curp)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el paciente con CURP " + curp));
        if (paciente.getFBaja() != null) {
            throw new RecursoNoEncontradoException("El paciente con CURP " + curp + " está dado de baja");
        }
        if (ReglasPaciente.tieneActualizacionPendiente(paciente)) {
            throw new OperacionNoPermitidaException(
                    "Ya eres mayor de edad: actualiza tus datos de contacto antes de agendar citas");
        }

        if (!Boolean.TRUE.equals(doctorRepository.disponibleEn(cedula, inicio))) {
            throw new OperacionNoPermitidaException("El doctor no tiene disponible ese horario");
        }
        if (citaRepository.tieneCitaConDoctorEnEstados(curp, cedula, EstadosCita.PENDIENTES)) {
            throw new OperacionNoPermitidaException("Ya tienes una cita pendiente con este doctor");
        }
        if (citaRepository.pacienteOcupado(curp, Timestamp.valueOf(inicio))) {
            throw new OperacionNoPermitidaException("Ya tienes una cita en ese día y horario");
        }

        Cita cita = new Cita();
        cita.setCedulaProfesional(doctor);
        cita.setCurp(paciente);
        cita.setFecha(Timestamp.valueOf(inicio));
        cita.setFAgendada(Timestamp.valueOf(ahora));
        cita.setIdEstadoCita(estadoCita(EstadosCita.PAGO_PENDIENTE));
        try {
            cita = citaRepository.saveAndFlush(cita);
        } catch (DataIntegrityViolationException e) {
            // tr_cita_horario_unico: otra persona tomó ese horario entre la validación y el guardado
            throw new OperacionNoPermitidaException("Ese horario se acaba de ocupar; elige otro");
        }

        LineaPago linea = new LineaPago();
        linea.setIdCita(cita);
        linea.setImporte(doctor.getIdEspecialidad().getPrecio());
        linea.setEstado(EstadoPago.POR_PAGAR.codigo());
        linea.setFExpedicion(Timestamp.valueOf(ahora));
        linea.setFVencimiento(Timestamp.valueOf(ahora.plus(plazoPago(ahora, inicio))));
        linea = lineaPagoRepository.save(linea);

        notificacionService.citaAgendada(cita, linea);
        return toResponse(cita, linea);
    }


    @Transactional
    public CitaResponse cancelar(Integer idCita, CancelacionCitaRequest req) {
        String curp = req.curp().trim().toUpperCase(Locale.ROOT);
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        Cita cita = citaRepository.findById(idCita)
                .filter(c -> c.getCurp().getCurp().equalsIgnoreCase(curp))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la cita " + idCita + " para el paciente con CURP " + curp));

        LocalDateTime inicio = cita.getFecha().toLocalDateTime();
        if (!inicio.isAfter(ahora)) {
            throw new OperacionNoPermitidaException("La cita ya inició o ya pasó; no se puede cancelar");
        }

        LineaPago linea = lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(idCita).orElse(null);
        String estadoActual = cita.getIdEstadoCita().getEstado();

        EstadoCita nuevoEstado;
        if (EstadosCita.PAGO_PENDIENTE.equalsIgnoreCase(estadoActual)) {
            nuevoEstado = estadoCita(EstadosCita.CANCELADA_SIN_PAGO);
            if (linea != null) {
                linea.setEstado(EstadoPago.CANCELADA.codigo());
            }
        } else if (EstadosCita.PAGADA.equalsIgnoreCase(estadoActual)) {
            nuevoEstado = estadoCita(EstadosCita.CANCELADA_POR_PACIENTE);
            if (linea != null) {
                BigDecimal reembolso = montoReembolso(linea.getImporte(), Duration.between(ahora, inicio));
                if (reembolso != null) {
                    linea.setMontoReembolsado(reembolso);
                    linea.setEstado(EstadoPago.REEMBOLSADA.codigo());
                    linea.setFReembolso(Timestamp.valueOf(ahora));
                }
            }
        } else {
            throw new OperacionNoPermitidaException(
                    "No se puede cancelar una cita en estado '" + estadoActual + "'");
        }
        // La línea se escribe antes que la cita: el trigger de bitácora lee el reembolso ya aplicado
        lineaPagoRepository.flush();
        cita.setIdEstadoCita(nuevoEstado);

        notificacionService.citaCancelada(cita, linea);
        return toResponse(cita, linea);
    }

    /**
     * RF 1.2.2: la recepción cancela en representación del doctor. La cita debe seguir en
     * "Pago pendiente" o "Pagada" y no haber iniciado; dbo.sp_cancelar_citas_doctor la deja en
     * "Cancelada Doctor" y reembolsa el 100 % si estaba pagada.
     */
    @Transactional
    public CitaResponse cancelarPorDoctor(Integer idCita, String curpPaciente) {
        String curp = curpPaciente.trim().toUpperCase(Locale.ROOT);
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        Cita cita = citaRepository.findById(idCita)
                .filter(c -> c.getCurp().getCurp().equalsIgnoreCase(curp))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la cita " + idCita + " para el paciente con CURP " + curp));

        String estadoActual = cita.getIdEstadoCita().getEstado();
        if (!EstadosCita.PAGO_PENDIENTE.equalsIgnoreCase(estadoActual)
                && !EstadosCita.PAGADA.equalsIgnoreCase(estadoActual)) {
            throw new OperacionNoPermitidaException(
                    "No se puede cancelar una cita en estado '" + estadoActual + "'");
        }
        if (!cita.getFecha().toLocalDateTime().isAfter(ahora)) {
            throw new OperacionNoPermitidaException("La cita ya inició o ya pasó; no se puede cancelar");
        }

        List<CitaRepository.CitaCanceladaDoctor> canceladas = citaRepository.cancelarCitaPorDoctor(
                cita.getCedulaProfesional().getCedulaProfesional(), idCita);
        if (canceladas.isEmpty()) {
            throw new OperacionNoPermitidaException("La cita " + idCita + " ya no se puede cancelar");
        }
        // El procedimiento cambió la cita en la BD; se vuelve a leer para responder con su estado real
        entityManager.refresh(cita);
        canceladas.forEach(notificacionService::canceladaPorDoctor);
        return toResponse(cita, lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(idCita).orElse(null));
    }

    /**
     * RF 1.1.8.1: emergencia del doctor aprobada por la recepción (ver SolicitudService). Se cancelan como "Cancelada Doctor"
     * sus citas de hoy en "Pago pendiente" o "Pagada", con reembolso, y se avisa a cada paciente.
     */
    @Transactional
    public List<CitaCanceladaResponse> emergenciaDoctor(String cedulaProfesional) {
        String cedula = cedulaProfesional.trim();
        if (doctorRepository.findById(cedula).isEmpty()) {
            throw new RecursoNoEncontradoException("No existe el doctor con cédula " + cedula);
        }
        List<CitaRepository.CitaCanceladaDoctor> canceladas = citaRepository.cancelarCitasDelDiaPorDoctor(cedula);
        canceladas.forEach(notificacionService::canceladaPorDoctor);
        return canceladas.stream().map(CitaCanceladaResponse::de).toList();
    }

    /**
     * RF 1.2.2: el paciente registra que pagó. Solo una cita en "Pago pendiente" con su línea
     * de pago "Por pagar" y dentro del plazo; la cita y la línea pasan a pagada.
     */
    @Transactional
    public ComprobanteCitaResponse pagar(Integer idCita, PagoCitaRequest req) {
        String curp = req.curp().trim().toUpperCase(Locale.ROOT);
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        Cita cita = citaRepository.findById(idCita)
                .filter(c -> c.getCurp().getCurp().equalsIgnoreCase(curp))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la cita " + idCita + " para el paciente con CURP " + curp));

        String estadoActual = cita.getIdEstadoCita().getEstado();
        if (EstadosCita.PAGADA.equalsIgnoreCase(estadoActual)) {
            throw new OperacionNoPermitidaException("La cita " + idCita + " ya está pagada");
        }
        if (!EstadosCita.PAGO_PENDIENTE.equalsIgnoreCase(estadoActual)) {
            throw new OperacionNoPermitidaException(
                    "Solo se puede pagar una cita con pago pendiente; la cita está en estado '" + estadoActual + "'");
        }

        LineaPago linea = lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(idCita)
                .filter(l -> l.getEstado() == EstadoPago.POR_PAGAR.codigo())
                .orElseThrow(() -> new OperacionNoPermitidaException(
                        "La cita " + idCita + " no tiene una línea de pago por pagar"));
        if (!ahora.isBefore(linea.getFVencimiento().toLocalDateTime())) {
            throw new OperacionNoPermitidaException(
                    "Venció el plazo para pagar la cita (" + linea.getFVencimiento().toLocalDateTime() + ")");
        }

        linea.setEstado(EstadoPago.PAGADA.codigo());
        linea.setFPago(Timestamp.valueOf(ahora));
        cita.setIdEstadoCita(estadoCita(EstadosCita.PAGADA));

        ComprobanteCitaResponse comprobante = toComprobante(cita, linea);
        notificacionService.citaPagada(cita.getCurp().getCorreo(), comprobante);
        return comprobante;
    }

    /** Detalle de una cita para el paciente dueño; 404 si no existe o es de otro paciente (no revela cuál). */
    @Transactional(readOnly = true)
    public CitaPacienteResponse consultarDelPaciente(Integer idCita, String curpPaciente) {
        String curp = curpPaciente.trim().toUpperCase(Locale.ROOT);
        CitaRepository.CitaPaciente c = citaRepository.findDelPacientePorId(curp, idCita)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cita " + idCita));
        return new CitaPacienteResponse(
                c.getIdCita(), c.getFecha(), c.getFAgendada(), c.getEstado(),
                c.getCedulaProfesional(), c.getNombreDoctor(), c.getEspecialidad(),
                c.getPiso(), c.getConsultorio(), c.getIdLineaPago(), c.getImporte(),
                c.getEstadoPago(), c.getFVencimiento(), c.getFPago(), c.getMontoReembolsado());
    }

    /** Citas de hoy: las de un paciente, o todas si no se indica CURP (lista de la recepción). */
    @Transactional(readOnly = true)
    public List<CitaDelDiaResponse> citasDelDia(String curpPaciente) {
        LocalDate hoy = LocalDate.now(clock);
        List<CitaRepository.CitaDelDia> citas = curpPaciente == null || curpPaciente.isBlank()
                ? citaRepository.findDelDia(hoy)
                : citaRepository.findDelDiaPaciente(curpPaciente.trim().toUpperCase(Locale.ROOT), hoy);
        return citas.stream()
                .map(c -> new CitaDelDiaResponse(
                        c.getIdCita(),
                        c.getFecha(),
                        c.getEstado(),
                        c.getCurp(),
                        c.getNombrePaciente(),
                        c.getCedulaProfesional(),
                        c.getNombreDoctor(),
                        c.getEspecialidad(),
                        c.getPiso(),
                        c.getConsultorio()))
                .toList();
    }

    /** Citas del doctor en ese día que todavía debe atender: pagadas o en atención. */
    @Transactional(readOnly = true)
    public List<CitaPendienteResponse> agendaDoctor(String cedulaProfesional, LocalDate fecha) {
        Timestamp desde = Timestamp.valueOf(fecha.atStartOfDay());
        Timestamp hasta = Timestamp.valueOf(fecha.plusDays(1).atStartOfDay().minusNanos(1000));
        return citaRepository.findByCedulaProfesional_CedulaProfesionalAndFechaBetweenOrderByFechaAsc(
                        cedulaProfesional, desde, hasta).stream()
                .filter(c -> List.of(EstadosCita.PAGADA, EstadosCita.EN_ATENCION).contains(c.getIdEstadoCita().getEstado()))
                .map(c -> {
                    Usuario u = c.getCurp().getIdUsuario();
                    return new CitaPendienteResponse(c.getId(), c.getFecha().toLocalDateTime(),
                            c.getIdEstadoCita().getEstado(), c.getCurp().getCurp(),
                            String.join(" ", u.getNombre(), u.getApePat(), u.getApeMat()));
                })
                .toList();
    }

    @Transactional
    public CitaResponse iniciarAtencion(Integer idCita) {
        LocalDateTime ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        Cita cita = citaRepository.findById(idCita)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cita " + idCita));

        String estadoActual = cita.getIdEstadoCita().getEstado();
        if (!EstadosCita.PAGADA.equalsIgnoreCase(estadoActual)) {
            throw new OperacionNoPermitidaException(
                    "Solo una cita pagada puede pasar a atención; la cita está en estado '" + estadoActual + "'");
        }

        LocalDateTime inicio = cita.getFecha().toLocalDateTime();
        if (!inicio.toLocalDate().equals(ahora.toLocalDate())) {
            throw new OperacionNoPermitidaException("La cita no es de hoy");
        }
        if (ahora.isBefore(inicio.minus(ATENCION_ANTICIPADA))) {
            throw new OperacionNoPermitidaException(
                    "La cita puede pasar a atención como máximo 5 minutos antes de su hora");
        }
        if (!ahora.isBefore(inicio.plus(LIMITE_ASISTENCIA))) {
            throw new OperacionNoPermitidaException(
                    "Pasaron los 15 minutos de tolerancia; el paciente no acudió a la cita");
        }

        cita.setIdEstadoCita(estadoCita(EstadosCita.EN_ATENCION));
        return toResponse(cita, lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(idCita).orElse(null));
    }

    private static Duration plazoPago(LocalDateTime ahora, LocalDateTime inicioCita) {
        Duration anticipacion = Duration.between(ahora, inicioCita);
        return anticipacion.compareTo(ANTICIPACION_PAGO_CORTO) <= 0 ? PLAZO_PAGO_CORTO : PLAZO_PAGO_NORMAL;
    }

    private static BigDecimal montoReembolso(BigDecimal importe, Duration anticipacion) {
        if (anticipacion.compareTo(REEMBOLSO_TOTAL) >= 0) {
            return importe;
        }
        if (anticipacion.compareTo(REEMBOLSO_PARCIAL) >= 0) {
            return importe.multiply(PORCENTAJE_PARCIAL).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }

    private EstadoCita estadoCita(String nombre) {
        return estadoCitaRepository.findByEstadoIgnoreCase(nombre)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el estado de cita '" + nombre + "'"));
    }

    private static CitaResponse toResponse(Cita cita, LineaPago linea) {
        CitaResponse.PagoResponse pago = linea == null ? null : new CitaResponse.PagoResponse(
                linea.getId(),
                linea.getImporte(),
                EstadoPago.descripcionDe(linea.getEstado()),
                toLocal(linea.getFExpedicion()),
                toLocal(linea.getFVencimiento()),
                toLocal(linea.getFPago()),
                linea.getMontoReembolsado(),
                toLocal(linea.getFReembolso())
        );
        return new CitaResponse(
                cita.getId(),
                cita.getCedulaProfesional().getCedulaProfesional(),
                cita.getCurp().getCurp(),
                toLocal(cita.getFecha()),
                toLocal(cita.getFAgendada()),
                cita.getIdEstadoCita().getEstado(),
                pago
        );
    }

    private static ComprobanteCitaResponse toComprobante(Cita cita, LineaPago linea) {
        Doctor doctor = cita.getCedulaProfesional();
        Consultorio consultorio = doctor.getIdConsultorio();
        LocalDateTime inicio = cita.getFecha().toLocalDateTime();

        return new ComprobanteCitaResponse(
                cita.getId(),
                linea.getId(),
                cita.getIdEstadoCita().getEstado(),
                cita.getCurp().getCurp(),
                nombreCompleto(cita.getCurp().getIdUsuario()),
                nombreCompleto(doctor.getIdEmpleado().getIdUsuario()),
                doctor.getCedulaProfesional(),
                doctor.getIdEspecialidad().getNombre(),
                inicio.toLocalDate(),
                inicio.toLocalTime(),
                inicio.plus(DURACION_CITA).toLocalTime(),
                consultorio == null ? null : consultorio.getPiso(),
                consultorio == null ? null : consultorio.getNumero(),
                linea.getImporte(),
                toLocal(linea.getFPago()),
                POLITICA_CANCELACION
        );
    }

    private static String nombreCompleto(Usuario u) {
        return String.join(" ", u.getNombre(), u.getApePat(), u.getApeMat());
    }

    private static LocalDateTime toLocal(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}
