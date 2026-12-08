package com.gitlab.mcmarin21.sgbdhospital.service.notificacion;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Consultorio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Estudio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Venta;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ComprobanteCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.EstadoPago;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Arma los avisos que las reglas de negocio piden mandar por correo y los entrega al
 * {@link CanalNotificacion}. Si hay una transacción abierta, el aviso sale solo cuando
 * se confirma (commit): si la operación falla, no se avisa nada.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacionService {

    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy, HH:mm", Locale.forLanguageTag("es-MX"));
    private static final DateTimeFormatter DIA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"));
    private static final int FALTAS_PARA_BAJA = 5;

    private final CanalNotificacion canal;

    @Value("${hospital.pagos.cuenta-bancaria:Por configurar (hospital.pagos.cuenta-bancaria)}")
    private String cuentaBancaria;

    // ---------- Citas ----------

    /** RF 1.2.2: al agendar se envía folio de la línea de pago, importe, cuenta, detalles y plazo. */
    public void citaAgendada(Cita cita, LineaPago linea) {
        enviar(cita.getCurp().getCorreo(), "comprobante-pago", Map.of(
                "consultorio", cita.getCedulaProfesional().getIdConsultorio().getNumero(),
                "piso", cita.getCedulaProfesional().getIdConsultorio().getPiso(),
                "fecha", cita.getFecha().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                "horario", cita.getFecha().toInstant().atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                "idCita",cita.getId(),
                "montoPago", linea.getImporte(),
                "nombreDoctor", nombre(cita.getCedulaProfesional().getIdEmpleado().getIdUsuario()),
                "nombrePaciente", nombre(cita.getCurp().getIdUsuario()),
                "fLimite", linea.getFVencimiento().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                "hLimite", linea.getFVencimiento().toInstant().atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
        ));
//        enviar(cita.getCurp().getCorreo(),
//                "Cita " + cita.getId() + " agendada: realiza tu pago",
//                "Hola " + nombre(cita.getCurp().getIdUsuario()) + ",\n\n"
//                        + "Tu cita quedó agendada y está pendiente de pago.\n\n"
//                        + detalleCita(cita)
//                        + "\nFolio de la línea de pago: " + linea.getId()
//                        + "\nImporte por pagar: $" + dinero(linea.getImporte())
//                        + "\nCuenta para el pago: " + cuentaBancaria
//                        + "\nTienes hasta el " + fecha(linea.getFVencimiento().toLocalDateTime())
//                        + " para pagar; después la cita se cancela por falta de pago.\n");
    }

    /** RF 1.2.2: al registrar el pago se envía el comprobante de la cita. */
    public void citaPagada(String correo, ComprobanteCitaResponse c) {
        enviar(correo, "cita-pagada", variables(
                "nombrePaciente", c.paciente(),
                "folio", c.folio(),
                "fecha", dia(c.fecha()),
                "horario", c.horaInicio() + " a " + c.horaFin(),
                "nombreDoctor", c.doctor(),
                "especialidad", c.especialidad(),
                "piso", c.piso(),
                "consultorio", c.consultorio(),
                "importe", dinero(c.importe())));
    }

    public void citaCancelada(Cita cita, LineaPago linea) {
        String reembolso;
        BigDecimal cantReembolso = new BigDecimal(0);
        if (linea != null && linea.getEstado() == EstadoPago.REEMBOLSADA.codigo()) {
            reembolso = "Politica de cancelacion.";
            cantReembolso = linea.getMontoReembolsado();
        } else if (linea != null && linea.getEstado() == EstadoPago.PAGADA.codigo()) {
            reembolso = "Por cancelar con menos de 24 horas de anticipación no hay devolución.";
        } else {
            reembolso = "La cita no estaba pagada; no cuenta como cita no pagada.";
        }

        enviar(cita.getCurp().getCorreo(), "cancelacion-de-cita", Map.of(
                "citaId", cita.getId(),
                "nombre", nombre(cita.getCurp().getIdUsuario()),
                "motivoReembolso", reembolso,
                "montoReembolsado", new BigDecimal(dinero(cantReembolso))
        ));
//        enviar(cita.getCurp().getCorreo(),
//                "Cita " + cita.getId() + " cancelada",
//                "Hola " + nombre(cita.getCurp().getIdUsuario()) + ",\n\n"
//                        + "Tu cita fue cancelada.\n\n" + detalleCita(cita) + "\n" + reembolso + "\n");
    }

    /** RF 1.2.2: aviso de cita no pagada con las faltas acumuladas y la sanción. */
    public void pagoVencido(LineaPagoRepository.CitaVencida c) {
        long faltas = c.getFaltas();
        String sancion = Boolean.TRUE.equals(c.getDadoDeBaja())
                ? "Acumuló " + FALTAS_PARA_BAJA + " citas no pagadas, por lo que fue dado(a) de baja por la "
                        + "administración. Sus citas pendientes se cancelaron sin devolución."
                : "Al acumular " + FALTAS_PARA_BAJA + " citas canceladas por falta de pago se le dará de baja "
                        + "y sus citas pendientes se cancelarán sin devolución.";
        enviar(c.getCorreo(), "cita-no-pagada", variables(
                "nombrePaciente", c.getNombrePaciente(),
                "citaId", c.getIdCita(),
                "especialidad", c.getEspecialidad(),
                "fecha", fecha(c.getFecha()),
                "faltas", faltas,
                "faltasParaBaja", FALTAS_PARA_BAJA,
                "sancion", sancion));
    }

    /** RF 1.2.2 y 1.1.8.1: la recepción canceló en representación del doctor (o por su emergencia). */
    public void canceladaPorDoctor(CitaRepository.CitaCanceladaDoctor c) {
        String reembolso = c.getMontoReembolsado() == null
                ? "La cita no estaba pagada, así que no hay cobro."
                : "Se le devolverá el 100 % de su pago: $" + dinero(c.getMontoReembolsado()) + ".";
        enviar(c.getCorreo(), "cita-cancelada-por-doctor", variables(
                "nombrePaciente", c.getNombrePaciente(),
                "citaId", c.getIdCita(),
                "especialidad", c.getEspecialidad(),
                "fecha", fecha(c.getFecha()),
                "reembolso", reembolso));
    }

    /** RF 1.2.2: a los 16 minutos sin pasar a atención la cita queda como "No acudió". */
    public void noAcudio(CitaRepository.CitaAfectada c) {
        enviar(c.getCorreo(), "no-acudio", variables(
                "nombrePaciente", c.getNombrePaciente(),
                "citaId", c.getIdCita(),
                "especialidad", c.getEspecialidad(),
                "fecha", fecha(c.getFecha())));
    }

    // ---------- Pacientes ----------

    /** RF 1.2.1: al cumplir 18 años debe actualizar sus medios de contacto. */
    public void mayoriaDeEdad(PacienteRepository.PacienteMayorDeEdad p) {
        enviar(p.getCorreo(), "mayoria-de-edad", variables(
                "nombrePaciente", p.getNombrePaciente(),
                "tutor", p.getTutor()));
    }

    public void bajaVoluntaria(Paciente paciente) {
        enviar(paciente.getCorreo(), "baja-voluntaria", variables(
                "nombrePaciente", nombre(paciente.getIdUsuario())));
    }

    // ---------- Estudios ----------

    /**
     * RF 1.2.5.4: se avisa desde qué fecha se pueden recoger los resultados y hasta cuándo. Sin correo (persona sin
     * registro que no lo dio) la recepción le avisa por teléfono.
     */
    public void estudioListo(Estudio e) {
        if (e.getCorreo() == null || e.getCorreo().isBlank()) {
            log.info("Estudio {} listo: la persona {} no dejó correo; avisar por teléfono", e.getId(), e.getCurp());
            return;
        }
        Venta v = e.getIdVenta();
        enviar(e.getCorreo(), "resultados-estudio", variables(
                "nombre", v.getNombre() + " " + v.getApePat(),
                "estudio", e.getIdServicio().getNombre(),
                "fDisponible", dia(e.getFDisponible()),
                "fLimite", dia(e.getFLimite())));
    }

    // ---------- Utilidades ----------

    private void enviar(String para, String idTemplate, Map<String, Object> variables) {
        Runnable envio = () -> {
            try {
                canal.enviar(para, idTemplate, variables);
            } catch (RuntimeException e) {
                log.warn("No se pudo enviar el aviso a {}: {}", para, e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envio.run();
                }
            });
        } else {
            envio.run();
        }
    }

    private static String detalleCita(Cita cita) {
        Doctor doctor = cita.getCedulaProfesional();
        Consultorio consultorio = doctor.getIdConsultorio();
        return "Folio de la cita: " + cita.getId() + "\n"
                + "Fecha: " + fecha(cita.getFecha().toLocalDateTime()) + "\n"
                + "Doctor: " + nombre(doctor.getIdEmpleado().getIdUsuario())
                + " (" + doctor.getIdEspecialidad().getNombre() + ")\n"
                + (consultorio == null ? "" : "Consultorio: " + consultorio.getNumero()
                        + ", piso " + consultorio.getPiso() + "\n");
    }

    /** Variables de la plantilla de Resend en pares clave, valor; a diferencia de Map.of acepta valores nulos (van vacíos). */
    private static Map<String, Object> variables(Object... claveValor) {
        Map<String, Object> vars = new LinkedHashMap<>();
        for (int i = 0; i < claveValor.length; i += 2) {
            Object valor = claveValor[i + 1];
            vars.put((String) claveValor[i], valor == null ? "" : valor);
        }
        return vars;
    }

    private static String nombre(Usuario u) {
        return String.join(" ", u.getNombre(), u.getApePat(), u.getApeMat());
    }

    private static String dia(LocalDate f) {
        return f.format(DIA);
    }

    private static String fecha(LocalDateTime f) {
        return f.format(FECHA_HORA);
    }

    private static String dinero(BigDecimal importe) {
        return importe == null ? "0.00" : importe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
