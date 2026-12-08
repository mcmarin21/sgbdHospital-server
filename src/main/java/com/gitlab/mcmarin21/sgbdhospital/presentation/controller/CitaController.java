package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaRegistradaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CancelacionCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaDelDiaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PagoCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecetaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroCitaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.CitaService;
import com.gitlab.mcmarin21.sgbdhospital.service.RecetaService;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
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
    public Respuesta registrar(Sesion sesion, @Valid @RequestBody RegistroCitaRequest request) {
        sesion.exigirMismoPaciente(request.curp());
        return CitaRegistradaResponse.de(citaService.registrar(request));
    }

    @PostMapping(path = "/{idCita}/cancelacion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta cancelar(Sesion sesion, @PathVariable Integer idCita,
                                 @Valid @RequestBody CancelacionCitaRequest request) {
        if (request.porDoctor()) {
            if (!sesion.es(Perfil.RECEPCIONISTA)) {
                throw new AccesoDenegadoException("Solo la recepción puede cancelar en representación del doctor");
            }
            citaService.cancelarPorDoctor(idCita, request.curp());
            return Respuesta.ok("Cita cancelada");
        }
        sesion.exigirMismoPaciente(request.curp());
        citaService.cancelar(idCita, request);
        return Respuesta.ok("Cita cancelada");
    }

    @PostMapping(path = "/{idCita}/pago", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta pagar(Sesion sesion, @PathVariable Integer idCita,
                                         @Valid @RequestBody PagoCitaRequest request) {
        sesion.exigirMismoPaciente(request.curp());
        return Respuesta.ok("Pago registrado", citaService.pagar(idCita, request));
    }

    @GetMapping("/dia")
    public List<CitaDelDiaResponse> citasDelDia(@RequestParam(required = false) String curp) {
        return citaService.citasDelDia(curp);
    }

    /** Detalle de una cita del paciente de la sesión. */
    @GetMapping("/{idCita}")
    public CitaPacienteResponse consultar(Sesion sesion, @PathVariable Integer idCita) {
        return citaService.consultarDelPaciente(idCita, sesion.curp());
    }

    @PostMapping("/{idCita}/atencion")
    public Respuesta iniciarAtencion(@PathVariable Integer idCita) {
        citaService.iniciarAtencion(idCita);
        return Respuesta.ok("Atención iniciada");
    }

    @PostMapping(path = "/{idCita}/receta", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta emitirReceta(Sesion sesion, @PathVariable Integer idCita,
                                       @Valid @RequestBody RecetaRequest request) {
        sesion.exigirMismoDoctor(request.cedulaProfesional());
        return Respuesta.ok("Receta emitida", recetaService.emitir(idCita, request));
    }

    @GetMapping("/{idCita}/receta")
    public RecetaResponse consultarReceta(Sesion sesion, @PathVariable Integer idCita) {
        return recetaService.consultar(idCita, sesion.cedulaProfesional());
    }
}
