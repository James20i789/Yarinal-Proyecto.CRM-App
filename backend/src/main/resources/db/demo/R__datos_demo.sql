-- =============================================================================
-- Datos repetibles de demostracion (activos unicamente con el perfil 'demo')
-- Clave demo de todos los usuarios semilla: YarinalDemo2026!
-- =============================================================================

INSERT INTO parametro_sistema (clave, valor, tipo, descripcion)
VALUES
    ('demo.modo_activo', 'true', 'BOOLEANO', 'Indica que los datos semilla de demostracion estan cargados')
ON DUPLICATE KEY UPDATE
    valor = VALUES(valor),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO usuario (username, email, password_hash, nombre_completo, telefono, activo)
VALUES
    ('admin',      'admin@yarinal.pe',      '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Carlos Mendoza (Admin)',        '+51999000111', 1),
    ('gerente',    'gerente@yarinal.pe',    '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Lucia Paredes (Gerencia)',      '+51999000112', 1),
    ('vendedor',   'vendedor@yarinal.pe',   '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Diego Quispe (Ventas)',         '+51999000113', 1),
    ('almacenero', 'almacen@yarinal.pe',    '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Rosa Huaman (Almacen)',         '+51999000114', 1),
    ('compras',    'compras@yarinal.pe',    '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Jorge Salazar (Compras)',       '+51999000115', 1),
    ('soporte',    'soporte@yarinal.pe',    '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Valeria Rojas (Postventa)',     '+51999000116', 1),
    ('lectura',    'auditor@yarinal.pe',    '$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW', 'Fernando Castro (Solo Lectura)','+51999000117', 1)
ON DUPLICATE KEY UPDATE
    nombre_completo = VALUES(nombre_completo),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT IGNORE INTO usuario_rol (usuario_id, rol_id)
SELECT u.id, r.id FROM usuario u JOIN rol r ON (
    (u.username = 'admin'      AND r.codigo = 'ADMIN') OR
    (u.username = 'gerente'    AND r.codigo = 'GERENTE_VENTAS') OR
    (u.username = 'vendedor'   AND r.codigo = 'VENDEDOR') OR
    (u.username = 'almacenero' AND r.codigo = 'ALMACENERO') OR
    (u.username = 'compras'    AND r.codigo = 'COMPRAS') OR
    (u.username = 'soporte'    AND r.codigo = 'SOPORTE') OR
    (u.username = 'lectura'    AND r.codigo = 'SOLO_LECTURA')
);

INSERT INTO equipo (nombre, descripcion, activo)
VALUES
    ('Equipo Comercial Lima', 'Ejecutivos de captacion y cierre corporativo', 1),
    ('Mesa Postventa SLA',    'Atencion y resolucion de incidencias de clientes', 1)
ON DUPLICATE KEY UPDATE
    descripcion = VALUES(descripcion),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT IGNORE INTO equipo_miembro (equipo_id, usuario_id, es_lider, orden)
SELECT e.id, u.id, CASE WHEN u.username = 'gerente' THEN 1 ELSE 0 END,
       CASE WHEN u.username = 'gerente' THEN 1 ELSE 2 END
FROM equipo e
JOIN usuario u ON u.username IN ('gerente', 'vendedor')
WHERE e.nombre = 'Equipo Comercial Lima';

INSERT IGNORE INTO equipo_miembro (equipo_id, usuario_id, es_lider, orden)
SELECT e.id, u.id, 1, 1
FROM equipo e
JOIN usuario u ON u.username = 'soporte'
WHERE e.nombre = 'Mesa Postventa SLA';

-- =============================================================================
-- Semilla M2 CRM Core (etiquetas, propiedades dinamicas, empresas y contactos)
-- =============================================================================

INSERT INTO etiqueta (nombre, color)
VALUES
    ('Corporativo', '#0F766E'),
    ('Cuenta Clave', '#2563EB'),
    ('Distribuidor', '#D97706')
ON DUPLICATE KEY UPDATE
    color = VALUES(color),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO propiedad_def (entidad_tipo, codigo, etiqueta, tipo_dato, obligatorio, filtrable, opciones_json, activo)
