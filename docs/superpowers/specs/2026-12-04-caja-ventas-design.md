# Fase 5c: Caja y ventas (diseño corto)

**Por qué:** reglas 1.1.5 (farmacia), 1.1.6 (servicios extra), 1.1.7 (caja) y RF 1.2.5–1.2.7. La recepción cobra
productos de la farmacia y servicios, y cada pago genera un tique (folio, conceptos, cantidades, importes, total y
fecha de pago). La recepción consulta las operaciones realizadas. El usuario pidió avanzar; aprobó dejar vacunas y
estudios fuera y que de la inyección no se guarde receta ni medicamento (se revisa en ventanilla, no en el sistema).
Las demás decisiones son de Claude.

## Alcance
- Productos de farmacia: medicamentos e insumos, al público general (sin registro de paciente).
- Servicios: curación ($150) e inyección ($50), al público general.
- Un cobro = un tique con uno o más conceptos (productos y servicios mezclados).

## Fuera de alcance
- Vacunas (5d): el producto tipo Vacuna y el servicio "Aplicación de vacuna" no se cobran en caja; se cobrarán al
  registrar la aplicación (precio de la vacuna + $50).
- Estudios (fase propia): requieren paciente registrado, fecha de recolección, una sola recolección y destrucción.
- Pago de citas: ya existe con su línea de pago (`/v1/cita/{id}/pago`); no genera tique.
- Cancelación o devolución de ventas: las reglas no la piden.

## BD (`Migracion_5c.sql`, y los mismos cambios en `creacionBD.sql`)
- `venta.subtotal` pasa de `DECIMAL` (18,0: perdía centavos) a `DECIMAL(10,2)`.
- `tique.fecha` pasa de `DATE` a `DATETIME`: la fecha de pago con hora. Los tiques existentes quedan a las 00:00.
- CHECKs en `venta`: exactamente uno de `id_servicio` / `id_producto`; `cantidad > 0`; `subtotal >= 0`.
- `UNIQUE (id_venta)` en `tique_venta`: una venta pertenece a un solo tique.
- Vista `vw_tiques`: folio, fecha, recepcionista, ventanilla, número de conceptos y total.
- El descuento de inventario usa `sp_descontar_producto` (5b): baja por venta ('V') repartida entre lotes no
  caducados, primero los que caducan antes; si no alcanza, falla y se deshace todo el cobro.

## Servidor: `/v1/caja/**`
- `GET /v1/caja/servicio`: servicios que se cobran en caja (curación e inyección) con precio. RECEPCIONISTA.
- `POST /v1/caja/venta`: cobra y devuelve el tique. RECEPCIONISTA.
  Cuerpo: `cliente` opcional (nombre, apePat, apeMat, telefono, curp) y `conceptos` (uno o más:
  `idProducto` o `idServicio`, y `cantidad`).
- `GET /v1/caja/tique?desde&hasta`: operaciones realizadas (sin fechas, hoy). RECEPCIONISTA y ADMINISTRADOR.
- `GET /v1/caja/tique/{folio}`: el tique completo. RECEPCIONISTA y ADMINISTRADOR.

## Reglas decididas (por Claude)
- Los precios salen siempre del catálogo (`producto.precio`, `servicio.precio`); el cliente nunca manda importes.
  Importe = precio × cantidad; total = suma de importes.
- Cada concepto trae producto o servicio, no ambos. Si un producto o servicio se repite en el cobro, se suman las
  cantidades en un solo concepto.
- Se rechaza: producto tipo Vacuna, servicios que no sean curación o inyección, más piezas de las disponibles en
  lotes no caducados, y un cobro sin conceptos.
- El cliente es opcional (venta al público general). Si viene, se guarda en cada renglón de `venta`; si trae CURP,
  debe tener 18 caracteres alfanuméricos (no se exige que sea paciente).
- La recepcionista y su ventanilla salen de la sesión (`idEmpleado` → `recepcionista`); el usuario de la sesión
  queda como quien dio de baja las piezas.
- Folio = `id_tique`.
