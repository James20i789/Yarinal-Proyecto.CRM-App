-- =============================================================================
-- Flyway V4: Modulo M1 Captacion de Leads y Tabla Transversal estado_historial
-- Motor: MySQL 8.4 LTS (sin CHECK sobre AUTO_INCREMENT ni FKs con acciones)
-- =============================================================================

-- 1. Historial transversal de transiciones de las 7 maquinas de estado
CREATE TABLE estado_historial (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    entidad_tipo    VARCHAR(20)  NOT NULL,
    entidad_id      BIGINT       NOT NULL,
    estado_anterior VARCHAR(30)  NULL,
    estado_nuevo    VARCHAR(30)  NOT NULL,
    motivo          VARCHAR(255) NULL,
    usuario_id      BIGINT       NULL,
    username        VARCHAR(50)  NULL,
    fecha_cambio    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_estado_historial PRIMARY KEY (id),
    CONSTRAINT fk_ehist_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT ck_ehist_ent_tipo CHECK (
        entidad_tipo IN ('LEAD', 'OPORTUNIDAD', 'COTIZACION', 'PEDIDO', 'COMPRA', 'FACTURA', 'TICKET')
    ),
    -- Indice consulta cronologica de historial de estados por entidad
    INDEX idx_ehist_ent_fecha (entidad_tipo, entidad_id, fecha_cambio),
    -- Indice FK auditoria por usuario responsable del cambio
    INDEX idx_ehist_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. Leads / prospectos de captacion omnicanal (evita palabra reservada LEAD de MySQL 8.4)
CREATE TABLE lead_prospecto (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    nombres             VARCHAR(100)  NOT NULL,
    apellidos           VARCHAR(100)  NOT NULL,
    email               VARCHAR(150)  NULL,
    email_norm          VARCHAR(150)  NULL,
    telefono            VARCHAR(30)   NULL,
    telefono_norm       VARCHAR(30)   NULL,
    empresa_nombre      VARCHAR(200)  NULL,
    empresa_ruc         VARCHAR(20)   NULL,
    cargo               VARCHAR(100)  NULL,
    fuente              VARCHAR(20)   NOT NULL DEFAULT 'MANUAL',
    utm_source          VARCHAR(100)  NULL,
    utm_medium          VARCHAR(100)  NULL,
    utm_campaign        VARCHAR(120)  NULL,
    estado              VARCHAR(20)   NOT NULL DEFAULT 'NUEVO',
    motivo_descarte     VARCHAR(255)  NULL,
    score               INT           NOT NULL DEFAULT 0,
    propietario_id      BIGINT        NULL,
    equipo_id           BIGINT        NULL,
    notas               VARCHAR(2000) NULL,
    ultima_actividad_en DATETIME(6)   NULL,
    contacto_id         BIGINT        NULL,
    empresa_id          BIGINT        NULL,
    oportunidad_id      BIGINT        NULL,
    fusionado_en_id     BIGINT        NULL,
    archivado           TINYINT(1)    NOT NULL DEFAULT 0,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_lead_prospecto PRIMARY KEY (id),
    CONSTRAINT fk_lead_propietario FOREIGN KEY (propietario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT fk_lead_equipo FOREIGN KEY (equipo_id) REFERENCES equipo (id) ON DELETE SET NULL,
    CONSTRAINT fk_lead_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE SET NULL,
    CONSTRAINT fk_lead_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE SET NULL,
    CONSTRAINT fk_lead_fusionado FOREIGN KEY (fusionado_en_id) REFERENCES lead_prospecto (id) ON DELETE SET NULL,
    CONSTRAINT ck_lead_fuente CHECK (
        fuente IN ('WEB', 'WHATSAPP', 'REFERIDO', 'REDES', 'EVENTO', 'IMPORTACION', 'MANUAL')
    ),
    CONSTRAINT ck_lead_estado CHECK (
        estado IN ('NUEVO', 'CONTACTADO', 'CALIFICADO', 'DESCARTADO', 'CONVERTIDO')
    ),
    -- Indice bandeja de leads filtrada por estado y fecha de ingreso
    INDEX idx_lead_est_fecha (estado, fecha_creacion),
    -- Indice deteccion rapida de duplicados por correo normalizado
    INDEX idx_lead_email_norm (email_norm),
    -- Indice deteccion rapida de duplicados por telefono normalizado
    INDEX idx_lead_tel_norm (telefono_norm),
    -- Indice cartera comercial por propietario, estado y archivo
    INDEX idx_lead_prop_est (propietario_id, estado, archivado),
    -- Indice asignacion y filtros por equipo
    INDEX idx_lead_equipo (equipo_id),
    -- Indice atribucion de captacion por fuente y UTM source
    INDEX idx_lead_fuente_utm (fuente, utm_source),
    -- Indice ordenamiento y filtrado por puntuacion de lead scoring
    INDEX idx_lead_score (score),
    -- Indices FK de trazabilidad de conversion y fusion
    INDEX idx_lead_contacto (contacto_id),
    INDEX idx_lead_empresa (empresa_id),
    INDEX idx_lead_fusionado (fusionado_en_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. Reglas configurables de Lead Scoring
CREATE TABLE regla_scoring_lead (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(40)  NOT NULL,
    nombre              VARCHAR(100) NOT NULL,
    criterio            VARCHAR(30)  NOT NULL,
    valor_criterio      VARCHAR(100) NULL,
    puntos              INT          NOT NULL,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_regla_scoring_lead PRIMARY KEY (id),
    CONSTRAINT uk_regla_scor_cod UNIQUE (codigo),
    CONSTRAINT ck_regla_scor_crit CHECK (
        criterio IN (
            'TIENE_EMAIL',
            'TIENE_TELEFONO',
            'TIENE_EMPRESA',
            'TIENE_CARGO',
            'FUENTE_ES',
            'UTM_CAMPAIGN_PRESENTE',
            'INACTIVO_DIAS'
        )
    ),
    -- Indice consulta de reglas activas al calcular puntuacion
    INDEX idx_rscor_activo (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Semilla de reglas base de lead scoring
INSERT INTO regla_scoring_lead (codigo, nombre, criterio, valor_criterio, puntos, activo)
VALUES
    ('TIENE_EMPRESA',   'Lead registra empresa',                    'TIENE_EMPRESA',         NULL,       10, 1),
    ('TIENE_EMAIL',     'Lead registra correo electronico',         'TIENE_EMAIL',           NULL,       10, 1),
    ('TIENE_TELEFONO',  'Lead registra numero telefonico',          'TIENE_TELEFONO',        NULL,       10, 1),
    ('FUENTE_REFERIDO', 'Captacion por referido directo',           'FUENTE_ES',             'REFERIDO', 20, 1),
    ('FUENTE_EVENTO',   'Captacion en feria o evento comercial',    'FUENTE_ES',             'EVENTO',   15, 1),
    ('UTM_CAMPAIGN',    'Campana UTM identificada',                 'UTM_CAMPAIGN_PRESENTE', NULL,        5, 1),
    ('INACTIVO_30D',    'Penalizacion por 30 dias sin actividad',   'INACTIVO_DIAS',         '30',      -15, 1);