VALUES
    ('CONTACTO', 'presupuesto_anual', 'Presupuesto Anual Estimado', 'NUMERO', 0, 1, NULL, 1),
    ('CONTACTO', 'origen_referencia', 'Canal de Referencia', 'LISTA', 0, 1, JSON_ARRAY('FERIA', 'LINKEDIN', 'SOCIO', 'WEB'), 1),
    ('EMPRESA',  'credito_aprobado',  'Linea de Credito Aprobada', 'BOOLEANO', 0, 1, NULL, 1)
ON DUPLICATE KEY UPDATE
    etiqueta = VALUES(etiqueta),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO empresa (razon_social, nombre_comercial, ruc, rubro, tamano, sitio_web, telefono, email, propietario_id, ciclo_vida, ultima_actividad_en)
SELECT 'Agroindustrias Andinas S.A.C.', 'AgroAndina', '20550111222', 'Agroindustria', 'GRANDE',
       'https://agroandina.pe', '+51 1 4401100', 'compras@agroandina.pe', u.id, 'CLIENTE', CURRENT_TIMESTAMP(6)
FROM usuario u WHERE u.username = 'vendedor'
ON DUPLICATE KEY UPDATE
    nombre_comercial = VALUES(nombre_comercial),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO empresa (razon_social, nombre_comercial, ruc, rubro, tamano, matriz_id, propietario_id, ciclo_vida, ultima_actividad_en)
SELECT 'Agroindustrias Andinas Sucursal Norte S.A.C.', 'AgroAndina Norte', '20550111338', 'Agroindustria', 'MEDIANA',
       m.id, u.id, 'OPORTUNIDAD', CURRENT_TIMESTAMP(6)
FROM usuario u
JOIN empresa m ON m.ruc = '20550111222'
WHERE u.username = 'vendedor'
ON DUPLICATE KEY UPDATE
    nombre_comercial = VALUES(nombre_comercial),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO contacto (
    nombres, apellidos, tipo_doc, num_doc, cargo, canal_preferido,
    ciclo_vida, segmento_rfm, propietario_id, ultima_actividad_en,
    ultima_compra_en, total_compras_cant, total_compras_monto
)
SELECT 'Mariana', 'Villanueva Soto', 'DNI', '45891234', 'Jefa de Abastecimiento', 'EMAIL',
       'CLIENTE', 'VIP', u.id, CURRENT_TIMESTAMP(6),
       CURRENT_TIMESTAMP(6), 5, 12500.00
FROM usuario u WHERE u.username = 'vendedor'
ON DUPLICATE KEY UPDATE
    cargo = VALUES(cargo),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT IGNORE INTO contacto_email (contacto_id, email, email_norm, principal)
SELECT c.id, 'mariana.villanueva@agroandina.pe', 'mariana.villanueva@agroandina.pe', 1
FROM contacto c WHERE c.tipo_doc = 'DNI' AND c.num_doc = '45891234';

INSERT IGNORE INTO contacto_telefono (contacto_id, telefono, telefono_norm, etiqueta, principal)
SELECT c.id, '+51 987 654 321', '+51987654321', 'Movil', 1
FROM contacto c WHERE c.tipo_doc = 'DNI' AND c.num_doc = '45891234';

INSERT IGNORE INTO contacto_empresa (contacto_id, empresa_id, rol, principal)
SELECT c.id, e.id, 'Decisora de Compras', 1
FROM contacto c
JOIN empresa e ON e.ruc = '20550111222'
WHERE c.tipo_doc = 'DNI' AND c.num_doc = '45891234';

INSERT IGNORE INTO contacto_etiqueta (contacto_id, etiqueta_id)
SELECT c.id, t.id
FROM contacto c
JOIN etiqueta t ON t.nombre IN ('Corporativo', 'Cuenta Clave')
WHERE c.tipo_doc = 'DNI' AND c.num_doc = '45891234';

-- =============================================================================
-- Semilla M1 Captacion de Leads (idempotente)
-- =============================================================================

