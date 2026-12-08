package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Estudio de una persona (reglas 1.1.6.4): P por realizar, R listo para recoger, E entregado, D destruido. La persona
 * se identifica por CURP y no tiene que ser paciente registrado (su nombre está en el renglón de venta).
 */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "estudio", schema = "dbo")
public class Estudio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estudio", nullable = false)
    private Integer id;

    @Column(name = "curp", nullable = false, length = 18)
    private String curp;

    /** Para avisar que los resultados están listos: el del paciente registrado o el que dio la persona. */
    @Column(name = "correo", length = 100)
    private String correo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_servicio", nullable = false)
    private Servicio idServicio;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_venta", nullable = false, unique = true)
    private Venta idVenta;

    @Column(name = "estado", nullable = false)
    private Character estado;

    @Column(name = "f_solicitud", nullable = false)
    private LocalDateTime fSolicitud;

    @ManyToOne
    @JoinColumn(name = "cedula_profesional")
    private Doctor cedulaProfesional;

    @Column(name = "f_realizacion")
    private LocalDateTime fRealizacion;

    @Column(name = "f_disponible")
    private LocalDate fDisponible;

    @Column(name = "f_limite")
    private LocalDate fLimite;

    @Column(name = "f_entrega")
    private LocalDateTime fEntrega;

    @ManyToOne
    @JoinColumn(name = "id_usuario_entrega")
    private Usuario idUsuarioEntrega;

    @Column(name = "f_destruccion")
    private LocalDateTime fDestruccion;
}
