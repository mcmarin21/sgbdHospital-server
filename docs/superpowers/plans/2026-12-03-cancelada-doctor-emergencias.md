# Cancelada Doctor y emergencias Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** La recepción cancela citas en representación del doctor y registra emergencias aprobadas (estatus "Cancelada Doctor", reembolso 100 %, correo al paciente).

**Architecture:** Un procedimiento `dbo.sp_cancelar_citas_doctor` hace los cambios y devuelve las citas afectadas; el servidor valida, lo llama vía `CitaRepository` y avisa a cada paciente.

**Tech Stack:** SQL Server (T-SQL), Spring Boot 4, Spring Data JPA, JUnit 5 + Mockito.

**Spec:** `docs/superpowers/specs/2026-12-03-cancelada-doctor-emergencias-design.md`

## Global Constraints
- Estados: `'Pago pendiente'`, `'Pagada'`, `'Cancelada Doctor'`, `'En atención'`; línea: `P`, `G`, `R`, `C`.
- La línea de pago se actualiza ANTES que la cita (el trigger `tr_cita_bitacoras` lee el reembolso).
- El usuario hace los commits: no se hace commit; al final se sugieren los comandos.
- Pruebas de BD solo en `Hospital_Pruebas` (nunca en `Hospital`).

## Review Focus
- Emergencia sin citas pendientes hoy → 200 con lista vacía, sin correos.
- Cédula inexistente en emergencia → 404.
- Cita "En atención" o de otro día no se toca en emergencia.
- Paciente intentando `origen = DOCTOR` → 403.
- Cita ya iniciada o en estado final con `origen = DOCTOR` → 400 (`OperacionNoPermitidaException`).

---

### Task 1: Procedimiento SQL

**Files:** Modify `../sgbdHospital-bd/Procedimientos.sql` (al final).

**Produces:** `dbo.sp_cancelar_citas_doctor @cedula VARCHAR(8), @id_cita INT = NULL` → result set
`idCita, fecha, curp, correo, nombrePaciente, especialidad, montoReembolsado`.

- [ ] Con `@id_cita`: esa cita si es del doctor, está en Pago pendiente/Pagada y `fecha > GETDATE()`. Sin `@id_cita`: citas del doctor con `CAST(fecha AS DATE) = CAST(GETDATE() AS DATE)` en Pago pendiente/Pagada.
- [ ] Líneas: `G` → `R`, `monto_reembolsado = importe`, `f_reembolso = GETDATE()`; `P` → `C`. Luego cita → Cancelada Doctor (OUTPUT a tabla variable).
- [ ] Verificar en `Hospital_Pruebas`: emergencia sobre un doctor con cita pagada hoy, otra pendiente hoy, una en atención y una de mañana → solo las dos primeras cambian; la bitácora registra la política de 100 %.

### Task 2: Servidor

**Files:** `CitaRepository`, `CancelacionCitaRequest`, `CitaService`, `CitaController`, `DoctorController`, `SeguridadConfig`, `NotificacionService`; nuevo DTO `CitaCanceladaResponse`; tests en `CitaServiceTest`.

**Interfaces:**
- `CitaRepository.cancelarCitaPorDoctor(String cedula, Integer idCita)` y `cancelarCitasDelDiaPorDoctor(String cedula)` → `List<CitaCanceladaDoctor>` (proyección con los campos del procedimiento).
- `CancelacionCitaRequest(String curp, OrigenCancelacion origen)` + constructor `(String curp)`; `enum OrigenCancelacion { PACIENTE, DOCTOR }`.
- `CitaService.cancelarPorDoctor(Integer idCita, String curp) : CitaResponse` (refresca la cita tras el procedimiento).
- `CitaService.emergenciaDoctor(String cedula) : List<CitaCanceladaResponse>`.
- `NotificacionService.canceladaPorDoctor(CitaRepository.CitaCanceladaDoctor c)`.
- `POST /v1/doctor/{cedula}/emergencia` solo RECEPCIONISTA; `origen = DOCTOR` solo RECEPCIONISTA (403 si no).

Tests (Mockito):
- [ ] `cancelarPorDoctorLlamaAlProcedimientoYAvisa` → verifica `cancelarCitaPorDoctor(CEDULA, 1)` y `canceladaPorDoctor`.
- [ ] `cancelarPorDoctorRechazaCitaAtendida` → `OperacionNoPermitidaException`, procedimiento nunca llamado.
- [ ] `emergenciaAvisaACadaPaciente` (2 citas → 2 avisos, respuesta de tamaño 2).
- [ ] `emergenciaDeDoctorInexistente` → `RecursoNoEncontradoException`.
- [ ] `./mvnw test` en verde.

### Task 3: Llenado.sql con fechas relativas

**Files:** `../sgbdHospital-bd/Llenado.sql` (secciones de sol_dias_inhabiles, citas, líneas de pago, recetas).

- [ ] Declarar `@hoy DATETIME = CAST(CAST(GETDATE() AS DATE) AS DATETIME)` y sustituir fechas fijas por `DATEADD(...)` conservando el sentido de cada fila (pasadas atendidas, cita 8 hoy en atención, pagada/pendiente a futuro, plazos de pago coherentes).
- [ ] Reconstruir `Hospital_Pruebas` con todos los scripts sin errores.

### Task 4: Verificación integral
- [ ] App contra `Hospital_Pruebas`: login recepcionista → emergencia → bitácora y correos en log; cancelación `origen = DOCTOR`; paciente con `origen = DOCTOR` → 403. PATCH de enfermedades crónicas en cita "En atención" sigue funcionando.
- [ ] Borrar `Hospital_Pruebas`.