INSERT INTO lead_prospecto (
    nombres, apellidos, email, email_norm, telefono, telefono_norm,
    empresa_nombre, empresa_ruc, cargo, fuente, utm_source, utm_medium, utm_campaign,
    estado, score, propietario_id, equipo_id, notas, ultima_actividad_en
)
SELECT 'Camila', 'Navarro Rios', 'camila.navarro@logisticaandina.pe', 'camila.navarro@logisticaandina.pe',
       '+51 984 112 233', '+51984112233', 'Logistica Andina Express S.A.C.', '20604455661',
       'Gerente de Operaciones', 'WEB', 'google', 'cpc', 'campana_q4_erp',
       'CALIFICADO', 35, u.id, e.id, 'Interesada en plan CRM + Inventario', CURRENT_TIMESTAMP(6)
FROM usuario u
JOIN equipo e ON e.nombre = 'Equipo Comercial Lima'
WHERE u.username = 'vendedor'
  AND NOT EXISTS (
      SELECT 1 FROM lead_prospecto l WHERE l.email_norm = 'camila.navarro@logisticaandina.pe'
  );

INSERT INTO lead_prospecto (
    nombres, apellidos, email, email_norm, telefono, telefono_norm,
    empresa_nombre, cargo, fuente, utm_source, utm_medium, utm_campaign,
    estado, score, propietario_id, equipo_id, notas, ultima_actividad_en
)
SELECT 'Hector', 'Salinas Vega', 'hector.salinas@ferreteriasur.pe', 'hector.salinas@ferreteriasur.pe',
       '+51 977 334 455', '+51977334455', 'Ferreteria del Sur E.I.R.L.', 'Administrador',
       'REFERIDO', 'cliente_vip', 'referido', 'programa_embajadores',
       'NUEVO', 55, u.id, e.id, 'Referido por AgroAndina', CURRENT_TIMESTAMP(6)
FROM usuario u
JOIN equipo e ON e.nombre = 'Equipo Comercial Lima'
WHERE u.username = 'gerente'
  AND NOT EXISTS (
      SELECT 1 FROM lead_prospecto l WHERE l.email_norm = 'hector.salinas@ferreteriasur.pe'
  );

-- =============================================================================
-- Semilla M3 Pipeline y Oportunidades + M4 Tareas (idempotente)
-- =============================================================================

INSERT INTO oportunidad (
    nombre, pipeline_id, etapa_id, contacto_id, empresa_id,
    monto, moneda, probabilidad, fecha_cierre_esp, estado,
    propietario_id, equipo_id, notas, ultima_actividad_en, etapa_ingresada_en
)
SELECT 'Renovacion Licencia CRM + Inventario AgroAndina',
       p.id, ep.id, c.id, e.id,
       28500.00, 'PEN', ep.probabilidad, DATE_ADD(CURRENT_DATE, INTERVAL 15 DAY), 'ABIERTA',
       u.id, eq.id, 'Propuesta tecnico-comercial presentada al comite de compras',
       CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)
FROM pipeline p
JOIN etapa_pipeline ep ON ep.pipeline_id = p.id AND ep.nombre = 'Propuesta Enviada'
JOIN usuario u ON u.username = 'vendedor'
JOIN equipo eq ON eq.nombre = 'Equipo Comercial Lima'
JOIN empresa e ON e.ruc = '20550111222'
JOIN contacto c ON c.tipo_doc = 'DNI' AND c.num_doc = '45891234'
WHERE p.nombre = 'Pipeline Comercial Principal'
  AND NOT EXISTS (
      SELECT 1 FROM oportunidad o WHERE o.nombre = 'Renovacion Licencia CRM + Inventario AgroAndina'
  );

INSERT INTO oportunidad (
    nombre, pipeline_id, etapa_id, contacto_id, empresa_id,
    monto, moneda, probabilidad, fecha_cierre_esp, estado,
    propietario_id, equipo_id, notas, ultima_actividad_en, etapa_ingresada_en
)
SELECT 'Expansion Sucursal Norte - Almacenes y Facturacion',
       p.id, ep.id, c.id, e.id,
       42000.00, 'PEN', ep.probabilidad, DATE_ADD(CURRENT_DATE, INTERVAL 30 DAY), 'ABIERTA',
       u.id, eq.id, 'Negociacion de cronograma de despliegue en 2 almacenes',
       CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)
