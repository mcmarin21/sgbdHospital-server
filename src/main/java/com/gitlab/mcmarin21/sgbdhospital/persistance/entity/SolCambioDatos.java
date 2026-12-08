package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Cambio de un dato sensible que pide un doctor o recepcionista; lo resuelve la administración. */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "sol_cambio_datos", schema = "dbo")
public class SolCambioDatos {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_empleado", nullable = false)
    private Empleado idEmpleado;

    @Column(name = "campo", nullable = false, length = 15)
    private String campo;

    @Column(name = "valor_nuevo", nullable = false, length = 50)
    private String valorNuevo;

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
