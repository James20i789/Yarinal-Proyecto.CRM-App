-- =============================================================================
-- Datos repetibles de demostracion (activos unicamente con el perfil 'demo')
-- =============================================================================

INSERT INTO parametro_sistema (clave, valor, tipo, descripcion)
VALUES
    ('demo.modo_activo', 'true', 'BOOLEANO', 'Indica que los datos semilla de demostracion estan cargados')
ON DUPLICATE KEY UPDATE
    valor = VALUES(valor),
    fecha_actualizacion = CURRENT_TIMESTAMP(6);
