package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import java.util.Map;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.*;
import com.gitlab.mcmarin21.sgbdhospital.service.AlmacenService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Almacén (RF 1.2.4): la recepción opera; la administración también consulta (ver SeguridadConfig). */
@RestController
@RequestMapping(path = "/v1/almacen", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class AlmacenController {

    private final AlmacenService almacenService;

    // ---------- Productos ----------

    /** tipo: Medicamento, Insumo o Vacuna; soloAlerta: 15 piezas o menos. */
    @GetMapping("/producto")
    public List<ProductoInventarioResponse> inventario(@RequestParam(required = false) String tipo,
                                                      @RequestParam(defaultValue = "false") boolean soloAlerta) {
        return almacenService.inventario(tipo, soloAlerta);
    }

    @GetMapping("/producto/{claveProducto}")
    public ProductoInventarioResponse producto(@PathVariable Integer claveProducto) {
        return almacenService.consultar(claveProducto);
    }

    @PostMapping(path = "/producto", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta alta(@Valid @RequestBody ProductoRequest request) {
        return Respuesta.ok("Producto dado de alta", Map.of("claveProducto", almacenService.altaProducto(request).claveProducto()));
    }

    @PatchMapping(path = "/producto/{claveProducto}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta actualizar(@PathVariable Integer claveProducto,
                                                 @Valid @RequestBody ActualizacionProductoRequest request) {
        almacenService.actualizarProducto(claveProducto, request);
        return Respuesta.ok("Producto actualizado");
    }

    @GetMapping("/producto/{claveProducto}/lote")
    public List<LoteResponse> lotes(@PathVariable Integer claveProducto) {
        return almacenService.lotes(claveProducto);
    }

    // ---------- Surtido ----------

    @PostMapping(path = "/producto/{claveProducto}/surtido", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta solicitarSurtido(Sesion sesion, @PathVariable Integer claveProducto,
                                            @Valid @RequestBody SurtidoRequest request) {
        return Respuesta.ok("Solicitud de surtido registrada", Map.of("idSolicitud", almacenService.solicitarSurtido(claveProducto, request.cantidad(), sesion.idUsuario()).idSolicitud()));
    }

    /** estado: P pendiente, R recibida, C cancelada; sin estado, todas. */
    @GetMapping("/surtido")
    public List<SurtidoResponse> surtidos(@RequestParam(required = false) Character estado) {
        return almacenService.surtidos(estado == null ? null : Character.toUpperCase(estado));
    }

    @PostMapping(path = "/surtido/{idSolicitud}/recepcion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta recibir(Sesion sesion, @PathVariable Integer idSolicitud,
                                   @Valid @RequestBody RecepcionSurtidoRequest request) {
        almacenService.recibirSurtido(idSolicitud, request, sesion.idUsuario());
        return Respuesta.ok("Surtido recibido");
    }

    @PostMapping("/surtido/{idSolicitud}/cancelacion")
    public Respuesta cancelar(@PathVariable Integer idSolicitud) {
        almacenService.cancelarSurtido(idSolicitud);
        return Respuesta.ok("Solicitud de surtido cancelada");
    }

    // ---------- Bajas ----------

    @GetMapping("/lote/caducado")
    public List<LoteResponse> caducados() {
        return almacenService.caducados();
    }

    @PostMapping(path = "/lote/{idLote}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta baja(Sesion sesion, @PathVariable Integer idLote,
                                     @Valid @RequestBody BajaLoteRequest request) {
        almacenService.darDeBajaLote(idLote, request, sesion.idUsuario());
        return Respuesta.ok("Lote dado de baja");
    }

    /** Sin fechas: el último mes. */
    @GetMapping("/baja")
    public List<BajaProductoResponse> bajas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        return almacenService.bajas(desde == null ? fin.minusMonths(1) : desde, fin);
    }
}
