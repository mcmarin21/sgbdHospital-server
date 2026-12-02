package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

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
}
