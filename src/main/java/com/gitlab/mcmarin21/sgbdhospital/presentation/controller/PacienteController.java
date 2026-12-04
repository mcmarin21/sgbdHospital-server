package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BajaPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResumenResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SesionResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.AutenticacionService;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(path = "/v1/paciente", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class PacienteController {

    private final PacienteAdminService pacienteAdminService;
    private final PacienteService pacienteService;
    private final AutenticacionService autenticacionService;

    /** RF 1.2.8.2: la recepción y la administración buscan pacientes por CURP o nombre. */
    @GetMapping
    public List<PacienteResumenResponse> buscar(@RequestParam(defaultValue = "") String busqueda) {
        return pacienteAdminService.buscar(busqueda);
    }

    @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PacienteResponse registrar(@Valid @RequestBody RegistroPacienteRequest request) {
        return pacienteService.registrar(request);
    }

    // POST y no GET: el navegador (fetch) no permite mandar body en un GET.
    @PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SesionResponse login(@Valid @RequestBody LoginPacienteRequest request) {
        return autenticacionService.loginPaciente(request);
    }

    @GetMapping("/{curp}")
    public PacienteResponse consultar(Sesion sesion, @PathVariable String curp) {
        sesion.exigirMismoPaciente(curp);
        return pacienteService.consultar(curp);
    }

    @PatchMapping(path = "/{curp}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse actualizar(Sesion sesion, @PathVariable String curp,
                                       @Valid @RequestBody ActualizacionPacienteRequest request) {
        sesion.exigirMismoPaciente(curp);
        return pacienteService.actualizar(curp, request);
    }

    @GetMapping("/{curp}/cita")
    public List<CitaPacienteResponse> citas(Sesion sesion, @PathVariable String curp,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                            @RequestParam(required = false) String estado) {
        sesion.exigirMismoPaciente(curp);
        return pacienteService.citas(curp, desde, hasta, estado);
    }

    @PostMapping(path = "/{curp}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse darDeBaja(Sesion sesion, @PathVariable String curp,
                                      @Valid @RequestBody BajaPacienteRequest request) {
        sesion.exigirMismoPaciente(curp);
        return pacienteService.darDeBaja(curp, request);
    }
}
