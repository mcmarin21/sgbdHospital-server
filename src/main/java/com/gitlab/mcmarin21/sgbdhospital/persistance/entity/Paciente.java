package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "paciente", schema = "dbo", uniqueConstraints = {@UniqueConstraint(name = "UC_paciente_usuario",
        columnNames = {"id_usuario"})})
public class Paciente {
    @Id
    @Column(name = "curp", nullable = false, length = 18)
    private String curp;

    @OneToOne(optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario idUsuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_direccion", nullable = false)
    private Direccion idDireccion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_motivo_baja", nullable = false)
    private MotivoBaja idMotivoBaja;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tipo_sangre", nullable = false)
    private TipoSangre idTipoSangre;

    @Column(name = "f_nac", nullable = false)
    private LocalDate fNac;

    @Column(name = "tutor", length = 150)
    private String tutor;

    @Column(name = "telefono", nullable = false, length = 15)
    private String telefono;

    @Column(name = "correo", nullable = false, length = 100)
    private String correo;

    @Column(name = "f_baja")
    private LocalDate fBaja;

    @ManyToMany(mappedBy = "pacientes")
    private Set<Alergia> alergias = new LinkedHashSet<>();

    @OneToMany(mappedBy = "curp")
    private Set<Cita> citas = new LinkedHashSet<>();

    @ManyToMany(mappedBy = "pacientes")
    private Set<EnfermedadCronica> enfermedadCronicas = new LinkedHashSet<>();


}