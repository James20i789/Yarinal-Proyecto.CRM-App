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
