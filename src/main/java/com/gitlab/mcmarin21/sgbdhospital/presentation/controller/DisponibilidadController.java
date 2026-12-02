package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.DoctorDisponibleResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EspecialidadResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.HorarioDisponibleResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.DisponibilidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Flujo para agendar: especialidad -> doctor -> fecha -> horario.
 */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class DisponibilidadController {

    private final DisponibilidadService disponibilidadService;

    @GetMapping("/especialidad")
    public List<EspecialidadResponse> especialidades() {
        return disponibilidadService.especialidades();
    }

    @GetMapping("/especialidad/{idEspecialidad}/doctor")
    public List<DoctorDisponibleResponse> doctores(@PathVariable Integer idEspecialidad) {
        return disponibilidadService.doctores(idEspecialidad);
    }

    @GetMapping("/doctor/{cedulaProfesional}/fecha")
    public List<LocalDate> fechas(@PathVariable String cedulaProfesional) {
        return disponibilidadService.fechas(cedulaProfesional);
    }

    /** {@code fecha} en formato yyyy-MM-dd. */
    @GetMapping("/doctor/{cedulaProfesional}/horario")
    public List<HorarioDisponibleResponse> horarios(
            @PathVariable String cedulaProfesional,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return disponibilidadService.horarios(cedulaProfesional, fecha);
    }
}
