package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.sql.Timestamp;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "linea_pago", schema = "dbo")
public class LineaPago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_linea_pago", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cita", nullable = false)
    private Cita idCita;

    @Column(name = "importe", nullable = false, precision = 18)
    private BigDecimal importe;

    @Column(name = "monto_reembolsado", precision = 18)
    private BigDecimal montoReembolsado;

    @Column(name = "estado", nullable = false)
    private Character estado;

    @Column(name = "f_expedicion", nullable = false)
    private Timestamp fExpedicion;

    @Column(name = "f_vencimiento", nullable = false)
    private Timestamp fVencimiento;

    @Column(name = "f_pago")
    private Timestamp fPago;

    @Column(name = "f_reembolso")
    private Timestamp fReembolso;


}