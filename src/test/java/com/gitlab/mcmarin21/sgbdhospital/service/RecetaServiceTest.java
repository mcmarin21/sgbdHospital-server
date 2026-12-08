package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas 1.1.3 / 1.2.3: una receta por cita, solo en atención y por el doctor asignado. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecetaServiceTest {

    private static final String CEDULA = "10452231";

    @Mock CitaRepository citaRepository;
    @Mock RecetaRepository recetaRepository;
    @Mock TratamientoRepository tratamientoRepository;
    @Mock EstadoCitaRepository estadoCitaRepository;
    @InjectMocks RecetaService recetaService;

    private Cita cita;

    @BeforeEach
    void datos() {
        Empleado empleado = new Empleado();
        empleado.setIdUsuario(usuario("Alejandro", "Ruiz", "Medina"));
        Doctor doctor = new Doctor();
        doctor.setCedulaProfesional(CEDULA);
        doctor.setIdEmpleado(empleado);

        Paciente paciente = new Paciente();
        paciente.setCurp("GOLM900515MDFNPR05");
        paciente.setFNac(LocalDate.of(1990, 5, 15));
        paciente.setIdUsuario(usuario("María Fernanda", "González", "López"));

        cita = new Cita();
        cita.setId(1);
        cita.setCedulaProfesional(doctor);
        cita.setCurp(paciente);
        cita.setFecha(Timestamp.valueOf(LocalDate.of(2026, 12, 2).atTime(9, 0)));
        cita.setIdEstadoCita(estado(EstadosCita.EN_ATENCION));

        when(citaRepository.findById(1)).thenReturn(Optional.of(cita));
        when(estadoCitaRepository.findByEstadoIgnoreCase(anyString()))
                .thenAnswer(inv -> Optional.of(estado(inv.getArgument(0))));
        when(recetaRepository.save(any())).thenAnswer(inv -> {
            Receta r = inv.getArgument(0);
            r.setId(10);
            return r;
        });
        when(tratamientoRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void emiteRecetaYMarcaCitaAtendida() {
        RecetaResponse r = recetaService.emitir(1, request(CEDULA));

        assertThat(r.folio()).isEqualTo(10);
        assertThat(r.nombrePaciente()).isEqualTo("María Fernanda González López");
        assertThat(r.edadPaciente()).isEqualTo(36);
        assertThat(r.nombreDoctor()).isEqualTo("Alejandro Ruiz Medina");
        assertThat(r.hospital()).isEqualTo(RecetaService.NOMBRE_HOSPITAL);
        assertThat(r.tratamientos()).hasSize(1);
        assertThat(r.observacion()).isNull();
        assertThat(cita.getIdEstadoCita().getEstado()).isEqualTo(EstadosCita.ATENDIDA);
    }

    @Test
    void rechazaCitaQueNoEstaEnAtencion() {
        cita.setIdEstadoCita(estado(EstadosCita.PAGADA));

        assertThatThrownBy(() -> recetaService.emitir(1, request(CEDULA)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("en atención");
        verify(recetaRepository, never()).save(any());
    }

    @Test
    void rechazaSegundaRecetaDeLaMismaCita() {
        when(recetaRepository.existsByIdCita_Id(1)).thenReturn(true);

        assertThatThrownBy(() -> recetaService.emitir(1, request(CEDULA)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("ya tiene receta");
    }

    @Test
    void rechazaDoctorQueNoEsElDeLaCita() {
        assertThatThrownBy(() -> recetaService.emitir(1, request("99999999")))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(recetaRepository, never()).save(any());
    }

    @Test
    void consultarRechazaDoctorQueNoHaAtendidoAlPaciente() {
        when(citaRepository.tieneCitaConDoctorEnEstados(anyString(), anyString(), anyCollection())).thenReturn(false);

        assertThatThrownBy(() -> recetaService.consultar(1, "99999999"))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("han atendido");
        verify(recetaRepository, never()).findImpresionPorCita(any());
    }

    @Test
    void consultarSinRecetaAvisa() {
        when(citaRepository.tieneCitaConDoctorEnEstados(anyString(), anyString(), anyCollection())).thenReturn(true);
        when(recetaRepository.findImpresionPorCita(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recetaService.consultar(1, CEDULA))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("no tiene receta");
    }

    private static RecetaRequest request(String cedula) {
        return new RecetaRequest(cedula, new BigDecimal("62.50"), new BigDecimal("163.00"),
                "Faringitis aguda", "  ",
                List.of(new RecetaRequest.TratamientoRequest("Amoxicilina", "500 mg cada 8 h", "7 días", null)));
    }

    private static Usuario usuario(String nombre, String apePat, String apeMat) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setApePat(apePat);
        u.setApeMat(apeMat);
        return u;
    }

    private static EstadoCita estado(String nombre) {
        EstadoCita e = new EstadoCita();
        e.setEstado(nombre);
        return e;
    }
}
