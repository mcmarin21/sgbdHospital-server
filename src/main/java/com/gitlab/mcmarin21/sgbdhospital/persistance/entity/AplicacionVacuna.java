package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Vacuna aplicada a una persona (reglas 1.1.6.1): se identifica por CURP y no tiene que ser paciente registrado (su
 * nombre y teléfono están en el renglón de venta). La vacuna se conoce por su lote.
 */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "aplicacion_vacuna", schema = "dbo")
public class AplicacionVacuna {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_aplicacion", nullable = false)
    private Integer id;

    @Column(name = "curp", nullable = false, length = 18)
    private String curp;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_lote", nullable = false)
    private LoteProducto idLote;

    /** El renglón de la venta de la vacuna (el de la aplicación es otro renglón del mismo tique). */
    @OneToOne(optional = false)
    @JoinColumn(name = "id_venta", nullable = false, unique = true)
    private Venta idVenta;

    @Column(name = "f_aplicacion", nullable = false)
    private LocalDateTime fAplicacion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario idUsuario;
}
