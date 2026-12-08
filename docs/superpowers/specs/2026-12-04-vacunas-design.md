# Fase 5d: Aplicación de vacunas (diseño corto)

**Por qué:** reglas 1.1.6.1 y RF 1.2.5.1. Las vacunas solo se aplican a pacientes registrados, se pagan al
solicitarlas (precio de la vacuna + $50 del servicio de aplicación), se dan de baja del inventario por venta y se
registra paciente, vacuna, lote, fecha y hora. El usuario pidió seguir; las decisiones de abajo son de Claude.

## Cómo se cobra
La vacuna se cobra en caja, en el mismo `POST /v1/caja/venta` de la 5c: un concepto con la `claveProducto` de una
vacuna. Así un mismo tique puede llevar vacunas, medicamentos, curaciones e inyecciones. Por cada vacuna el sistema:
1. Exige `cliente.curp` de un paciente registrado y sin baja, y llena nombre y teléfono del cliente con los del
   paciente (lo que mande la recepción no se usa).
2. Cobra una dosis (cantidad 1; más dosis de la misma vacuna en un cobro se rechaza).
3. Agrega en automático el concepto "Aplicación de vacuna" con el precio del catálogo ($50).
4. Da de baja la dosis por venta (`sp_descontar_producto`: el lote no caducado que caduca primero) y registra la
   aplicación con ese lote, la fecha y hora del cobro y el usuario que la registró.

El servicio "Aplicación de vacuna" solo, sin vacuna, se sigue rechazando.

## BD (`Migracion_5d.sql`, y lo mismo en `creacionBD.sql`)
- `aplicacion_vacuna` (id, curp → paciente con ON UPDATE CASCADE, id_lote → lote_producto, id_venta → venta
  UNIQUE, f_aplicacion DATETIME, id_usuario → usuario).
- Vista `vw_vacunas_aplicadas`: paciente, vacuna, lote, caducidad del lote, fecha y hora, folio del tique y quién la
  registró.
- La migración registra la aplicación de las ventas de vacuna ya existentes que traen CURP (con el primer lote de la
  vacuna y la fecha del tique), para que el historial no quede vacío. `Llenado.sql` trae una aplicación de ejemplo.

## Servidor
- `GET /v1/caja/vacuna`: vacunas con dosis disponibles (sin caducar), precio, costo de aplicación y costo total.
  RECEPCIONISTA.
- `GET /v1/paciente/{curp}/vacuna`: vacunas aplicadas al paciente. PACIENTE (solo las suyas), RECEPCIONISTA,
  ADMINISTRADOR y DOCTOR.

## Fuera de alcance
- Enfermería como perfil del sistema: la recepción registra la aplicación al cobrar (el sistema no tiene perfil de
  enfermería).
- Esquemas de vacunación o dosis siguientes.
- Estudios (fase propia).
