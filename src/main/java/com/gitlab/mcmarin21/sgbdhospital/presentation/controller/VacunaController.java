package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacunaAplicadaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.VacunaService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Vacunas aplicadas a un paciente: el propio paciente, la recepción, la administración y los doctores. */
@RestController
@RequestMapping(path = "/v1/paciente/{curp}/vacuna", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class VacunaController {

    private final VacunaService vacunaService;

    @GetMapping
    public List<VacunaAplicadaResponse> vacunas(Sesion sesion, @PathVariable String curp) {
        sesion.exigirMismoPaciente(curp);
        return vacunaService.delPaciente(curp);
    }
}
