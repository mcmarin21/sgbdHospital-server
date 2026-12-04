package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPendienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.CitaService;
import com.gitlab.mcmarin21.sgbdhospital.service.EmpleadoAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(path = "/v1/doctor", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class DoctorController {

    private final CitaService citaService;
    private final EmpleadoAdminService empleadoAdminService;

    /** Citas del doctor en sesión pendientes de atender (pagadas o en atención), por defecto las de hoy. */
    @GetMapping("/agenda")
    public List<CitaPendienteResponse> agenda(Sesion sesion,
                                              @RequestParam(required = false)
                                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return citaService.agendaDoctor(sesion.cedulaProfesional(), fecha == null ? LocalDate.now() : fecha);
    }

    /** RF 1.2.8.2: la recepción (y la administración) consultan a los doctores. */
    @GetMapping
    public List<EmpleadoResponse> doctores(@RequestParam(defaultValue = "true") boolean soloActivos) {
        return empleadoAdminService.listar("Doctor", soloActivos);
    }
}
