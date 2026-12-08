package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BajaLoteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ProductoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RecepcionSurtidoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SurtidoResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Reglas del almacén (RF 1.2.4 y 1.1.4): surtido, recepción verificada y bajas de lotes. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AlmacenServiceTest {

    private static final int ID_USUARIO = 21;

    @Mock ProductoRepository productoRepository;
    @Mock TipoProductoRepository tipoProductoRepository;
    @Mock LoteProductoRepository loteProductoRepository;
    @Mock SolicitudSurtidoRepository solicitudSurtidoRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock EntityManager entityManager;
    @InjectMocks AlmacenService service;

    private Producto omeprazol;
    private Producto venda;

    @BeforeEach
    void datos() {
        omeprazol = producto(4, "Omeprazol 20 mg c/14 cápsulas", "Medicamento", 12);
        venda = producto(11, "Venda elástica 10 cm", "Insumo", 50);
        when(productoRepository.findById(4)).thenReturn(Optional.of(omeprazol));
        when(productoRepository.findById(11)).thenReturn(Optional.of(venda));
        when(usuarioRepository.getReferenceById(ID_USUARIO)).thenReturn(usuario());
        when(solicitudSurtidoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(loteProductoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(loteProductoRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---------- Surtido ----------

    @Test
    void noSePideSurtidoConMasDe15Piezas() {
        assertThatThrownBy(() -> service.solicitarSurtido(11, 30, ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("15");
    }

    @Test
    void noSePideSurtidoSiYaHayUnoPendiente() {
        when(solicitudSurtidoRepository.existsByIdProducto_IdAndEstado(4, 'P')).thenReturn(true);

        assertThatThrownBy(() -> service.solicitarSurtido(4, 50, ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void surtidoValidoQuedaPendiente() {
        SurtidoResponse r = service.solicitarSurtido(4, 50, ID_USUARIO);

        assertThat(r.estado()).isEqualTo("Pendiente");
        assertThat(r.cantidad()).isEqualTo(50);
    }

    // ---------- Recepción del surtido ----------

    @Test
    void recepcionConCantidadDistintaALaSolicitadaSeRechaza() {
        solicitud(omeprazol, 50);

        assertThatThrownBy(() -> service.recibirSurtido(1,
                new RecepcionSurtidoRequest("OME-2701", LocalDate.now().plusYears(1), 40), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("50");
        verify(loteProductoRepository, never()).save(any());
    }

    @Test
    void medicamentoSinCaducidadSeRechaza() {
        solicitud(omeprazol, 50);

        assertThatThrownBy(() -> service.recibirSurtido(1,
                new RecepcionSurtidoRequest("OME-2701", null, 50), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("caducidad");
    }

    @Test
    void productoCaducadoNoSeRecibe() {
        solicitud(omeprazol, 50);

        assertThatThrownBy(() -> service.recibirSurtido(1,
                new RecepcionSurtidoRequest("OME-2701", LocalDate.now(), 50), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void insumoSinCaducidadSeRecibe() {
        SolicitudSurtido s = solicitud(venda, 20);

        service.recibirSurtido(1, new RecepcionSurtidoRequest("VEN-0002", null, 20), ID_USUARIO);

        assertThat(s.getEstado()).isEqualTo('R');
        assertThat(s.getIdLote().getExistencias()).isEqualTo(20);
        assertThat(s.getIdLote().getFCaducidad()).isNull();
    }

    @Test
    void recepcionCreaLoteYMarcaRecibida() {
        SolicitudSurtido s = solicitud(omeprazol, 50);
        LocalDate caducidad = LocalDate.now().plusYears(1);

        service.recibirSurtido(1, new RecepcionSurtidoRequest("OME-2701", caducidad, 50), ID_USUARIO);

        assertThat(s.getEstado()).isEqualTo('R');
        assertThat(s.getFRecepcion()).isNotNull();
        assertThat(s.getIdLote().getLote()).isEqualTo("OME-2701");
        assertThat(s.getIdLote().getFCaducidad()).isEqualTo(caducidad);
        assertThat(s.getIdLote().getExistencias()).isEqualTo(50);
    }

    @Test
    void loteExistenteConLaMismaCaducidadSeSuma() {
        SolicitudSurtido s = solicitud(omeprazol, 50);
        LocalDate caducidad = LocalDate.now().plusYears(1);
        LoteProducto existente = lote(omeprazol, "OME-2701", caducidad, 12);
        when(loteProductoRepository.findByIdProducto_IdAndLoteIgnoreCase(4, "OME-2701")).thenReturn(Optional.of(existente));

        service.recibirSurtido(1, new RecepcionSurtidoRequest("OME-2701", caducidad, 50), ID_USUARIO);

        assertThat(existente.getExistencias()).isEqualTo(62);
        assertThat(s.getIdLote()).isSameAs(existente);
    }

    @Test
    void loteExistenteConOtraCaducidadSeRechaza() {
        solicitud(omeprazol, 50);
        LoteProducto existente = lote(omeprazol, "OME-2701", LocalDate.now().plusMonths(3), 12);
        when(loteProductoRepository.findByIdProducto_IdAndLoteIgnoreCase(4, "OME-2701")).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.recibirSurtido(1,
                new RecepcionSurtidoRequest("OME-2701", LocalDate.now().plusYears(1), 50), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class);
        assertThat(existente.getExistencias()).isEqualTo(12);
    }

    @Test
    void surtidoYaRecibidoNoSeVuelveARecibir() {
        solicitud(omeprazol, 50).setEstado('R');

        assertThatThrownBy(() -> service.recibirSurtido(1,
                new RecepcionSurtidoRequest("OME-2701", LocalDate.now().plusYears(1), 50), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    // ---------- Bajas ----------

    @Test
    void bajaPorCaducidadDeUnLoteVigenteSeRechaza() {
        lote(omeprazol, "OME-2605", LocalDate.now().plusMonths(6), 12);

        assertThatThrownBy(() -> service.darDeBajaLote(1,
                new BajaLoteRequest(2, BajaLoteRequest.Motivo.CADUCIDAD), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(loteProductoRepository, never()).darDeBaja(anyInt(), anyInt(), anyString(), anyInt());
    }

    @Test
    void bajaMayorALasExistenciasDelLoteSeRechaza() {
        lote(omeprazol, "OME-2605", LocalDate.now().plusMonths(6), 12);

        assertThatThrownBy(() -> service.darDeBajaLote(1,
                new BajaLoteRequest(13, BajaLoteRequest.Motivo.ANOMALIA), ID_USUARIO))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(loteProductoRepository, never()).darDeBaja(anyInt(), anyInt(), anyString(), anyInt());
    }

    @Test
    void bajaPorAnomaliaUsaElProcedimiento() {
        lote(omeprazol, "OME-2605", LocalDate.now().plusMonths(6), 12);
        when(loteProductoRepository.darDeBaja(1, 2, "A", ID_USUARIO)).thenReturn(7);
        when(loteProductoRepository.baja(7)).thenReturn(Optional.of(mock(LoteProductoRepository.BajaProducto.class)));

        service.darDeBajaLote(1, new BajaLoteRequest(2, BajaLoteRequest.Motivo.ANOMALIA), ID_USUARIO);

        verify(loteProductoRepository).darDeBaja(1, 2, "A", ID_USUARIO);
    }

    @Test
    void bajaPorCaducidadDeUnLoteCaducado() {
        lote(omeprazol, "OME-2501", LocalDate.now().minusDays(1), 3);
        when(loteProductoRepository.darDeBaja(1, 3, "C", ID_USUARIO)).thenReturn(8);
        when(loteProductoRepository.baja(8)).thenReturn(Optional.of(mock(LoteProductoRepository.BajaProducto.class)));

        service.darDeBajaLote(1, new BajaLoteRequest(3, BajaLoteRequest.Motivo.CADUCIDAD), ID_USUARIO);

        verify(loteProductoRepository).darDeBaja(1, 3, "C", ID_USUARIO);
    }

    // ---------- Catálogo ----------

    @Test
    void altaConNombreRepetidoSeRechaza() {
        when(productoRepository.existsByNombreIgnoreCase("Venda elástica 10 cm")).thenReturn(true);

        assertThatThrownBy(() -> service.altaProducto(
                new ProductoRequest("Venda elástica 10 cm", 2, new BigDecimal("30.00"), "Le Roy")))
                .isInstanceOf(RecursoDuplicadoException.class);
    }

    // ---------- Datos ----------

    private static Producto producto(int id, String nombre, String tipo, int existencias) {
        TipoProducto t = new TipoProducto();
        t.setTipoProducto(tipo);
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setIdTipoProducto(t);
        p.setExistencias(existencias);
        return p;
    }

    private static Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(ID_USUARIO);
        u.setNombre("Karla");
        u.setApePat("Domínguez");
        u.setApeMat("Silva");
        return u;
    }

    private SolicitudSurtido solicitud(Producto producto, int cantidad) {
        SolicitudSurtido s = new SolicitudSurtido();
        s.setId(1);
        s.setIdProducto(producto);
        s.setCantidad(cantidad);
        s.setEstado('P');
        s.setFSolicitud(LocalDateTime.now().minusDays(1));
        s.setIdUsuario(usuario());
        when(solicitudSurtidoRepository.findById(1)).thenReturn(Optional.of(s));
        return s;
    }

    private LoteProducto lote(Producto producto, String codigo, LocalDate caducidad, int existencias) {
        LoteProducto l = new LoteProducto();
        l.setId(1);
        l.setIdProducto(producto);
        l.setLote(codigo);
        l.setFCaducidad(caducidad);
        l.setExistencias(existencias);
        when(loteProductoRepository.findById(1)).thenReturn(Optional.of(l));
        return l;
    }
}