FROM pipeline p
JOIN etapa_pipeline ep ON ep.pipeline_id = p.id AND ep.nombre = 'Negociacion'
JOIN usuario u ON u.username = 'gerente'
JOIN equipo eq ON eq.nombre = 'Equipo Comercial Lima'
JOIN empresa e ON e.ruc = '20550111338'
JOIN contacto c ON c.tipo_doc = 'DNI' AND c.num_doc = '45891234'
WHERE p.nombre = 'Pipeline Comercial Principal'
  AND NOT EXISTS (
      SELECT 1 FROM oportunidad o WHERE o.nombre = 'Expansion Sucursal Norte - Almacenes y Facturacion'
  );

INSERT INTO tarea (
    titulo, descripcion, tipo, prioridad, estado,
    fecha_vencimiento, entidad_tipo, entidad_id,
    contacto_id, empresa_id, oportunidad_id, responsable_id
)
SELECT 'Llamar a Mariana Villanueva para confirmar propuesta',
       'Revisar alcance de capacitacion y condiciones de pago',
       'LLAMADA', 'ALTA', 'PENDIENTE',
       TIMESTAMPADD(HOUR, 2, CURRENT_TIMESTAMP(6)),
       'OPORTUNIDAD', o.id, o.contacto_id, o.empresa_id, o.id, u.id
FROM oportunidad o
JOIN usuario u ON u.username = 'vendedor'
WHERE o.nombre = 'Renovacion Licencia CRM + Inventario AgroAndina'
  AND NOT EXISTS (
      SELECT 1 FROM tarea t WHERE t.titulo = 'Llamar a Mariana Villanueva para confirmar propuesta'
  );

INSERT INTO tarea (
    titulo, descripcion, tipo, prioridad, estado,
    fecha_vencimiento, entidad_tipo, entidad_id,
    contacto_id, empresa_id, oportunidad_id, responsable_id
)
SELECT 'Enviar cronograma de implementacion Sucursal Norte',
       'Compartir hitos de migracion de inventario y capacitacion',
       'CORREO', 'MEDIA', 'EN_PROGRESO',
       TIMESTAMPADD(DAY, 1, CURRENT_TIMESTAMP(6)),
       'OPORTUNIDAD', o.id, o.contacto_id, o.empresa_id, o.id, u.id
FROM oportunidad o
JOIN usuario u ON u.username = 'gerente'
WHERE o.nombre = 'Expansion Sucursal Norte - Almacenes y Facturacion'
  AND NOT EXISTS (
      SELECT 1 FROM tarea t WHERE t.titulo = 'Enviar cronograma de implementacion Sucursal Norte'
  );

-- =============================================================================
-- Semilla M6 Catalogo de Productos + M7 Inventario (idempotente)
-- =============================================================================

INSERT INTO categoria (nombre, padre_id, ruta, activo)
SELECT 'Tecnologia Empresarial', NULL, '/Tecnologia Empresarial', 1
WHERE NOT EXISTS (SELECT 1 FROM categoria c WHERE c.nombre = 'Tecnologia Empresarial');

INSERT INTO categoria (nombre, padre_id, ruta, activo)
SELECT 'Hardware POS', p.id, '/Tecnologia Empresarial/Hardware POS', 1
FROM categoria p
WHERE p.nombre = 'Tecnologia Empresarial'
  AND NOT EXISTS (SELECT 1 FROM categoria c WHERE c.nombre = 'Hardware POS');

INSERT INTO categoria (nombre, padre_id, ruta, activo)
SELECT 'Servicios Profesionales', NULL, '/Servicios Profesionales', 1
WHERE NOT EXISTS (SELECT 1 FROM categoria c WHERE c.nombre = 'Servicios Profesionales');

INSERT INTO producto (nombre, descripcion, categoria_id, unidad_medida, tipo, es_kit, impuesto_id, precio_venta, ctrl_lote, ctrl_serie, activo)
SELECT 'Lector Codigo de Barras 2D Industrial', 'Lector optico USB/Bluetooth para almacenes', c.id, 'UND', 'ALMACENABLE', 0, i.id, 320.00, 1, 0, 1
FROM categoria c
JOIN impuesto i ON i.codigo = 'IGV18'
WHERE c.nombre = 'Hardware POS'
  AND NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Lector Codigo de Barras 2D Industrial');

