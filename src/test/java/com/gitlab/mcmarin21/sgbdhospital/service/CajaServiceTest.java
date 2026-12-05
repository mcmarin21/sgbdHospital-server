package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ClienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ConceptoVentaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.TiqueResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VentaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Reglas de caja (RF 1.2.5 a 1.2.7): qué se cobra, precios del catálogo, existencias y tique. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CajaServiceTest {

    private static final int ID_USUARIO = 21;
    private static final int ID_EMPLEADO = 11;
    private static final Sesion RECEPCION = new Sesion(ID_USUARIO, Perfil.RECEPCIONISTA, "Karla Domínguez Silva",
            null, ID_EMPLEADO, null);

    @Mock ProductoRepository productoRepository;
    @Mock ServicioRepository servicioRepository;
    @Mock LoteProductoRepository loteProductoRepository;
    @Mock RecepcionistaRepository recepcionistaRepository;
    @Mock TiqueRepository tiqueRepository;
    @Mock VentaRepository ventaRepository;
    @InjectMocks CajaService service;

    private Producto paracetamol;
    private Producto vacuna;
    private Servicio curacion;
    private Servicio rayosX;
    private Recepcionista recepcionista;

    @BeforeEach
    void datos() {
        paracetamol = producto(1, "Paracetamol 500 mg", "Medicamento", "35.00");
        vacuna = producto(14, "Vacuna influenza", "Vacuna", "350.00");
        curacion = servicio(2, "Curación", "Curación", "150.00");
        rayosX = servicio(8, "Rayos X", "Estudio", "500.00");
        recepcionista = new Recepcionista();
        recepcionista.setId(1);
        recepcionista.setVentanilla(1);

        when(productoRepository.findById(1)).thenReturn(Optional.of(paracetamol));
        when(productoRepository.findById(14)).thenReturn(Optional.of(vacuna));
        when(servicioRepository.findById(2)).thenReturn(Optional.of(curacion));
        when(servicioRepository.findById(8)).thenReturn(Optional.of(rayosX));
        when(recepcionistaRepository.findByIdEmpleado_Id(ID_EMPLEADO)).thenReturn(Optional.of(recepcionista));
        when(loteProductoRepository.disponibleParaVenta(eq(1), any())).thenReturn(10);
        when(ventaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(tiqueRepository.saveAndFlush(any())).thenAnswer(inv -> {
            Tique t = inv.getArgument(0);
            t.setId(9);
            return t;
        });
        when(tiqueRepository.resumen(9)).thenReturn(Optional.of(resumen()));
    }

    @Test
    void cobraProductosYServiciosConPreciosDelCatalogo() {
        List<Venta> guardadas = capturarVentas();

        service.cobrar(venta(null, producto(1, 2), servicio(2, 1)), RECEPCION);

        assertThat(guardadas).hasSize(2);
        assertThat(guardadas.get(0).getIdProducto()).isSameAs(paracetamol);
        assertThat(guardadas.get(0).getSubtotal()).isEqualByComparingTo("70.00");
        assertThat(guardadas.get(1).getIdServicio()).isSameAs(curacion);
        assertThat(guardadas.get(1).getSubtotal()).isEqualByComparingTo("150.00");
        verify(loteProductoRepository).descontar(1, 2, ID_USUARIO);
    }

    @Test
    void elTiqueQuedaConLaRecepcionistaYLaFechaDelPago() {
        ArgumentCaptor<Tique> tique = ArgumentCaptor.forClass(Tique.class);

        service.cobrar(venta(null, servicio(2, 1)), RECEPCION);

        verify(tiqueRepository).saveAndFlush(tique.capture());
        assertThat(tique.getValue().getIdRecepcionista()).isSameAs(recepcionista);
        assertThat(tique.getValue().getFecha()).isCloseTo(LocalDateTime.now(),
                org.assertj.core.api.Assertions.within(5, java.time.temporal.ChronoUnit.SECONDS));
        assertThat(tique.getValue().getVentas()).hasSize(1);
    }

    @Test
    void unProductoRepetidoSeCobraComoUnSoloConcepto() {
        List<Venta> guardadas = capturarVentas();

        service.cobrar(venta(null, producto(1, 2), producto(1, 3)), RECEPCION);

        assertThat(guardadas).hasSize(1);
        assertThat(guardadas.getFirst().getCantidad()).isEqualTo(5);
        assertThat(guardadas.getFirst().getSubtotal()).isEqualByComparingTo("175.00");
        verify(loteProductoRepository).descontar(1, 5, ID_USUARIO);
    }

    @Test
    void sinExistenciasSuficientesNoSeCobraNada() {
        assertThatThrownBy(() -> service.cobrar(venta(null, producto(1, 11)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("hay 10");
        verify(loteProductoRepository, never()).descontar(any(), any(), any());
        verify(tiqueRepository, never()).saveAndFlush(any());
    }

    @Test
    void unProductoSinExistenciasNoDescuentaLosDemas() {
        Producto venda = producto(11, "Venda elástica", "Insumo", "40.00");
        when(productoRepository.findById(11)).thenReturn(Optional.of(venda));
        when(loteProductoRepository.disponibleParaVenta(eq(11), any())).thenReturn(0);

        assertThatThrownBy(() -> service.cobrar(venta(null, producto(1, 1), producto(11, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(loteProductoRepository, never()).descontar(any(), any(), any());
    }

    @Test
    void lasVacunasNoSeVendenEnCaja() {
        when(loteProductoRepository.disponibleParaVenta(eq(14), any())).thenReturn(20);

        assertThatThrownBy(() -> service.cobrar(venta(null, producto(14, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("vacuna");
    }

    @Test
    void losEstudiosNoSeCobranEnCaja() {
        assertThatThrownBy(() -> service.cobrar(venta(null, servicio(8, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("curaciones e inyecciones");
    }

    @Test
    void siOtraVentaTomoLasPiezasSeRechaza() {
        when(loteProductoRepository.descontar(1, 2, ID_USUARIO))
                .thenThrow(new DataIntegrityViolationException("No hay existencias suficientes"));

        assertThatThrownBy(() -> service.cobrar(venta(null, producto(1, 2)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("Paracetamol");
        verify(tiqueRepository, never()).saveAndFlush(any());
    }

    @Test
    void soloUnaRecepcionistaCobra() {
        Sesion admin = new Sesion(30, Perfil.ADMINISTRADOR, "Admin", null, 25, null);

        assertThatThrownBy(() -> service.cobrar(venta(null, servicio(2, 1)), admin))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void elClienteSeGuardaLimpioEnCadaRenglon() {
        List<Venta> guardadas = capturarVentas();
        ClienteRequest cliente = new ClienteRequest(" Mario ", "Estrada", "", null, "golm900515mdfnpr05");

        service.cobrar(venta(cliente, producto(1, 1), servicio(2, 1)), RECEPCION);

        assertThat(guardadas).allSatisfy(v -> {
            assertThat(v.getNombre()).isEqualTo("Mario");
            assertThat(v.getApeMat()).isNull();
            assertThat(v.getCurp()).isEqualTo("GOLM900515MDFNPR05");
        });
    }

    @Test
    void unClienteSinDatosEsPublicoGeneral() {
        assertThat(CajaService.limpiar(new ClienteRequest(" ", "", null, null, null))).isNull();
    }

    @Test
    void elTiqueTraeImportesYTotal() {
        Venta v1 = new Venta();
        v1.setIdProducto(paracetamol);
        v1.setCantidad(2);
        v1.setSubtotal(new BigDecimal("70.00"));
        Venta v2 = new Venta();
        v2.setIdServicio(curacion);
        v2.setCantidad(1);
        v2.setSubtotal(new BigDecimal("150.00"));
        when(ventaRepository.delTique(9)).thenReturn(List.of(v1, v2));

        TiqueResponse t = service.tique(9);

        assertThat(t.folio()).isEqualTo(9);
        assertThat(t.total()).isEqualByComparingTo("220.00");
        assertThat(t.cliente()).isNull();
        assertThat(t.conceptos()).extracting(TiqueResponse.Concepto::tipo).containsExactly("Producto", "Servicio");
        assertThat(t.conceptos().getFirst().precioUnitario()).isEqualByComparingTo("35.00");
    }

    @Test
    void rangoDeFechasInvertidoSeRechaza() {
        assertThatThrownBy(() -> service.tiques(java.time.LocalDate.now(), java.time.LocalDate.now().minusDays(1)))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    // ---------- Apoyo ----------

    private List<Venta> capturarVentas() {
        List<Venta> guardadas = new java.util.ArrayList<>();
        when(ventaRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<Venta> v = inv.getArgument(0);
            guardadas.addAll(v);
            return v;
        });
        return guardadas;
    }

    private static VentaRequest venta(ClienteRequest cliente, ConceptoVentaRequest... conceptos) {
        return new VentaRequest(cliente, List.of(conceptos));
    }

    private static ConceptoVentaRequest producto(int clave, int cantidad) {
        return new ConceptoVentaRequest(clave, null, cantidad);
    }

    private static ConceptoVentaRequest servicio(int id, int cantidad) {
        return new ConceptoVentaRequest(null, id, cantidad);
    }

    private static Producto producto(int id, String nombre, String tipo, String precio) {
        TipoProducto t = new TipoProducto();
        t.setTipoProducto(tipo);
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setIdTipoProducto(t);
        p.setPrecio(new BigDecimal(precio));
        return p;
    }

    private static Servicio servicio(int id, String nombre, String tipo, String precio) {
        TipoServicio t = new TipoServicio();
        t.setTipoServicio(tipo);
        Servicio s = new Servicio();
        s.setId(id);
        s.setNombre(nombre);
        s.setIdTipoServicio(t);
        s.setPrecio(new BigDecimal(precio));
        return s;
    }

    private static TiqueRepository.TiqueResumen resumen() {
        return new TiqueRepository.TiqueResumen() {
            public Integer getFolio() { return 9; }
            public LocalDateTime getFecha() { return LocalDateTime.now(); }
            public String getRecepcionista() { return "Karla Domínguez Silva"; }
            public Integer getVentanilla() { return 1; }
            public Integer getConceptos() { return 2; }
            public BigDecimal getTotal() { return new BigDecimal("220.00"); }
        };
    }
}
