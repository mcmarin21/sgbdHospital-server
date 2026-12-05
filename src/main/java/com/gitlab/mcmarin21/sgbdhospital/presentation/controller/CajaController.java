package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ServicioCajaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.TiqueResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.TiqueResumenResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacunaCajaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VentaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.CajaService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Caja (RF 1.2.7): la recepción cobra; la administración también consulta los tiques (ver SeguridadConfig). */
@RestController
@RequestMapping(path = "/v1/caja", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class CajaController {

    private final CajaService cajaService;

    /** Servicios que se cobran en caja (curación e inyección) con su precio. */
    @GetMapping("/servicio")
    public List<ServicioCajaResponse> servicios() {
        return cajaService.servicios();
    }

    /** Vacunas que se pueden aplicar, con dosis disponibles y costo total (vacuna + aplicación). */
    @GetMapping("/vacuna")
    public List<VacunaCajaResponse> vacunas() {
        return cajaService.vacunas();
    }

    /**
     * Cobra productos y servicios y devuelve el tique. Una vacuna exige cliente.curp de un paciente registrado; su
     * aplicación se agrega y se registra sola.
     */
    @PostMapping(path = "/venta", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TiqueResponse cobrar(Sesion sesion, @Valid @RequestBody VentaRequest request) {
        return cajaService.cobrar(request, sesion);
    }

    /** Operaciones realizadas; sin fechas, las de hoy. */
    @GetMapping("/tique")
    public List<TiqueResumenResponse> tiques(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        return cajaService.tiques(desde == null ? fin : desde, fin);
    }

    @GetMapping("/tique/{folio}")
    public TiqueResponse tique(@PathVariable Integer folio) {
        return cajaService.tique(folio);
    }
}
