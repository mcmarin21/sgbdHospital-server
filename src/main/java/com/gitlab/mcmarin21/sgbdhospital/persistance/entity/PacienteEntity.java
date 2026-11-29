package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

import java.sql.Date;
import java.util.Set;

@Entity(name = "Paciente")
public class PacienteEntity {

    @Id
    @Column(length = 18)
    private String CURP;

    @NotNull
    @OneToOne
    @JoinColumn(name = "idUsuario")
    private UsuarioEntity usuario;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idDireccion")
    private DireccionEntity direccion;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idMotivoBaja")
    private MotivoBajaEntity motivoBaja;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idTipoSangre")
    private TipoSangreEntity tipoSangre;

    @NotNull
    private Date fNac;

    @Length(max = 150)
    private String tutor;

    @NotNull
    @Length(max = 100)
    private String correo;

    private Date fBaja;

    @ManyToMany
    @JoinTable(
            name = "alergiaPaciente",
            joinColumns = @JoinColumn(name = "CURP"),
            inverseJoinColumns = @JoinColumn(name = "idAlergia")
    )
    private Set<AlergiaEntity> alergias;

    @ManyToMany
    @JoinTable(
            name = "enfermedadcPaciente",
            joinColumns = @JoinColumn(name = "CURP"),
            inverseJoinColumns = @JoinColumn(name = "idEnfermedadc")
    )
    private Set<EnfermedadCronicaEntity> enfermedadesC;
}