INSERT INTO producto (nombre, descripcion, categoria_id, unidad_medida, tipo, es_kit, impuesto_id, precio_venta, ctrl_lote, ctrl_serie, activo)
SELECT 'Impresora Termica Etiquetas 80mm', 'Impresora termica directa para guias y etiquetas SKU', c.id, 'UND', 'ALMACENABLE', 0, i.id, 480.00, 0, 0, 1
FROM categoria c
JOIN impuesto i ON i.codigo = 'IGV18'
WHERE c.nombre = 'Hardware POS'
  AND NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Impresora Termica Etiquetas 80mm');

INSERT INTO producto (nombre, descripcion, categoria_id, unidad_medida, tipo, es_kit, impuesto_id, precio_venta, ctrl_lote, ctrl_serie, activo)
SELECT 'Implementacion y Capacitacion CRM', 'Servicio profesional de puesta en marcha', c.id, 'SRV', 'SERVICIO', 0, i.id, 1500.00, 0, 0, 1
FROM categoria c
JOIN impuesto i ON i.codigo = 'IGV18'
WHERE c.nombre = 'Servicios Profesionales'
  AND NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Implementacion y Capacitacion CRM');

INSERT INTO producto_variante (producto_id, sku, codigo_barras, nombre_variante, atributos_json, precio_venta, costo_promedio, por_defecto, activo)
SELECT p.id, 'POS-LEC-2D-USB', '7750001000011', 'Lector 2D · Negro USB', JSON_OBJECT('color', 'Negro', 'conexion', 'USB'), 320.00, 185.0000, 1, 1
FROM producto p
WHERE p.nombre = 'Lector Codigo de Barras 2D Industrial'
  AND NOT EXISTS (SELECT 1 FROM producto_variante v WHERE v.sku = 'POS-LEC-2D-USB');

INSERT INTO producto_variante (producto_id, sku, codigo_barras, nombre_variante, atributos_json, precio_venta, costo_promedio, por_defecto, activo)
SELECT p.id, 'POS-IMP-80MM', '7750001000028', 'Impresora Termica 80mm · USB+LAN', JSON_OBJECT('ancho', '80mm', 'interfaz', 'USB+LAN'), 480.00, 290.0000, 1, 1
FROM producto p
WHERE p.nombre = 'Impresora Termica Etiquetas 80mm'
  AND NOT EXISTS (SELECT 1 FROM producto_variante v WHERE v.sku = 'POS-IMP-80MM');

INSERT INTO producto_variante (producto_id, sku, nombre_variante, precio_venta, costo_promedio, por_defecto, activo)
SELECT p.id, 'SRV-IMPL-CRM', 'Servicio Implementacion Estandar', 1500.00, 0.0000, 1, 1
FROM producto p
WHERE p.nombre = 'Implementacion y Capacitacion CRM'
  AND NOT EXISTS (SELECT 1 FROM producto_variante v WHERE v.sku = 'SRV-IMPL-CRM');

INSERT INTO lista_precio_item (lista_precio_id, variante_id, cantidad_minima, precio_fijo, descuento_porcentaje)
SELECT lp.id, v.id, 10.0000, NULL, 12.00
FROM lista_precio lp
JOIN producto_variante v ON v.sku = 'POS-LEC-2D-USB'
WHERE lp.codigo = 'LP-MAYORISTA'
  AND NOT EXISTS (
      SELECT 1 FROM lista_precio_item lpi WHERE lpi.lista_precio_id = lp.id AND lpi.variante_id = v.id AND lpi.cantidad_minima = 10.0000
  );

INSERT INTO existencia (variante_id, ubicacion_id, lote_id, lote_key, cant_fisica, cant_reservada)
SELECT v.id, u.id, NULL, 0, 25.0000, 0.0000
FROM producto_variante v
JOIN ubicacion u ON u.codigo = 'A1-STOCK'
WHERE v.sku = 'POS-LEC-2D-USB'
  AND NOT EXISTS (
      SELECT 1 FROM existencia ex WHERE ex.variante_id = v.id AND ex.ubicacion_id = u.id AND ex.lote_key = 0
  );

