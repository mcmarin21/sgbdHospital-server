# Fase 5b: Almacén (diseño corto)

**Por qué:** RF 1.2.4 y reglas 1.1.4. La recepción registra productos, pide surtido cuando hay 15 piezas o
menos, recibe lo surtido ya verificado y da de baja productos (venta, anomalía, caducidad) dejando registro de
tipo, fecha y hora, y usuario. El usuario pidió avanzar; las decisiones de abajo son de Claude.

## BD
- `lote_producto` (producto, código de lote, caducidad opcional, existencias, fecha de recepción). Las reglas 1.1.4
  piden lote y caducidad, y la 5d necesita el lote de cada vacuna aplicada. Lote único por producto.
- `producto.existencias` pasa a ser la suma de sus lotes: la mantiene el trigger `tr_lote_producto_existencias`.
- `solicitud_surtido` (producto, cantidad, estado P pendiente / R recibida / C cancelada, quién pidió, quién
  recibió, lote creado). Así se puede verificar "la cantidad sea la solicitada".
- `baja_producto` (lote, cantidad, tipo V venta / A anomalía / C caducidad, fecha y hora, usuario).
- `sp_baja_lote @id_lote, @cantidad, @tipo, @id_usuario`: baja de un lote concreto (anomalía o caducidad).
- `sp_descontar_producto @id_producto, @cantidad, @id_usuario`: baja por venta repartida entre lotes no caducados,
  primero los que caducan antes. Se usará en farmacia (5c) y vacunas (5d); aquí solo se crea y se prueba en SQL.
- Vistas `vw_inventario` (existencias, alerta <= 15, solicitud pendiente, lotes caducados) y `vw_bajas_producto`.
- `Migracion_5b.sql`: crea las tablas y un lote "INICIAL" (sin caducidad) por cada producto con existencias.

## Servidor: `/v1/almacen/**` (RECEPCIONISTA; las consultas GET también ADMINISTRADOR)
- Productos: lista (filtro por tipo y solo alertas), alta (sin existencias), cambio de nombre/precio/fabricante, lotes.
- Surtido: pedir, listar, recibir (lote, caducidad, cantidad), cancelar.
- Bajas: de un lote por anomalía o caducidad; lista de bajas por fechas; lista de lotes caducados con existencias.

## Reglas decididas (por Claude)
- Solo se pide surtido si el producto tiene 15 piezas o menos y no tiene otra solicitud pendiente.
- Al recibir: la cantidad debe ser igual a la solicitada; medicamentos y vacunas exigen caducidad y debe ser
  posterior a hoy (insumos: opcional, y si viene también posterior a hoy). Si el lote ya existe para ese producto
  con la misma caducidad se suma; con otra caducidad se rechaza.
- Baja por caducidad solo de lotes ya caducados; baja por anomalía en cualquier momento; nunca más de lo que hay.
- Las existencias cuentan todas las piezas físicas (también caducadas hasta que se den de baja en el chequeo mensual);
  la venta nunca toma lotes caducados.
- Nombre de producto único (sin distinguir mayúsculas).

## Fuera de alcance
Venta y tique (5c), aplicación de vacunas (5d).
