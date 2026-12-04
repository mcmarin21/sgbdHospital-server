package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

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
    public ProductoInventarioResponse alta(@Valid @RequestBody ProductoRequest request) {
        return almacenService.altaProducto(request);
    }

    @PatchMapping(path = "/producto/{claveProducto}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ProductoInventarioResponse actualizar(@PathVariable Integer claveProducto,
                                                 @Valid @RequestBody ActualizacionProductoRequest request) {
        return almacenService.actualizarProducto(claveProducto, request);
    }

    @GetMapping("/producto/{claveProducto}/lote")
    public List<LoteResponse> lotes(@PathVariable Integer claveProducto) {
        return almacenService.lotes(claveProducto);
    }

    // ---------- Surtido ----------

    @PostMapping(path = "/producto/{claveProducto}/surtido", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SurtidoResponse solicitarSurtido(Sesion sesion, @PathVariable Integer claveProducto,
                                            @Valid @RequestBody SurtidoRequest request) {
        return almacenService.solicitarSurtido(claveProducto, request.cantidad(), sesion.idUsuario());
    }

    /** estado: P pendiente, R recibida, C cancelada; sin estado, todas. */
    @GetMapping("/surtido")
    public List<SurtidoResponse> surtidos(@RequestParam(required = false) Character estado) {
        return almacenService.surtidos(estado == null ? null : Character.toUpperCase(estado));
    }

    @PostMapping(path = "/surtido/{idSolicitud}/recepcion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SurtidoResponse recibir(Sesion sesion, @PathVariable Integer idSolicitud,
                                   @Valid @RequestBody RecepcionSurtidoRequest request) {
        return almacenService.recibirSurtido(idSolicitud, request, sesion.idUsuario());
    }

    @PostMapping("/surtido/{idSolicitud}/cancelacion")
    public SurtidoResponse cancelar(@PathVariable Integer idSolicitud) {
        return almacenService.cancelarSurtido(idSolicitud);
    }

    // ---------- Bajas ----------

    @GetMapping("/lote/caducado")
    public List<LoteResponse> caducados() {
        return almacenService.caducados();
    }

    @PostMapping(path = "/lote/{idLote}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BajaProductoResponse baja(Sesion sesion, @PathVariable Integer idLote,
                                     @Valid @RequestBody BajaLoteRequest request) {
        return almacenService.darDeBajaLote(idLote, request, sesion.idUsuario());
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
