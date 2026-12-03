package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CancelacionCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaDelDiaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ComprobanteCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PagoCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.CitaService;
import com.gitlab.mcmarin21.sgbdhospital.service.RecetaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/v1/cita", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class CitaController {

    private final CitaService citaService;
    private final RecetaService recetaService;

    @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse registrar(@Valid @RequestBody RegistroCitaRequest request) {
        return citaService.registrar(request);
    }

    @PostMapping(path = "/{idCita}/cancelacion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public CitaResponse cancelar(@PathVariable Integer idCita, @Valid @RequestBody CancelacionCitaRequest request) {
        return citaService.cancelar(idCita, request);
    }

    @PostMapping(path = "/{idCita}/pago", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ComprobanteCitaResponse pagar(@PathVariable Integer idCita, @Valid @RequestBody PagoCitaRequest request) {
        return citaService.pagar(idCita, request);
    }

    @GetMapping("/dia")
    public List<CitaDelDiaResponse> citasDelDia(@RequestParam String curp) {
        return citaService.citasDelDia(curp);
    }

    @PostMapping("/{idCita}/atencion")
    public CitaResponse iniciarAtencion(@PathVariable Integer idCita) {
        return citaService.iniciarAtencion(idCita);
    }

    @PostMapping(path = "/{idCita}/receta", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RecetaResponse emitirReceta(@PathVariable Integer idCita, @Valid @RequestBody RecetaRequest request) {
        return recetaService.emitir(idCita, request);
    }

    @GetMapping("/{idCita}/receta")
    public RecetaResponse consultarReceta(@PathVariable Integer idCita, @RequestParam String cedulaProfesional) {
        return recetaService.consultar(idCita, cedulaProfesional);
    }
}
