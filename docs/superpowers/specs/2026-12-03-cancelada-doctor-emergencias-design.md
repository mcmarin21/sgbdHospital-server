# Fase 4: Cancelada Doctor y emergencias (diseño corto)

**Por qué:** RF 1.2.2 y 1.1.8.1. La recepción cancela en representación del doctor (100 % de reembolso)
y registra emergencias aprobadas del doctor, que cancelan sus citas pendientes del día.

## Enfoques
- **A (elegido):** el doctor avisa por fuera; la recepción registra la emergencia ya aprobada. Sin tablas nuevas.
- B: solicitud del doctor en el sistema + aprobación de recepción. Descartado: más del doble de trabajo, el RF no lo exige.

## Diseño
- **BD:** `dbo.sp_cancelar_citas_doctor @cedula, @id_cita = NULL`.
  - Con `@id_cita`: solo esa cita (debe ser del doctor, en Pago pendiente o Pagada, aún no iniciada).
  - Sin `@id_cita`: todas las citas de hoy del doctor en Pago pendiente o Pagada (En atención no se toca).
  - Línea de pago: Pagada → `R`, monto = importe, `f_reembolso` = ahora; Por pagar → `C`.
  - La línea se actualiza antes que la cita (el trigger de bitácora lee el reembolso). Cita → "Cancelada Doctor".
  - Devuelve las citas afectadas (id, fecha, paciente, correo, especialidad, reembolso) para los correos.
- **Servidor:**
  - `CancelacionCitaRequest.origen` (`PACIENTE` por defecto | `DOCTOR`); `DOCTOR` solo con perfil recepcionista.
  - `POST /v1/doctor/{cedula}/emergencia` (recepcionista): llama al procedimiento sin cita; responde las citas canceladas.
  - Correo al paciente por cada cita (`NotificacionService`, canal log).
- **Llenado.sql:** fechas de citas, líneas de pago, recetas y solicitudes relativas a `GETDATE()`.
- **Enfermedades crónicas:** ya cubierto por el PATCH del historial; solo se verifica.

## Fuera de alcance
Cambio de turno y baja del doctor (fase 5; reutilizarán el procedimiento).
