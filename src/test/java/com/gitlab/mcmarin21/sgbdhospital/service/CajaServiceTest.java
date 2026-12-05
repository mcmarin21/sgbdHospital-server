package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ClienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ConceptoVentaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.TiqueResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VentaRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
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
    @Mock PacienteRepository pacienteRepository;
    @Mock AplicacionVacunaRepository aplicacionVacunaRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock EstudioRepository estudioRepository;
    @InjectMocks CajaService service;

    private Producto paracetamol;
    private Producto vacuna;
    private Servicio curacion;
    private Servicio rayosX;
    private Servicio aplicacion;
    private Paciente maria;
    private Recepcionista recepcionista;

    @BeforeEach
    void datos() {
        paracetamol = producto(1, "Paracetamol 500 mg", "Medicamento", "35.00");
        vacuna = producto(14, "Vacuna influenza", "Vacuna", "350.00");
        curacion = servicio(2, "Curación", "Curación", "150.00");
        rayosX = servicio(8, "Rayos X", "Estudio", "500.00");
        aplicacion = servicio(1, "Aplicación de vacuna", "Vacunación", "50.00");
        maria = paciente("GOLM900515MDFNPR05", null);
        recepcionista = new Recepcionista();
        recepcionista.setId(1);
        recepcionista.setVentanilla(1);

        when(productoRepository.findById(1)).thenReturn(Optional.of(paracetamol));
        when(productoRepository.findById(14)).thenReturn(Optional.of(vacuna));
        when(servicioRepository.findById(2)).thenReturn(Optional.of(curacion));
        when(servicioRepository.findById(8)).thenReturn(Optional.of(rayosX));
        when(servicioRepository.findById(1)).thenReturn(Optional.of(aplicacion));
        when(servicioRepository.findFirstByIdTipoServicio_TipoServicioOrderById("Vacunación"))
                .thenReturn(Optional.of(aplicacion));
        when(pacienteRepository.findById("GOLM900515MDFNPR05")).thenReturn(Optional.of(maria));
        when(loteProductoRepository.disponibleParaVenta(eq(14), any())).thenReturn(19);
        when(loteProductoRepository.descontar(eq(14), eq(1), any())).thenReturn(List.of(loteUsado(15)));
        when(loteProductoRepository.getReferenceById(anyInt())).thenAnswer(inv -> {
            LoteProducto l = new LoteProducto();
            l.setId(inv.getArgument(0));
            return l;
        });
        when(usuarioRepository.getReferenceById(anyInt())).thenAnswer(inv -> {
            Usuario u = new Usuario();
            u.setId(inv.getArgument(0));
            return u;
        });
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

    // ---------- Vacunas (5d) ----------

    @Test
    void laVacunaSeCobraConSuAplicacionYQuedaRegistrada() {
        List<Venta> guardadas = capturarVentas();
        ArgumentCaptor<AplicacionVacuna> registro = ArgumentCaptor.forClass(AplicacionVacuna.class);

        service.cobrar(venta(curp("GOLM900515MDFNPR05"), producto(14, 1)), RECEPCION);

        assertThat(guardadas).hasSize(2);
        assertThat(guardadas.get(0).getIdProducto()).isSameAs(vacuna);
        assertThat(guardadas.get(0).getSubtotal()).isEqualByComparingTo("350.00");
        assertThat(guardadas.get(1).getIdServicio()).isSameAs(aplicacion);
        assertThat(guardadas.get(1).getSubtotal()).isEqualByComparingTo("50.00");
        verify(aplicacionVacunaRepository).save(registro.capture());
        AplicacionVacuna a = registro.getValue();
        assertThat(a.getCurp()).isEqualTo("GOLM900515MDFNPR05");
        assertThat(a.getIdLote().getId()).isEqualTo(15);
        assertThat(a.getIdVenta()).isSameAs(guardadas.get(0));
        assertThat(a.getIdUsuario().getId()).isEqualTo(ID_USUARIO);
        assertThat(a.getFAplicacion()).isNotNull();
    }

    @Test
    void elClienteDeUnaVacunaEsElPacienteRegistrado() {
        List<Venta> guardadas = capturarVentas();
        ClienteRequest otroNombre = new ClienteRequest("Otro", "Nombre", null, null, "golm900515mdfnpr05", null);

        service.cobrar(venta(otroNombre, producto(14, 1), producto(1, 1)), RECEPCION);

        assertThat(guardadas).allSatisfy(v -> {
            assertThat(v.getNombre()).isEqualTo("María Fernanda");
            assertThat(v.getTelCliente()).isEqualTo("5512345678");
        });
    }

    @Test
    void unaVacunaSinCurpSeRechaza() {
        assertThatThrownBy(() -> service.cobrar(venta(null, producto(14, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("requieren la CURP");
        verify(loteProductoRepository, never()).descontar(any(), any(), any());
    }

    @Test
    void unaPersonaSinRegistroSeVacunaConSusDatos() {
        List<Venta> guardadas = capturarVentas();
        ArgumentCaptor<AplicacionVacuna> registro = ArgumentCaptor.forClass(AplicacionVacuna.class);
        ClienteRequest luis = new ClienteRequest("Luis", "Ortega", null, "5598765432", "oepl950310hdfrns07", null);

        service.cobrar(venta(luis, producto(14, 1)), RECEPCION);

        assertThat(guardadas).allSatisfy(v -> {
            assertThat(v.getNombre()).isEqualTo("Luis");
            assertThat(v.getCurp()).isEqualTo("OEPL950310HDFRNS07");
        });
        verify(aplicacionVacunaRepository).save(registro.capture());
        assertThat(registro.getValue().getCurp()).isEqualTo("OEPL950310HDFRNS07");
    }

    @Test
    void unaPersonaSinRegistroNiDatosSeRechaza() {
        assertThatThrownBy(() -> service.cobrar(venta(curp("XXXX000000HDFXXX00"), producto(14, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("captura nombre, apellido paterno y teléfono");
        verify(loteProductoRepository, never()).descontar(any(), any(), any());
    }

    @Test
    void conSoloLaCurpSeCompletaConSuCompraAnterior() {
        List<Venta> guardadas = capturarVentas();
        Venta anterior = new Venta();
        anterior.setCurp("OEPL950310HDFRNS07");
        anterior.setNombre("Luis");
        anterior.setApePat("Ortega");
        anterior.setApeMat("Pineda");
        anterior.setTelCliente("5598765432");
        when(ventaRepository.findFirstByCurpOrderByIdDesc("OEPL950310HDFRNS07")).thenReturn(Optional.of(anterior));

        service.cobrar(venta(curp("oepl950310hdfrns07"), servicio(8, 1)), RECEPCION);

        assertThat(guardadas).singleElement().satisfies(v -> {
            assertThat(v.getNombre()).isEqualTo("Luis");
            assertThat(v.getApeMat()).isEqualTo("Pineda");
            assertThat(v.getTelCliente()).isEqualTo("5598765432");
        });
    }

    @Test
    void unPacienteDadoDeBajaTambienSeVacunaConLosDatosDeSuRegistro() {
        List<Venta> guardadas = capturarVentas();
        when(pacienteRepository.findById("BAJA900101HDFXXX01"))
                .thenReturn(Optional.of(paciente("BAJA900101HDFXXX01", java.time.LocalDate.now().minusDays(3))));

        service.cobrar(venta(curp("BAJA900101HDFXXX01"), producto(14, 1)), RECEPCION);

        assertThat(guardadas).allSatisfy(v -> assertThat(v.getNombre()).isEqualTo("María Fernanda"));
    }

    @Test
    void losDatosPorCurpSalenDelPacienteODeSuCompraAnterior() {
        Venta anterior = new Venta();
        anterior.setCurp("OEPL950310HDFRNS07");
        anterior.setNombre("Luis");
        when(ventaRepository.findFirstByCurpOrderByIdDesc("OEPL950310HDFRNS07")).thenReturn(Optional.of(anterior));

        assertThat(service.cliente("golm900515mdfnpr05")).satisfies(c -> {
            assertThat(c.pacienteRegistrado()).isTrue();
            assertThat(c.nombre()).isEqualTo("María Fernanda");
            assertThat(c.correo()).isEqualTo("maria@correo.com");
        });
        assertThat(service.cliente("OEPL950310HDFRNS07")).satisfies(c -> {
            assertThat(c.pacienteRegistrado()).isFalse();
            assertThat(c.nombre()).isEqualTo("Luis");
        });
        assertThatThrownBy(() -> service.cliente("XXXX000000HDFXXX00"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void masDeUnaDosisDeLaMismaVacunaSeRechaza() {
        assertThatThrownBy(() -> service.cobrar(venta(curp("GOLM900515MDFNPR05"), producto(14, 1), producto(14, 1)),
                RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("una dosis");
    }

    @Test
    void laAplicacionDeVacunaSolaNoSeCobra() {
        assertThatThrownBy(() -> service.cobrar(venta(null, servicio(1, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("al cobrar la vacuna");
    }

    @Test
    void sinVacunasNoSeRegistraAplicacion() {
        service.cobrar(venta(null, producto(1, 1)), RECEPCION);

        verify(aplicacionVacunaRepository, never()).save(any());
    }

    @Test
    void elCostoTotalDeUnaVacunaIncluyeLaAplicacion() {
        when(productoRepository.findByIdTipoProducto_TipoProductoOrderByNombre("Vacuna")).thenReturn(List.of(vacuna));

        assertThat(service.vacunas()).singleElement().satisfies(v -> {
            assertThat(v.costoTotal()).isEqualByComparingTo("400.00");
            assertThat(v.disponibles()).isEqualTo(19);
        });
    }

    // ---------- Estudios (5e) ----------

    @Test
    void unEstudioSinCurpSeRechaza() {
        assertThatThrownBy(() -> service.cobrar(venta(null, servicio(8, 1)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("requieren la CURP");
    }

    @Test
    void elEstudioSeCobraYQuedaPorRealizar() {
        List<Venta> guardadas = capturarVentas();
        ArgumentCaptor<Estudio> estudio = ArgumentCaptor.forClass(Estudio.class);

        service.cobrar(venta(curp("GOLM900515MDFNPR05"), servicio(8, 1)), RECEPCION);

        assertThat(guardadas).singleElement().satisfies(v -> {
            assertThat(v.getIdServicio()).isSameAs(rayosX);
            assertThat(v.getSubtotal()).isEqualByComparingTo("500.00");
            assertThat(v.getCurp()).isEqualTo("GOLM900515MDFNPR05");
        });
        verify(estudioRepository).save(estudio.capture());
        assertThat(estudio.getValue().getEstado()).isEqualTo('P');
        assertThat(estudio.getValue().getCurp()).isEqualTo("GOLM900515MDFNPR05");
        assertThat(estudio.getValue().getCorreo()).isEqualTo("maria@correo.com");
        assertThat(estudio.getValue().getIdServicio()).isSameAs(rayosX);
        assertThat(estudio.getValue().getIdVenta()).isSameAs(guardadas.getFirst());
    }

    @Test
    void elEstudioDeAlguienSinRegistroGuardaElCorreoQueDio() {
        ArgumentCaptor<Estudio> estudio = ArgumentCaptor.forClass(Estudio.class);
        ClienteRequest luis = new ClienteRequest("Luis", "Ortega", null, "5598765432", "OEPL950310HDFRNS07",
                "luis@correo.com");

        service.cobrar(venta(luis, servicio(8, 1)), RECEPCION);

        verify(estudioRepository).save(estudio.capture());
        assertThat(estudio.getValue().getCurp()).isEqualTo("OEPL950310HDFRNS07");
        assertThat(estudio.getValue().getCorreo()).isEqualTo("luis@correo.com");
    }

    @Test
    void dosVecesElMismoEstudioEnUnCobroSeRechaza() {
        assertThatThrownBy(() -> service.cobrar(venta(curp("GOLM900515MDFNPR05"), servicio(8, 2)), RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("un estudio");
    }

    @Test
    void unaCuracionNoCreaEstudio() {
        service.cobrar(venta(null, servicio(2, 1)), RECEPCION);

        verify(estudioRepository, never()).save(any());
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
        ClienteRequest cliente = new ClienteRequest(" Mario ", "Estrada", "", null, "golm900515mdfnpr05", null);

        service.cobrar(venta(cliente, producto(1, 1), servicio(2, 1)), RECEPCION);

        assertThat(guardadas).allSatisfy(v -> {
            assertThat(v.getNombre()).isEqualTo("Mario");
            assertThat(v.getApeMat()).isNull();
            assertThat(v.getCurp()).isEqualTo("GOLM900515MDFNPR05");
        });
    }

    @Test
    void unClienteSinDatosEsPublicoGeneral() {
        assertThat(CajaService.limpiar(new ClienteRequest(" ", "", null, null, null, " "))).isNull();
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

    private static ClienteRequest curp(String curp) {
        return new ClienteRequest(null, null, null, null, curp, null);
    }

    private static Paciente paciente(String curp, java.time.LocalDate baja) {
        Usuario u = new Usuario();
        u.setNombre("María Fernanda");
        u.setApePat("González");
        u.setApeMat("López");
        Paciente p = new Paciente();
        p.setCurp(curp);
        p.setIdUsuario(u);
        p.setTelefono("5512345678");
        p.setCorreo("maria@correo.com");
        p.setFBaja(baja);
        return p;
    }

    private static LoteProductoRepository.LoteUsado loteUsado(int idLote) {
        return new LoteProductoRepository.LoteUsado() {
            public Integer getIdLote() { return idLote; }
            public String getLote() { return "FLU-2604"; }
            public java.time.LocalDate getFCaducidad() { return java.time.LocalDate.now().plusMonths(4); }
            public Integer getCantidad() { return 1; }
        };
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
