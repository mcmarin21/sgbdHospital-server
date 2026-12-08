package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import com.gitlab.mcmarin21.sgbdhospital.persistance.converter.TipoEmpleadoConverter;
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
@Table(name = "empleado", schema = "dbo", uniqueConstraints = {@UniqueConstraint(name = "UC_empleado_usuario",
        columnNames = {"id_usuario"})})
public class Empleado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_empleado", nullable = false)
    private Integer id;

    @OneToOne(optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario idUsuario;

    @Column(name = "f_contratacion", nullable = false)
    private LocalDate fContratacion;

    @Column(name = "curp_empl", nullable = false, length = 18)
    private String curpEmpl;

    @Column(name = "f_nac", nullable = false)
    private LocalDate fNac;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @Convert(converter = TipoEmpleadoConverter.class)
    @Column(name = "tipo_empleado", nullable = false, columnDefinition = "tinyint")
    private TipoEmpleado tipoEmpleado;

    @OneToOne(mappedBy = "idEmpleado")
    private Administrador administrador;

    @OneToOne(mappedBy = "idEmpleado")
    private Doctor doctor;

    @OneToMany(mappedBy = "idEmpleado")
    private Set<HorarioEmpleado> horarioEmpleados = new LinkedHashSet<>();

    @OneToOne(mappedBy = "idEmpleado")
    private Recepcionista recepcionista;

    @OneToMany(mappedBy = "idEmpleado")
    private Set<SolDiasInhabile> solDiasInhabiles = new LinkedHashSet<>();


}