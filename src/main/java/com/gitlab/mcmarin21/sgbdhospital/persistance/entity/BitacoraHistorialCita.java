package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;

/** RF 1.2.10. La llena el trigger tr_cita_bitacoras al pasar una cita a Atendida o No acudió. */
@NoArgsConstructor
@Getter
@Immutable
@Entity
@Table(name = "bitacora_historial_cita", schema = "dbo")
public class BitacoraHistorialCita {
    @Id
    @Column(name = "id_bitacora", nullable = false)
    private Integer id;

    @Column(name = "id_historial")
    private Integer idHistorial;

    @Column(name = "id_cita", nullable = false)
    private Integer idCita;

    @Column(name = "f_movimiento", nullable = false)
    private Timestamp fMovimiento;

    @Column(name = "fecha_cita", nullable = false)
    private LocalDate fechaCita;

    @Column(name = "hora_cita", nullable = false)
    private LocalTime horaCita;

    @Column(name = "curp", nullable = false, length = 18)
    private String curp;

    @Column(name = "nombre_paciente", nullable = false, length = 152)
    private String nombrePaciente;

    @Column(name = "id_receta")
    private Integer idReceta;

    @Column(name = "cedula_profesional", nullable = false, length = 8)
    private String cedulaProfesional;

    @Column(name = "nombre_doctor", nullable = false, length = 152)
    private String nombreDoctor;

    @Column(name = "estatus", nullable = false, length = 30)
    private String estatus;

    @Column(name = "especialidad", nullable = false, length = 20)
    private String especialidad;

    @Column(name = "piso", nullable = false)
    private Integer piso;

    @Column(name = "consultorio", nullable = false)
    private Integer consultorio;

    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Column(name = "realizado_por", nullable = false, length = 200)
    private String realizadoPor;
}