INSERT INTO movimiento_stock (tipo, variante_id, ubic_origen_id, ubic_destino_id, cantidad, costo_unitario, saldo_resultante, motivo, doc_origen_tipo, username)
SELECT 'ENTRADA', v.id, NULL, u.id, 25.0000, 185.0000, 25.0000, 'Stock inicial de demostracion', 'SEED_DEMO', 'admin'
FROM producto_variante v
JOIN ubicacion u ON u.codigo = 'A1-STOCK'
WHERE v.sku = 'POS-LEC-2D-USB'
  AND NOT EXISTS (
      SELECT 1 FROM movimiento_stock m WHERE m.variante_id = v.id AND m.doc_origen_tipo = 'SEED_DEMO'
  );

INSERT INTO regla_reabastecimiento (variante_id, almacen_id, stock_minimo, stock_maximo, cantidad_reorden, activo)
SELECT v.id, a.id, 10.0000, 50.0000, 20.0000, 1
FROM producto_variante v
JOIN almacen a ON a.codigo = 'ALM-PRI'
WHERE v.sku = 'POS-LEC-2D-USB'
  AND NOT EXISTS (
      SELECT 1 FROM regla_reabastecimiento r WHERE r.variante_id = v.id AND r.almacen_id = a.id
  );

-- =============================================================================
-- Semilla M8 Proveedores (idempotente)
-- =============================================================================

INSERT INTO proveedor (razon_social, nombre_comercial, ruc, email, telefono, direccion, contacto_nombre, condicion_pago_dias, activo)
VALUES
    ('Importadora Tecnologica del Pacifico S.A.C.', 'TecnoPacifico', '20512233445', 'ventas@tecnopacifico.pe', '+51 1 4208899', 'Av. Argentina 2100, Callao', 'Ricardo Morales', 30, 1),
    ('Distribuciones Industriales Andes E.I.R.L.', 'Andes Tech', '20608899001', 'pedidos@andestech.pe', '+51 1 5102233', 'Jr. Paruro 840, Cercado de Lima', 'Patricia Gomez', 15, 1)
ON DUPLICATE KEY UPDATE
    nombre_comercial = VALUES(nombre_comercial),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

-- =============================================================================
-- Semilla M11 Ticket Postventa demo (idempotente)
-- =============================================================================

INSERT INTO ticket (
    serie, numero, codigo_documento, asunto, descripcion, categoria, prioridad, estado,
    contacto_id, empresa_id, responsable_id, limite_respuesta, limite_resolucion
)
SELECT 'TKT01', 900001, 'TKT01-900001',
       'Configuracion de lector 2D en Almacen Sucursal Norte',
       'Cliente solicita apoyo para enlazar lector optico por Bluetooth',
       'SOPORTE_TECNICO', 'ALTA', 'EN_PROCESO',
       c.id, e.id, u.id,
       TIMESTAMPADD(HOUR, 2, CURRENT_TIMESTAMP(6)),
       TIMESTAMPADD(HOUR, 12, CURRENT_TIMESTAMP(6))
FROM contacto c
JOIN empresa e ON e.ruc = '20550111222'
JOIN usuario u ON u.username = 'soporte'
WHERE c.tipo_doc = 'DNI' AND c.num_doc = '45891234'
  AND NOT EXISTS (SELECT 1 FROM ticket t WHERE t.codigo_documento = 'TKT01-900001');

-- =============================================================================
-- Semilla M5 Plantillas de Correo y Reglas de Automatizacion (idempotente)
-- =============================================================================

INSERT INTO plantilla_correo (codigo, nombre, asunto, cuerpo, variables_json, activo)
VALUES
    ('PLT_LEAD_BIENVENIDA', 'Bienvenida y Asignacion de Lead', 'Bienvenido {{nombre}} - Seguimiento Yarinal CRM', 'Hola {{nombre}}, hemos recibido tu solicitud desde {{fuente}} y un asesor comercial te contactara pronto.', JSON_ARRAY('nombre', 'fuente'), 1),
    ('PLT_OPORT_INACTIVA', 'Alerta de Oportunidad sin Actividad', 'Alerta comercial: oportunidad {{nombre}} lleva {{dias}} dias inactiva', 'La oportunidad {{nombre}} por {{monto}} requiere seguimiento inmediato.', JSON_ARRAY('nombre', 'dias', 'monto'), 1),
    ('PLT_STOCK_BAJO', 'Alerta de Reabastecimiento de Inventario', 'Stock bajo en {{almacen}} para SKU {{sku}}', 'El SKU {{sku}} tiene {{disponible}} unidades disponibles (minimo {{minimo}}). Sugerimos reordenar {{reorden}}.', JSON_ARRAY('almacen', 'sku', 'disponible', 'minimo', 'reorden'), 1),
    ('PLT_FACTURA_VENCIDA', 'Recordatorio de Comprobante Vencido', 'Recordatorio de pago: comprobante {{codigo}} vencido', 'Estimado {{cliente}}, el comprobante {{codigo}} presenta un saldo pendiente de {{saldo}} con vencimiento {{vencimiento}}.', JSON_ARRAY('cliente', 'codigo', 'saldo', 'vencimiento'), 1)
