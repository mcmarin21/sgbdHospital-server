package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.sql.Timestamp;

/** RF 1.2.9. La llena el trigger tr_cita_bitacoras; la app solo la consulta. */
@NoArgsConstructor
@Getter
@Immutable
@Entity
@Table(name = "bitacora_estatus_cita", schema = "dbo")
public class BitacoraEstatusCita {
    @Id
    @Column(name = "id_bitacora", nullable = false)
    private Integer id;

    @Column(name = "id_cita", nullable = false)
    private Integer idCita;

    @Column(name = "f_movimiento", nullable = false)
    private Timestamp fMovimiento;

    @Column(name = "estatus", nullable = false, length = 30)
    private String estatus;

    @Column(name = "estatus_anterior", length = 30)
    private String estatusAnterior;

    @Column(name = "fecha_cita", nullable = false)
    private Timestamp fechaCita;

    @Column(name = "especialidad", nullable = false, length = 20)
    private String especialidad;

    @Column(name = "costo", nullable = false, precision = 10, scale = 2)
    private BigDecimal costo;

    @Column(name = "politica_cancelacion", length = 150)
    private String politicaCancelacion;

    @Column(name = "monto_devuelto", precision = 10, scale = 2)
    private BigDecimal montoDevuelto;

    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Column(name = "realizado_por", nullable = false, length = 200)
    private String realizadoPor;
}
