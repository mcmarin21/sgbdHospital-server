package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CancelacionCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.CitaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/v1/cita", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class CitaController {

    private final CitaService citaService;

    @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse registrar(@Valid @RequestBody RegistroCitaRequest request) {
        return citaService.registrar(request);
    }

    @PostMapping(path = "/{idCita}/cancelacion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public CitaResponse cancelar(@PathVariable Integer idCita, @Valid @RequestBody CancelacionCitaRequest request) {
        return citaService.cancelar(idCita, request);
    }
}