ON DUPLICATE KEY UPDATE
    asunto = VALUES(asunto),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO regla_automatizacion (codigo, nombre, descripcion, disparador, condiciones_json, acciones_json, plantilla_id, activo)
SELECT 'REG_LEAD_NUEVO',
       'Asignar y crear tarea para lead nuevo',
       'Al ingresar un lead en estado NUEVO asigna vendedor si falta, crea tarea de primer contacto y registra correo',
       'LEAD_NUEVO',
       JSON_OBJECT('scoreMinimo', 0),
       JSON_OBJECT('asignarUsername', 'vendedor', 'crearTarea', true, 'tituloTarea', 'Contactar nuevo lead', 'prioridadTarea', 'ALTA', 'enviarCorreo', true),
       p.id,
       1
FROM plantilla_correo p
WHERE p.codigo = 'PLT_LEAD_BIENVENIDA'
ON DUPLICATE KEY UPDATE
    nombre = VALUES(nombre),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO regla_automatizacion (codigo, nombre, descripcion, disparador, condiciones_json, acciones_json, plantilla_id, activo)
SELECT 'REG_OPORT_INACTIVA_7D',
       'Alerta por oportunidad sin actividad en 7 dias',
       'Detecta oportunidades abiertas sin actividad durante 7 o mas dias y genera tarea urgente',
       'OPORTUNIDAD_INACTIVA',
       JSON_OBJECT('diasInactividad', 7),
       JSON_OBJECT('crearTarea', true, 'tituloTarea', 'Reactivar oportunidad sin actividad (7+ dias)', 'prioridadTarea', 'URGENTE', 'enviarCorreo', true),
       p.id,
       1
FROM plantilla_correo p
WHERE p.codigo = 'PLT_OPORT_INACTIVA'
ON DUPLICATE KEY UPDATE
    nombre = VALUES(nombre),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO regla_automatizacion (codigo, nombre, descripcion, disparador, condiciones_json, acciones_json, plantilla_id, activo)
SELECT 'REG_STOCK_BAJO',
       'Tarea de compra ante stock bajo',
       'Cuando el stock disponible cae por debajo o igual al minimo genera tarea de reposicion para Compras',
       'STOCK_BAJO',
       JSON_OBJECT('soloActivos', true),
       JSON_OBJECT('responsableUsername', 'compras', 'crearTarea', true, 'tituloTarea', 'Generar orden de compra por stock bajo', 'prioridadTarea', 'ALTA', 'enviarCorreo', true),
       p.id,
       1
FROM plantilla_correo p
WHERE p.codigo = 'PLT_STOCK_BAJO'
ON DUPLICATE KEY UPDATE
    nombre = VALUES(nombre),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);

INSERT INTO regla_automatizacion (codigo, nombre, descripcion, disparador, condiciones_json, acciones_json, plantilla_id, activo)
SELECT 'REG_FACTURA_VENCIDA',
       'Recordatorio y seguimiento de factura vencida',
       'Marca facturas vencidas y registra recordatorio de cobranza mas tarea de seguimiento',
       'FACTURA_VENCIDA',
       JSON_OBJECT('saldoMinimo', 0.01),
       JSON_OBJECT('responsableUsername', 'gerente', 'crearTarea', true, 'tituloTarea', 'Gestionar cobranza de comprobante vencido', 'prioridadTarea', 'ALTA', 'enviarCorreo', true),
       p.id,
       1
FROM plantilla_correo p
WHERE p.codigo = 'PLT_FACTURA_VENCIDA'
ON DUPLICATE KEY UPDATE
    nombre = VALUES(nombre),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);
