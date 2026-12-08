package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Pedido de surtido de un producto (RF 1.2.4). Estado: P pendiente, R recibida, C cancelada. */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "solicitud_surtido", schema = "dbo")
public class SolicitudSurtido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_producto", nullable = false)
    private Producto idProducto;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "estado", nullable = false)
    private Character estado;

    @Column(name = "f_solicitud", nullable = false)
    private LocalDateTime fSolicitud;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario idUsuario;

    @Column(name = "f_recepcion")
    private LocalDateTime fRecepcion;

    @ManyToOne
    @JoinColumn(name = "id_usuario_recibe")
    private Usuario idUsuarioRecibe;

    @ManyToOne
    @JoinColumn(name = "id_lote")
    private LoteProducto idLote;
}
