# Fase 5e: Estudios (diseño corto)

**Por qué:** reglas 1.1.6.4 y RF 1.2.5.4. Los estudios solo se ofrecen a pacientes registrados y se cobran según el
catálogo al solicitarlos. Solo un doctor registra que se realizó el estudio; se registra desde qué fecha se pueden
recoger los resultados y se avisa al paciente. Se recogen una sola vez, dentro de los 7 días hábiles siguientes a esa
fecha; si no se recogen, el estudio se marca como destruido. El usuario pidió seguir; las decisiones de abajo son de
Claude.

## Ciclo de un estudio
| Estado | Cuándo |
|---|---|
| P Por realizar | La recepción lo cobra en caja |
| R Listo para recoger | Un doctor registra que lo realizó y desde qué fecha se recoge; se avisa al paciente |
| E Entregado | La recepción entrega los resultados, dentro del plazo |
| D Destruido | Pasó el plazo sin recogerlos (tarea automática diaria, o al intentar entregarlos tarde) |

## Cobro
En el mismo `POST /v1/caja/venta`: un concepto con el `idServicio` de un estudio (tipo de servicio "Estudio"). Igual que
las vacunas: exige `cliente.curp` de un paciente registrado y sin baja (los datos del cliente salen del paciente), una
sola unidad por estudio en cada cobro, y crea el estudio en estado P ligado a su renglón de venta.

## BD (`Migracion_5e.sql`, y lo mismo en `creacionBD.sql`)
- `estudio` (id, curp → paciente y cedula_profesional → doctor, ambos ON UPDATE CASCADE; id_servicio; id_venta
  UNIQUE; estado P/R/E/D; f_solicitud; f_realizacion; f_disponible; f_limite; f_entrega; id_usuario_entrega;
  f_destruccion). CHECK: `f_limite >= f_disponible`.
- `f_sumar_dias_habiles(@fecha, @dias)`: suma días de lunes a viernes. `f_limite = f_sumar_dias_habiles(f_disponible, 7)`.
  Los días festivos no se cuentan como inhábiles: el sistema no tiene un calendario de festivos.
- `sp_destruir_estudios_vencidos`: pasa a D los estudios R cuyo `f_limite` ya pasó; devuelve cuántos.
- Vista `vw_estudios`: paciente, estudio, estado, fechas, doctor que lo realizó, folio del tique.
- La migración crea en estado P los estudios ya cobrados (ventas de estudio con CURP de un paciente). `Llenado.sql`
  trae un estudio listo para recoger y uno entregado.

## Servidor
- `GET /v1/estudio?estado&curp`: lista (sin filtros, los por realizar y listos). RECEPCIONISTA, DOCTOR, ADMINISTRADOR.
- `POST /v1/estudio/{id}/realizacion` `{fDisponible}`: solo DOCTOR; el estudio debe estar P y la fecha ser hoy o
  posterior. Guarda la cédula del doctor de la sesión y avisa al paciente por correo (canal de log, como los demás).
- `POST /v1/estudio/{id}/entrega`: RECEPCIONISTA; el estudio debe estar R y hoy entre `f_disponible` y `f_limite`.
  Antes de `f_disponible` se rechaza; después de `f_limite` se marca destruido y se rechaza.
- `GET /v1/paciente/{curp}/estudio`: el propio paciente, recepción, administración y doctores.
- Tarea diaria (y al arrancar) que ejecuta `sp_destruir_estudios_vencidos`; se apaga con
  `hospital.tareas.habilitadas=false` como las demás.

## Fuera de alcance
- Subir o guardar los resultados del estudio (el sistema solo lleva el registro).
- Calendario de días festivos.
