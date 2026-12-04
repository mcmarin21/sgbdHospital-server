# Fase 5a: Administración y empleados (diseño corto)

**Por qué:** RF 1.1.8 y 1.2.8 (empleados, doctores, recepcionistas, administración) y la corrección
pendiente de la fase 4: la emergencia la solicita el doctor en el sistema y la recepción la aprueba o rechaza.
El usuario pidió avanzar sin preguntas; todas las decisiones de abajo son de Claude.

## BD (creacionBD.sql, Procedimientos.sql, Triggers.sql, Llenado.sql)
- `empleado.f_nac DATE NOT NULL` (RF: alta con fecha de nacimiento). Llenado la toma de la CURP.
- `sol_cambio_datos`: una fila por dato (`campo`, `valor_nuevo`), estado P/A/R, quién resolvió y cuándo.
  Campos: nombre, ape_pat, ape_mat, curp, f_nac, cedula, especialidad, consultorio (doctor), ventanilla (recepción).
  El número de empleado nunca se edita. Decisión del equipo (2026-12-03, opción A): aunque el RF 1.2.8.1 lo lista
  entre los datos que se cambian con aprobación, es `id_empleado` (IDENTITY, llave primaria y usuario de login),
  lo asigna el sistema como folio y no se modifica.
- `sol_emergencia`: doctor, fecha (hoy), motivo, estado P/A/R, recepcionista que resolvió.
- FKs a `paciente.curp` y `doctor.cedula_profesional` con `ON UPDATE CASCADE` para poder corregir CURP y cédula.
  Las bitácoras guardan el valor viejo (son registro histórico).
- `sp_cancelar_citas_doctor` gana `@motivo`: CITA (con `@id_cita`), EMERGENCIA (hoy), BAJA (todas las
  pendientes futuras), TURNO (pendientes futuras fuera de su horario activo). Siempre "Cancelada Doctor" con 100 %.
- `sp_cambiar_turno_empleado @id_empleado, @turno`: desactiva su horario, activa el del nuevo turno (L-V) y,
  si es doctor, cancela con motivo TURNO. Devuelve las citas canceladas.
- `sp_baja_empleado @id_empleado`: `activo = 0`, horario inactivo; si es doctor cancela con motivo BAJA.
- `sp_aplicar_cambio_datos @id_solicitud`: aplica el dato aprobado (incluye CURP/cédula por cascada).
- Trigger `tr_paciente_baja_administracion`: cuando un paciente queda dado de baja por un motivo distinto
  de "Baja voluntaria", cancela sus citas pendientes sin devolución. El trigger de 5 faltas solo marca la baja.

## Servidor
- `/v1/admin/**` (ADMINISTRADOR): alta de doctor y recepcionista, lista de empleados, baja de empleado,
  cambio de turno, solicitudes de cambio de datos (lista y resolución), vacaciones (lista y resolución),
  corrección de datos del paciente (CURP, nombre, f_nac) y baja permanente del paciente con motivo.
- Doctor/recepcionista: `POST/GET /v1/empleado/solicitud-cambio` (sus solicitudes).
- Doctor: `POST/GET /v1/doctor/vacaciones`, `POST /v1/doctor/emergencia`.
- Recepción: `GET /v1/emergencia`, `POST /v1/emergencia/{id}/resolucion`; se quita `POST /v1/doctor/{cedula}/emergencia`.
- Recepción y administración: `GET /v1/doctor` y `GET /v1/paciente?busqueda=`.
- Avisos por correo: al doctor/recepcionista cuando se resuelve su solicitud; a los pacientes por cada cita cancelada.

## Reglas decididas (por Claude)
- Cambio de turno: lo hace directamente la administración (su acción es la aprobación).
- Vacaciones: inicio entre 1 y 5 meses desde hoy, sin citas pendientes en el periodo, sin traslape con otra
  solicitud pendiente o aprobada. Al aprobar se vuelve a revisar que no haya citas pendientes (si las hay, 409).
- Emergencia: se aprueba solo el mismo día; al aprobar se cancelan las citas pendientes de hoy.
- Cambio de especialidad con citas pendientes: no se aprueba (409). Consultorio único por turno entre doctores
  activos; ventanilla única por turno entre recepcionistas activos; CURP única entre empleados activos.
- Un administrador no puede darse de baja a sí mismo. No hay alta de administradores (el RF no la pide).
- Baja de paciente por administración: motivos "Situación legal" o "Fallecimiento"; citas pendientes sin devolución.

## Fuera de alcance
Almacén, farmacia, servicios y caja (5b-5d); SMTP real (6).
