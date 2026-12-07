package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EstudioResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RealizacionEstudioRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.EstudioService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Estudios (RF 1.2.5.4): el cobro está en la caja; aquí el doctor registra la realización, la recepción entrega los
 * resultados y se consultan (permisos en SeguridadConfig).
 */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class EstudioController {

    private final EstudioService estudioService;

    /** estado: P por realizar, R listo para recoger, E entregado, D destruido; sin estado, P y R. */
    @GetMapping("/estudio")
    public List<EstudioResponse> buscar(@RequestParam(required = false) Character estado,
                                        @RequestParam(required = false) String curp) {
        return estudioService.buscar(estado == null ? null : Character.toUpperCase(estado), curp);
    }

    @PostMapping(path = "/estudio/{idEstudio}/realizacion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta realizar(Sesion sesion, @PathVariable Integer idEstudio,
                                    @Valid @RequestBody RealizacionEstudioRequest request) {
        estudioService.registrarRealizacion(idEstudio, request.fDisponible(), sesion);
        return Respuesta.ok("Realización registrada");
    }

    @PostMapping("/estudio/{idEstudio}/entrega")
    public Respuesta entregar(Sesion sesion, @PathVariable Integer idEstudio) {
        estudioService.entregar(idEstudio, sesion.idUsuario());
        return Respuesta.ok("Estudio entregado");
    }

    @GetMapping("/paciente/{curp}/estudio")
    public List<EstudioResponse> delPaciente(Sesion sesion, @PathVariable String curp) {
        sesion.exigirMismoPaciente(curp);
        return estudioService.delPaciente(curp);
    }
}
