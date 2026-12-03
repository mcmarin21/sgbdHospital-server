package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BitacoraEstatusCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BitacoraHistorialCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.BitacoraService;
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

/** Solo lectura: las bitácoras se llenan con triggers y no se pueden modificar. */
@RestController
@RequestMapping(path = "/v1/bitacora", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class BitacoraController {

    private final BitacoraService bitacoraService;

    @GetMapping("/estatus-cita")
    public List<BitacoraEstatusCitaResponse> estatusCita(
            @RequestParam(required = false) Integer idCita,
            @RequestParam(required = false) String estatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return bitacoraService.estatusCita(idCita, estatus, desde, hasta);
    }

    @GetMapping("/historial-cita")
    public List<BitacoraHistorialCitaResponse> historialCita(
            Sesion sesion,
            @RequestParam(required = false) String curp,
            @RequestParam(required = false) String cedulaProfesional,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return bitacoraService.historialCitas(sesion, curp, cedulaProfesional, desde, hasta);
    }
}
