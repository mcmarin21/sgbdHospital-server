package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionHistorialRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.HistorialMedicoResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.HistorialMedicoService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/v1/paciente/{curp}/historial-medico", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class HistorialMedicoController {

    private final HistorialMedicoService historialMedicoService;

    @GetMapping
    public HistorialMedicoResponse consultar(Sesion sesion, @PathVariable String curp) {
        return historialMedicoService.consultar(sesion, curp);
    }

    @PatchMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta actualizar(Sesion sesion, @PathVariable String curp,
                                              @Valid @RequestBody ActualizacionHistorialRequest request) {
        historialMedicoService.actualizar(sesion, curp, request);
        return Respuesta.ok("Historial médico actualizado");
    }
}
