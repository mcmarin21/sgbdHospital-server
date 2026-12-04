package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Emergencia que notifica un doctor; la recepción la aprueba (cancela sus citas de hoy) o la rechaza. */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "sol_emergencia", schema = "dbo")
public class SolEmergencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_empleado", nullable = false)
    private Empleado idEmpleado;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "motivo", nullable = false, length = 200)
    private String motivo;

    /** P = pendiente, A = aprobada, R = rechazada. */
    @Column(name = "estado", nullable = false)
    private Character estado;

    @Column(name = "f_solicitud", nullable = false)
    private LocalDateTime fSolicitud;

    @ManyToOne
    @JoinColumn(name = "id_resolvio")
    private Empleado idResolvio;

    @Column(name = "f_resolucion")
    private LocalDateTime fResolucion;
}
