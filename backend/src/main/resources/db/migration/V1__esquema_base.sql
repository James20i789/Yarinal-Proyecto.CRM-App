-- =============================================================================
-- Flyway V1: Esquema base e infraestructura transversal (MySQL 8.4 LTS)
-- Reglas: snake_case minuscula, identificadores <= 30 caracteres, fechas en UTC
-- =============================================================================

CREATE TABLE parametro_sistema (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    clave               VARCHAR(60)     NOT NULL,
    valor               VARCHAR(500)    NOT NULL,
    tipo                VARCHAR(30)     NOT NULL,
    descripcion         VARCHAR(255)    NULL,
    creado_por          BIGINT          NULL,
    fecha_creacion      DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT          NULL,
    fecha_actualizacion DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT             NOT NULL DEFAULT 0,
    CONSTRAINT pk_parametro_sistema PRIMARY KEY (id),
    CONSTRAINT uk_param_sis_clave UNIQUE (clave),
    CONSTRAINT ck_param_sis_tipo CHECK (tipo IN ('TEXTO', 'NUMERO', 'BOOLEANO', 'JSON'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO parametro_sistema (clave, valor, tipo, descripcion)
VALUES
    ('sistema.moneda_base', 'PEN', 'TEXTO', 'Moneda predeterminada ISO 4217'),
    ('sistema.zona_horaria', 'America/Lima', 'TEXTO', 'Zona horaria de presentacion por defecto'),
    ('crm.dias_inactividad_lead', '30', 'NUMERO', 'Dias sin actividad para penalizacion de lead scoring'),
    ('crm.rfm_dias_vip', '30', 'NUMERO', 'Recencia maxima en dias para segmento VIP');
