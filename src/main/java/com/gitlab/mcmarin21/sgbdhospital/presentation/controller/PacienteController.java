package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BajaPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteService;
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

    private final PacienteService pacienteService;

    @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PacienteResponse registrar(@Valid @RequestBody RegistroPacienteRequest request) {
        return pacienteService.registrar(request);
    }

    // POST y no GET: el navegador (fetch) no permite mandar body en un GET.
    @PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse login(@Valid @RequestBody LoginPacienteRequest request) {
        return pacienteService.login(request);
    }

    @GetMapping("/{curp}")
    public PacienteResponse consultar(@PathVariable String curp) {
        return pacienteService.consultar(curp);
    }

    @PatchMapping(path = "/{curp}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse actualizar(@PathVariable String curp, @Valid @RequestBody ActualizacionPacienteRequest request) {
        return pacienteService.actualizar(curp, request);
    }

    @GetMapping("/{curp}/cita")
    public List<CitaPacienteResponse> citas(@PathVariable String curp,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                            @RequestParam(required = false) String estado) {
        return pacienteService.citas(curp, desde, hasta, estado);
    }

    @PostMapping(path = "/{curp}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse darDeBaja(@PathVariable String curp, @Valid @RequestBody BajaPacienteRequest request) {
        return pacienteService.darDeBaja(curp, request);
    }
}
