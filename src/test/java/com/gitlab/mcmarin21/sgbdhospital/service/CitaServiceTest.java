package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CancelacionCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ComprobanteCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PagoCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reglas de negocio 1.1.2 / 1.2.2 (agendar y cancelar citas). La disponibilidad del doctor
 * (función de SQL Server) se simula; aquí se prueba la lógica del servicio.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CitaServiceTest {

    private static final String CEDULA = "10452231";
    private static final String CURP = "GOLM900515MDFNPR05";

    @Mock CitaRepository citaRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock PacienteRepository pacienteRepository;
    @Mock EstadoCitaRepository estadoCitaRepository;
    @Mock LineaPagoRepository lineaPagoRepository;
    @Mock NotificacionService notificacionService;
    @Mock EntityManager entityManager;
    /** Hora fija (hoy a mediodía): las pruebas no dependen de la hora en que se corren. */
    private static final LocalDateTime AHORA = LocalDate.now().atTime(12, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    CitaService citaService;

    private Doctor doctor;
    private Paciente paciente;

    @BeforeEach
    void datos() {
        citaService = new CitaService(citaRepository, doctorRepository, pacienteRepository, estadoCitaRepository,
                lineaPagoRepository, notificacionService, entityManager, RELOJ);
        Especialidad especialidad = new Especialidad();
        especialidad.setPrecio(new BigDecimal("200.00"));
        doctor = new Doctor();
        doctor.setCedulaProfesional(CEDULA);
        doctor.setIdEspecialidad(especialidad);

        paciente = new Paciente();
        paciente.setCurp(CURP);
        paciente.setFNac(LocalDate.of(1990, 5, 15));

        when(doctorRepository.findById(CEDULA)).thenReturn(Optional.of(doctor));
        when(pacienteRepository.findById(CURP)).thenReturn(Optional.of(paciente));
        when(doctorRepository.disponibleEn(eq(CEDULA), any())).thenReturn(true);
        when(estadoCitaRepository.findByEstadoIgnoreCase(anyString()))
                .thenAnswer(inv -> Optional.of(estado(inv.getArgument(0))));
        when(citaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(citaRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(lineaPagoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---------- Agendar ----------

    @Test
    void agendaConMasDe72HorasDa8HorasParaPagar() {
        CitaResponse r = citaService.registrar(request(horaCerrada(Duration.ofDays(5))));

        assertThat(r.estado()).isEqualTo(EstadosCita.PAGO_PENDIENTE);
        assertThat(r.pago().estado()).isEqualTo("Por pagar");
        assertThat(r.pago().importe()).isEqualByComparingTo("200");
        assertThat(Duration.between(r.pago().fExpedicion(), r.pago().fVencimiento())).isEqualTo(Duration.ofHours(8));
        verify(notificacionService).citaAgendada(any(), any());
    }

    @Test
    void agendaEntre48y72HorasDa1HoraParaPagar() {
        CitaResponse r = citaService.registrar(request(horaCerrada(Duration.ofHours(60))));

        assertThat(Duration.between(r.pago().fExpedicion(), r.pago().fVencimiento())).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void siOtraPersonaTomaElHorarioAlMismoTiempoSeRechazaSinNotificar() {
        when(citaRepository.saveAndFlush(any()))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("tr_cita_horario_unico"));

        assertThatThrownBy(() -> citaService.registrar(request(horaCerrada(Duration.ofDays(5)))))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("se acaba de ocupar");
        verify(lineaPagoRepository, never()).save(any());
        verify(notificacionService, never()).citaAgendada(any(), any());
    }

    @Test
    void rechazaMenosDe48Horas() {
        assertRechazo(request(horaCerrada(Duration.ofHours(30))), "48 horas");
    }

    @Test
    void rechazaMasDe3Meses() {
        LocalDateTime fecha = AHORA.plusMonths(3).plusDays(2).truncatedTo(ChronoUnit.HOURS);
        assertRechazo(request(fecha), "3 meses");
    }

    @Test
    void rechazaHoraNoCerrada() {
        assertRechazo(request(horaCerrada(Duration.ofDays(5)).withMinute(30)), "horas cerradas");
    }

    @Test
    void rechazaMayorDeEdadConTutorSinActualizar() {
        paciente.setTutor("María López");
        assertRechazo(request(horaCerrada(Duration.ofDays(5))), "actualiza tus datos");
    }

    @Test
    void permiteMenorDeEdadConTutor() {
        paciente.setFNac(AHORA.toLocalDate().minusYears(10));
        paciente.setTutor("María López");
        assertThat(citaService.registrar(request(horaCerrada(Duration.ofDays(5))))).isNotNull();
    }

    @Test
    void rechazaHorarioNoDisponible() {
        when(doctorRepository.disponibleEn(eq(CEDULA), any())).thenReturn(false);
        assertRechazo(request(horaCerrada(Duration.ofDays(5))), "no tiene disponible");
    }

    @Test
    void rechazaCitaPendienteConElMismoDoctor() {
        when(citaRepository.tieneCitaConDoctorEnEstados(CURP, CEDULA, EstadosCita.PENDIENTES)).thenReturn(true);
        assertRechazo(request(horaCerrada(Duration.ofDays(5))), "pendiente con este doctor");
    }

    @Test
    void rechazaOtraCitaDelPacienteALaMismaHora() {
        when(citaRepository.pacienteOcupado(eq(CURP), any())).thenReturn(true);
        assertRechazo(request(horaCerrada(Duration.ofDays(5))), "ese día y horario");
    }

    // ---------- Cancelar ----------

    @Test
    void cancelarPendienteDePagoCancelaCitaYLinea() {
        LineaPago linea = citaGuardada(EstadosCita.PAGO_PENDIENTE, Duration.ofDays(5), EstadoPago.POR_PAGAR);

        CitaResponse r = citaService.cancelar(1, new CancelacionCitaRequest(CURP));

        assertThat(r.estado()).isEqualTo(EstadosCita.CANCELADA_SIN_PAGO);
        assertThat(linea.getEstado()).isEqualTo(EstadoPago.CANCELADA.codigo());
        assertThat(linea.getMontoReembolsado()).isNull();
        verify(notificacionService).citaCancelada(any(), any());
    }

    @Test
    void cancelarPagadaCon48HorasOMasReembolsaTodo() {
        LineaPago linea = citaGuardada(EstadosCita.PAGADA, Duration.ofHours(49), EstadoPago.PAGADA);

        CitaResponse r = citaService.cancelar(1, new CancelacionCitaRequest(CURP));

        assertThat(r.estado()).isEqualTo(EstadosCita.CANCELADA_POR_PACIENTE);
        assertThat(linea.getEstado()).isEqualTo(EstadoPago.REEMBOLSADA.codigo());
        assertThat(linea.getMontoReembolsado()).isEqualByComparingTo("200");
        assertThat(linea.getFReembolso()).isNotNull();
    }

    @Test
    void cancelarPagadaEntre24y48HorasReembolsaLaMitad() {
        LineaPago linea = citaGuardada(EstadosCita.PAGADA, Duration.ofHours(30), EstadoPago.PAGADA);

        citaService.cancelar(1, new CancelacionCitaRequest(CURP));

        assertThat(linea.getEstado()).isEqualTo(EstadoPago.REEMBOLSADA.codigo());
        assertThat(linea.getMontoReembolsado()).isEqualByComparingTo("100.00");
    }

    @Test
    void cancelarPagadaConMenosDe24HorasNoReembolsa() {
        LineaPago linea = citaGuardada(EstadosCita.PAGADA, Duration.ofHours(10), EstadoPago.PAGADA);

        CitaResponse r = citaService.cancelar(1, new CancelacionCitaRequest(CURP));

        assertThat(r.estado()).isEqualTo(EstadosCita.CANCELADA_POR_PACIENTE);
        assertThat(linea.getEstado()).isEqualTo(EstadoPago.PAGADA.codigo());
        assertThat(linea.getMontoReembolsado()).isNull();
    }

    @Test
    void noCancelaCitaDeOtroPaciente() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofDays(5), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.cancelar(1, new CancelacionCitaRequest("XXXX900515MDFNPR05")))
                .hasMessageContaining("No existe la cita");
    }

    @Test
    void noCancelaCitaYaAtendida() {
        citaGuardada(EstadosCita.ATENDIDA, Duration.ofDays(5), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.cancelar(1, new CancelacionCitaRequest(CURP)))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    // ---------- Cancelada Doctor y emergencias ----------

    @Test
    void cancelarPorDoctorLlamaAlProcedimientoYAvisa() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofHours(10), EstadoPago.PAGADA);
        CitaRepository.CitaCanceladaDoctor cancelada = mock(CitaRepository.CitaCanceladaDoctor.class);
        when(citaRepository.cancelarCitaPorDoctor(CEDULA, 1)).thenReturn(List.of(cancelada));

        citaService.cancelarPorDoctor(1, CURP);

        verify(citaRepository).cancelarCitaPorDoctor(CEDULA, 1);
        verify(entityManager).refresh(any(Cita.class));
        verify(notificacionService).canceladaPorDoctor(cancelada);
    }

    @Test
    void cancelarPorDoctorRechazaCitaAtendida() {
        citaGuardada(EstadosCita.ATENDIDA, Duration.ofDays(5), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.cancelarPorDoctor(1, CURP))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(citaRepository, never()).cancelarCitaPorDoctor(anyString(), anyInt());
    }

    @Test
    void cancelarPorDoctorRechazaCitaYaIniciada() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofMinutes(-5), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.cancelarPorDoctor(1, CURP))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(citaRepository, never()).cancelarCitaPorDoctor(anyString(), anyInt());
    }

    @Test
    void emergenciaAvisaACadaPaciente() {
        CitaRepository.CitaCanceladaDoctor a = mock(CitaRepository.CitaCanceladaDoctor.class);
        CitaRepository.CitaCanceladaDoctor b = mock(CitaRepository.CitaCanceladaDoctor.class);
        when(citaRepository.cancelarCitasDelDiaPorDoctor(CEDULA)).thenReturn(List.of(a, b));

        assertThat(citaService.emergenciaDoctor(CEDULA)).hasSize(2);
        verify(notificacionService).canceladaPorDoctor(a);
        verify(notificacionService).canceladaPorDoctor(b);
    }

    @Test
    void emergenciaSinCitasNoAvisa() {
        when(citaRepository.cancelarCitasDelDiaPorDoctor(CEDULA)).thenReturn(List.of());

        assertThat(citaService.emergenciaDoctor(CEDULA)).isEmpty();
        verify(notificacionService, never()).canceladaPorDoctor(any());
    }

    @Test
    void emergenciaDeDoctorInexistente() {
        assertThatThrownBy(() -> citaService.emergenciaDoctor("99999999"))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(citaRepository, never()).cancelarCitasDelDiaPorDoctor(anyString());
    }

    // ---------- Pagar ----------

    @Test
    void pagarDentroDelPlazoMarcaCitaYLineaComoPagadas() {
        LineaPago linea = citaPorPagar(Duration.ofMinutes(30));

        ComprobanteCitaResponse r = citaService.pagar(1, new PagoCitaRequest(CURP));

        assertThat(r.estado()).isEqualTo(EstadosCita.PAGADA);
        assertThat(linea.getEstado()).isEqualTo(EstadoPago.PAGADA.codigo());
        assertThat(linea.getFPago()).isNotNull();
        assertThat(r.fPago()).isEqualTo(linea.getFPago().toLocalDateTime());
        verify(notificacionService).citaPagada(paciente.getCorreo(), r);
    }

    @Test
    void comprobanteTraeLosDatosDeLaCitaYLaPolitica() {
        LineaPago linea = citaPorPagar(Duration.ofMinutes(30));
        LocalDateTime inicio = linea.getIdCita().getFecha().toLocalDateTime();

        ComprobanteCitaResponse r = citaService.pagar(1, new PagoCitaRequest(CURP.toLowerCase()));

        assertThat(r.folio()).isEqualTo(1);
        assertThat(r.paciente()).isEqualTo("María Fernanda González López");
        assertThat(r.doctor()).isEqualTo("Alejandro Ruiz Medina");
        assertThat(r.especialidad()).isEqualTo("Medicina general");
        assertThat(r.piso()).isEqualTo(1);
        assertThat(r.consultorio()).isEqualTo(3);
        assertThat(r.fecha()).isEqualTo(inicio.toLocalDate());
        assertThat(r.horaFin()).isEqualTo(r.horaInicio().plusHours(1));
        assertThat(r.importe()).isEqualByComparingTo("200");
        assertThat(r.politicaCancelacion()).isEqualTo(CitaService.POLITICA_CANCELACION);
    }

    @Test
    void noPagaConElPlazoVencido() {
        LineaPago linea = citaPorPagar(Duration.ofMinutes(-1));

        assertThatThrownBy(() -> citaService.pagar(1, new PagoCitaRequest(CURP)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("Venció el plazo");
        assertThat(linea.getEstado()).isEqualTo(EstadoPago.POR_PAGAR.codigo());
        verify(notificacionService, never()).citaPagada(any(), any());
    }

    @Test
    void noPagaDosVeces() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofDays(5), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.pagar(1, new PagoCitaRequest(CURP)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("ya está pagada");
    }

    @Test
    void noPagaUnaCitaCancelada() {
        citaGuardada(EstadosCita.CANCELADA_SIN_PAGO, Duration.ofDays(5), EstadoPago.CANCELADA);

        assertThatThrownBy(() -> citaService.pagar(1, new PagoCitaRequest(CURP)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("Cancelada sin pago");
    }

    @Test
    void noPagaUnaLineaQueNoEstaPorPagar() {
        citaGuardada(EstadosCita.PAGO_PENDIENTE, Duration.ofDays(5), EstadoPago.VENCIDA);

        assertThatThrownBy(() -> citaService.pagar(1, new PagoCitaRequest(CURP)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("no tiene una línea de pago por pagar");
    }

    @Test
    void noPagaCitaDeOtroPaciente() {
        citaPorPagar(Duration.ofMinutes(30));

        assertThatThrownBy(() -> citaService.pagar(1, new PagoCitaRequest("XXXX900515MDFNPR05")))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    // ---------- Pasar a atención ----------

    @Test
    void pasaAAtencionHasta5MinutosAntes() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofMinutes(4), EstadoPago.PAGADA);

        CitaResponse r = citaService.iniciarAtencion(1);

        assertThat(r.estado()).isEqualTo(EstadosCita.EN_ATENCION);
    }

    @Test
    void pasaAAtencionDentroDeLaTolerancia() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofMinutes(-10), EstadoPago.PAGADA);

        assertThat(citaService.iniciarAtencion(1).estado()).isEqualTo(EstadosCita.EN_ATENCION);
    }

    @Test
    void noPasaAAtencionMasDe5MinutosAntes() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofMinutes(10), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.iniciarAtencion(1))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("5 minutos antes");
    }

    @Test
    void noPasaAAtencionDespuesDeLaTolerancia() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofMinutes(-17), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.iniciarAtencion(1))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("tolerancia");
    }

    @Test
    void noPasaAAtencionUnaCitaDeOtroDia() {
        citaGuardada(EstadosCita.PAGADA, Duration.ofDays(2), EstadoPago.PAGADA);

        assertThatThrownBy(() -> citaService.iniciarAtencion(1))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("no es de hoy");
    }

    @Test
    void noPasaAAtencionUnaCitaSinPagar() {
        citaGuardada(EstadosCita.PAGO_PENDIENTE, Duration.ofMinutes(2), EstadoPago.POR_PAGAR);

        assertThatThrownBy(() -> citaService.iniciarAtencion(1))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("Solo una cita pagada");
    }

    // ---------- Utilidades ----------

    private void assertRechazo(RegistroCitaRequest req, String mensaje) {
        assertThatThrownBy(() -> citaService.registrar(req))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining(mensaje);
        verify(citaRepository, never()).save(any());
        verify(citaRepository, never()).saveAndFlush(any());
    }

    private static RegistroCitaRequest request(LocalDateTime fecha) {
        return new RegistroCitaRequest(CEDULA, CURP, fecha);
    }

    /** Ahora + anticipación, redondeado a la siguiente hora cerrada. */
    private static LocalDateTime horaCerrada(Duration anticipacion) {
        return AHORA.plus(anticipacion).truncatedTo(ChronoUnit.HOURS).plusHours(1);
    }

    private static EstadoCita estado(String nombre) {
        EstadoCita e = new EstadoCita();
        e.setEstado(nombre);
        return e;
    }

    /** Cita en Pago pendiente a 5 días, con datos completos para el comprobante. */
    private LineaPago citaPorPagar(Duration venceEn) {
        Empleado empleado = new Empleado();
        empleado.setIdUsuario(usuario("Alejandro", "Ruiz", "Medina"));
        Consultorio consultorio = new Consultorio();
        consultorio.setPiso(1);
        consultorio.setNumero(3);
        doctor.setIdEmpleado(empleado);
        doctor.setIdConsultorio(consultorio);
        doctor.getIdEspecialidad().setNombre("Medicina general");
        paciente.setIdUsuario(usuario("María Fernanda", "González", "López"));

        LineaPago linea = citaGuardada(EstadosCita.PAGO_PENDIENTE, Duration.ofDays(5), EstadoPago.POR_PAGAR);
        linea.getIdCita().setFecha(Timestamp.valueOf(horaCerrada(Duration.ofDays(5))));
        linea.setFVencimiento(Timestamp.valueOf(AHORA.plus(venceEn)));
        return linea;
    }

    @Test
    void consultarCitaDelPacienteRegresaSusDatos() {
        CitaRepository.CitaPaciente fila = mock(CitaRepository.CitaPaciente.class);
        when(fila.getIdCita()).thenReturn(8);
        when(fila.getEstado()).thenReturn(EstadosCita.PAGADA);
        when(fila.getNombreDoctor()).thenReturn("Dr. Prueba");
        when(citaRepository.findDelPacientePorId(CURP, 8)).thenReturn(Optional.of(fila));

        var cita = citaService.consultarDelPaciente(8, CURP.toLowerCase());

        assertThat(cita.idCita()).isEqualTo(8);
        assertThat(cita.estado()).isEqualTo(EstadosCita.PAGADA);
        assertThat(cita.nombreDoctor()).isEqualTo("Dr. Prueba");
    }

    @Test
    void consultarCitaAjenaOInexistenteDa404() {
        when(citaRepository.findDelPacientePorId(anyString(), anyInt())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> citaService.consultarDelPaciente(99, CURP))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    private static CitaRepository.CitaDelDia citaDelDia(int id, String curp) {
        CitaRepository.CitaDelDia c = mock(CitaRepository.CitaDelDia.class);
        when(c.getIdCita()).thenReturn(id);
        when(c.getCurp()).thenReturn(curp);
        return c;
    }

    @Test
    void citasDelDiaSinCurpRegresaTodasLasDeHoy() {
        List<CitaRepository.CitaDelDia> todas = List.of(citaDelDia(1, CURP), citaDelDia(2, "OTRA900101HDFXXX01"));
        when(citaRepository.findDelDia(AHORA.toLocalDate())).thenReturn(todas);

        assertThat(citaService.citasDelDia(null)).extracting("idCita").containsExactly(1, 2);
        assertThat(citaService.citasDelDia("  ")).hasSize(2);
        verify(citaRepository, never()).findDelDiaPaciente(anyString(), any());
    }

    @Test
    void citasDelDiaConCurpSoloLasDelPaciente() {
        List<CitaRepository.CitaDelDia> suyas = List.of(citaDelDia(1, CURP));
        when(citaRepository.findDelDiaPaciente(CURP, AHORA.toLocalDate())).thenReturn(suyas);

        assertThat(citaService.citasDelDia(CURP.toLowerCase())).extracting("idCita").containsExactly(1);
    }

    private static Usuario usuario(String nombre, String apePat, String apeMat) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setApePat(apePat);
        u.setApeMat(apeMat);
        return u;
    }

    private LineaPago citaGuardada(String estadoCita, Duration anticipacion, EstadoPago estadoPago) {
        Cita cita = new Cita();
        cita.setId(1);
        cita.setCedulaProfesional(doctor);
        cita.setCurp(paciente);
        cita.setFecha(Timestamp.valueOf(AHORA.plus(anticipacion)));
        cita.setFAgendada(Timestamp.valueOf(AHORA.minusDays(1)));
        cita.setIdEstadoCita(estado(estadoCita));

        LineaPago linea = new LineaPago();
        linea.setId(1);
        linea.setIdCita(cita);
        linea.setImporte(new BigDecimal("200.00"));
        linea.setEstado(estadoPago.codigo());
        linea.setFExpedicion(Timestamp.valueOf(AHORA.minusDays(1)));
        linea.setFVencimiento(Timestamp.valueOf(AHORA.minusDays(1).plusHours(8)));

        when(citaRepository.findById(1)).thenReturn(Optional.of(cita));
        when(lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(1)).thenReturn(Optional.of(linea));
        return linea;
    }
}
