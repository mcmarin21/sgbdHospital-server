package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CancelacionCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CitaService {

    // Anticipación para agendar: mínimo 48 h, máximo 3 meses.
    private static final Duration ANTICIPACION_MINIMA = Duration.ofHours(48);
    private static final int MESES_MAXIMOS = 3;
    private static final int MAYORIA_DE_EDAD = 18;

    // Plazo para pagar: 1 h si la cita es dentro de 72 h o menos, 8 h en otro caso.
    private static final Duration ANTICIPACION_PAGO_CORTO = Duration.ofHours(72);
    private static final Duration PLAZO_PAGO_CORTO = Duration.ofHours(1);
    private static final Duration PLAZO_PAGO_NORMAL = Duration.ofHours(8);

    // Política de cancelación de citas pagadas.
    private static final Duration REEMBOLSO_TOTAL = Duration.ofHours(48);
    private static final Duration REEMBOLSO_PARCIAL = Duration.ofHours(24);
    private static final BigDecimal PORCENTAJE_PARCIAL = new BigDecimal("0.50");

    private final CitaRepository citaRepository;
    private final DoctorRepository doctorRepository;
    private final PacienteRepository pacienteRepository;
    private final EstadoCitaRepository estadoCitaRepository;
    private final LineaPagoRepository lineaPagoRepository;

    @Transactional
    public CitaResponse registrar(RegistroCitaRequest req) {
        String cedula = req.cedulaProfesional().trim();
        String curp = req.curp().trim().toUpperCase(Locale.ROOT);
        LocalDateTime inicio = req.fecha().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        // Validaciones de fecha con mensaje específico (la función en BD las vuelve a aplicar).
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
        if (tieneActualizacionPendiente(paciente)) {
            throw new OperacionNoPermitidaException(
                    "Ya eres mayor de edad: actualiza tus datos de contacto antes de agendar citas");
        }

        // Horario laboral, vacaciones, anticipación y citas no canceladas: dbo.f_doctor_disponible_horario.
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
        cita = citaRepository.save(cita);

        LineaPago linea = new LineaPago();
        linea.setIdCita(cita);
        linea.setImporte(doctor.getIdEspecialidad().getPrecio());
        linea.setEstado(EstadoPago.POR_PAGAR.codigo());
        linea.setFExpedicion(Timestamp.valueOf(ahora));
        linea.setFVencimiento(Timestamp.valueOf(ahora.plus(plazoPago(ahora, inicio))));
        linea = lineaPagoRepository.save(linea);

        return toResponse(cita, linea);
    }

    /**
     * Cancelación por parte del paciente:
     * - Pago pendiente: cita "Cancelada sin pago" y línea "Cancelada".
     * - Pagada: cita "Cancelada por paciente" y reembolso según anticipación
     *   (>= 48 h: total, >= 24 h: 50 %, < 24 h: sin reembolso).
     * En ambos casos el horario del doctor queda libre porque las funciones de disponibilidad
     * ignoran las citas en estado "Cancelada ...".
     */
    @Transactional
    public CitaResponse cancelar(Integer idCita, CancelacionCitaRequest req) {
        String curp = req.curp().trim().toUpperCase(Locale.ROOT);
        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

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

        if (EstadosCita.PAGO_PENDIENTE.equalsIgnoreCase(estadoActual)) {
            cita.setIdEstadoCita(estadoCita(EstadosCita.CANCELADA_SIN_PAGO));
            if (linea != null) {
                linea.setEstado(EstadoPago.CANCELADA.codigo());
            }
        } else if (EstadosCita.PAGADA.equalsIgnoreCase(estadoActual)) {
            cita.setIdEstadoCita(estadoCita(EstadosCita.CANCELADA_POR_PACIENTE));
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

        return toResponse(cita, linea);
    }

    private static Duration plazoPago(LocalDateTime ahora, LocalDateTime inicioCita) {
        Duration anticipacion = Duration.between(ahora, inicioCita);
        return anticipacion.compareTo(ANTICIPACION_PAGO_CORTO) <= 0 ? PLAZO_PAGO_CORTO : PLAZO_PAGO_NORMAL;
    }

    /** null = no hay reembolso (menos de 24 h: 0 %). */
    private static BigDecimal montoReembolso(BigDecimal importe, Duration anticipacion) {
        if (anticipacion.compareTo(REEMBOLSO_TOTAL) >= 0) {
            return importe;
        }
        if (anticipacion.compareTo(REEMBOLSO_PARCIAL) >= 0) {
            return importe.multiply(PORCENTAJE_PARCIAL).setScale(2, RoundingMode.HALF_UP);
        }
        return null;
    }

    /**
     * Registrado como menor (tiene tutor) y ya cumplió 18: debe actualizar sus medios de contacto
     * (y se borra el tutor) antes de poder agendar.
     */
    private static boolean tieneActualizacionPendiente(Paciente paciente) {
        boolean tieneTutor = paciente.getTutor() != null && !paciente.getTutor().isBlank();
        return tieneTutor
                && Period.between(paciente.getFNac(), LocalDate.now()).getYears() >= MAYORIA_DE_EDAD;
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

    private static LocalDateTime toLocal(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}
