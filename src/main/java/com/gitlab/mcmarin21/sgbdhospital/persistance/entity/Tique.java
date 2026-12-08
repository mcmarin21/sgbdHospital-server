package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "tique", schema = "dbo")
public class Tique {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tique", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_recepcionista", nullable = false)
    private Recepcionista idRecepcionista;

    @Column(name = "fecha", nullable = false)
    /** Fecha y hora del pago. */
    private LocalDateTime fecha;

    @ManyToMany
    @JoinTable(name = "tique_venta", schema = "dbo",
            joinColumns = @JoinColumn(name = "id_tique"),
            inverseJoinColumns = @JoinColumn(name = "id_venta"))
    private Set<Venta> ventas = new LinkedHashSet<>();


}