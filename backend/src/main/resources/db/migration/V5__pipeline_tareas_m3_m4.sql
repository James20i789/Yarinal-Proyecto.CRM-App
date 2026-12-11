-- =============================================================================
-- Flyway V5: Modulos M3 (Pipeline Kanban y Oportunidades) y M4 (Tareas/Agenda)
-- Motor: MySQL 8.4 LTS (sin CHECK sobre AUTO_INCREMENT ni FKs con acciones)
-- =============================================================================

-- 1. Embudos de ventas (multiples pipelines)
CREATE TABLE pipeline (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    nombre              VARCHAR(120) NOT NULL,
    descripcion         VARCHAR(500) NULL,
    por_defecto         TINYINT(1)   NOT NULL DEFAULT 0,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_pipeline PRIMARY KEY (id),
    CONSTRAINT uk_pipeline_nom UNIQUE (nombre),
    INDEX idx_pipeline_activo (activo, por_defecto)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. Etapas ordenadas de cada pipeline con probabilidad de cierre y campos obligatorios
CREATE TABLE etapa_pipeline (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    pipeline_id         BIGINT        NOT NULL,
    nombre              VARCHAR(100)  NOT NULL,
    orden               INT           NOT NULL,
    probabilidad        DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    tipo                VARCHAR(20)   NOT NULL DEFAULT 'ABIERTA',
    color               VARCHAR(20)   NULL,
    campos_obligatorios JSON          NULL,
    activo              TINYINT(1)    NOT NULL DEFAULT 1,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_etapa_pipeline PRIMARY KEY (id),
    CONSTRAINT fk_etapa_pipeline FOREIGN KEY (pipeline_id) REFERENCES pipeline (id) ON DELETE CASCADE,
    CONSTRAINT uk_etapa_pip_ord UNIQUE (pipeline_id, orden),
    CONSTRAINT ck_etapa_orden CHECK (orden >= 1),
    CONSTRAINT ck_etapa_prob CHECK (probabilidad >= 0.00 AND probabilidad <= 100.00),
    CONSTRAINT ck_etapa_tipo CHECK (tipo IN ('ABIERTA', 'GANADA', 'PERDIDA')),
    INDEX idx_etapa_pip_act (pipeline_id, activo, orden)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. Catalogo de motivos de cierre (ganada / perdida)
CREATE TABLE motivo_cierre (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(40)  NOT NULL,
    nombre              VARCHAR(120) NOT NULL,
    tipo                VARCHAR(20)  NOT NULL,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_motivo_cierre PRIMARY KEY (id),
    CONSTRAINT uk_mot_cierre_cod UNIQUE (codigo),
    CONSTRAINT ck_mot_cierre_tipo CHECK (tipo IN ('GANADA', 'PERDIDA')),
    INDEX idx_mot_cierre_tipo (tipo, activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. Oportunidades comerciales (M3)
CREATE TABLE oportunidad (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    nombre                VARCHAR(200)   NOT NULL,
    pipeline_id           BIGINT         NOT NULL,
    etapa_id              BIGINT         NOT NULL,
    contacto_id           BIGINT         NULL,
    empresa_id            BIGINT         NULL,
    lead_origen_id        BIGINT         NULL,
    monto                 DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    moneda                CHAR(3)        NOT NULL DEFAULT 'PEN',
    probabilidad          DECIMAL(5, 2)  NOT NULL DEFAULT 0.00,
    fecha_cierre_esp      DATE           NULL,
    fecha_cierre_real     DATETIME(6)    NULL,
    estado                VARCHAR(20)    NOT NULL DEFAULT 'ABIERTA',
    motivo_cierre_id      BIGINT         NULL,
    motivo_cierre_detalle VARCHAR(500)   NULL,
    propietario_id        BIGINT         NULL,
    equipo_id             BIGINT         NULL,
    notas                 VARCHAR(2000)  NULL,
    ultima_actividad_en   DATETIME(6)    NULL,
    etapa_ingresada_en    DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    archivado             TINYINT(1)     NOT NULL DEFAULT 0,
    creado_por            BIGINT         NULL,
    fecha_creacion        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por       BIGINT         NULL,
    fecha_actualizacion   DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version               INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_oportunidad PRIMARY KEY (id),
    CONSTRAINT fk_op_pipeline FOREIGN KEY (pipeline_id) REFERENCES pipeline (id),
    CONSTRAINT fk_op_etapa FOREIGN KEY (etapa_id) REFERENCES etapa_pipeline (id),
    CONSTRAINT fk_op_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE SET NULL,
    CONSTRAINT fk_op_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE SET NULL,
    CONSTRAINT fk_op_lead FOREIGN KEY (lead_origen_id) REFERENCES lead_prospecto (id) ON DELETE SET NULL,
    CONSTRAINT fk_op_motivo FOREIGN KEY (motivo_cierre_id) REFERENCES motivo_cierre (id) ON DELETE SET NULL,
    CONSTRAINT fk_op_propietario FOREIGN KEY (propietario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT fk_op_equipo FOREIGN KEY (equipo_id) REFERENCES equipo (id) ON DELETE SET NULL,
    CONSTRAINT ck_op_monto CHECK (monto >= 0.00),
    CONSTRAINT ck_op_prob CHECK (probabilidad >= 0.00 AND probabilidad <= 100.00),
    CONSTRAINT ck_op_estado CHECK (estado IN ('ABIERTA', 'GANADA', 'PERDIDA')),
    INDEX idx_op_pip_etapa (pipeline_id, etapa_id, archivado),
    INDEX idx_op_prop_est (propietario_id, estado, archivado),
    INDEX idx_op_cierre (estado, fecha_cierre_esp),
    INDEX idx_op_contacto (contacto_id),
    INDEX idx_op_empresa (empresa_id),
    INDEX idx_op_lead (lead_origen_id),
    INDEX idx_op_equipo (equipo_id),
    INDEX idx_op_motivo (motivo_cierre_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 5. Historial de permanencia en etapas del pipeline (metricas de velocidad comercial)
CREATE TABLE oportunidad_etapa_historial (
    id                   BIGINT      NOT NULL AUTO_INCREMENT,
    oportunidad_id       BIGINT      NOT NULL,
    etapa_anterior_id    BIGINT      NULL,
    etapa_nueva_id       BIGINT      NOT NULL,
    permanencia_segundos BIGINT      NULL,
    usuario_id           BIGINT      NULL,
    username             VARCHAR(50) NULL,
    fecha_cambio         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_op_etapa_hist PRIMARY KEY (id),
    CONSTRAINT fk_oeh_oportunidad FOREIGN KEY (oportunidad_id) REFERENCES oportunidad (id) ON DELETE CASCADE,
    CONSTRAINT fk_oeh_etapa_ant FOREIGN KEY (etapa_anterior_id) REFERENCES etapa_pipeline (id) ON DELETE SET NULL,
    CONSTRAINT fk_oeh_etapa_nva FOREIGN KEY (etapa_nueva_id) REFERENCES etapa_pipeline (id),
    CONSTRAINT fk_oeh_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    INDEX idx_oeh_op_fecha (oportunidad_id, fecha_cambio),
    INDEX idx_oeh_etapa_nva (etapa_nueva_id),
    INDEX idx_oeh_etapa_ant (etapa_anterior_id),
    INDEX idx_oeh_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 6. Tareas y agenda operativa polimorfica (M4)
CREATE TABLE tarea (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    titulo              VARCHAR(200)  NOT NULL,
    descripcion         VARCHAR(2000) NULL,
    tipo                VARCHAR(20)   NOT NULL DEFAULT 'SEGUIMIENTO',
    prioridad           VARCHAR(15)   NOT NULL DEFAULT 'MEDIA',
    estado              VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE',
    fecha_vencimiento   DATETIME(6)   NOT NULL,
    fecha_completada    DATETIME(6)   NULL,
    recordatorio_en     DATETIME(6)   NULL,
    entidad_tipo        VARCHAR(20)   NULL,
    entidad_id          BIGINT        NULL,
    contacto_id         BIGINT        NULL,
    empresa_id          BIGINT        NULL,
    oportunidad_id      BIGINT        NULL,
    responsable_id      BIGINT        NOT NULL,
    resultado           VARCHAR(1000) NULL,
    archivado           TINYINT(1)    NOT NULL DEFAULT 0,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_tarea PRIMARY KEY (id),
    CONSTRAINT fk_tar_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE SET NULL,
    CONSTRAINT fk_tar_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE SET NULL,
    CONSTRAINT fk_tar_oportunidad FOREIGN KEY (oportunidad_id) REFERENCES oportunidad (id) ON DELETE SET NULL,
    CONSTRAINT fk_tar_responsable FOREIGN KEY (responsable_id) REFERENCES usuario (id),
    CONSTRAINT ck_tar_tipo CHECK (tipo IN ('LLAMADA', 'REUNION', 'CORREO', 'SEGUIMIENTO', 'DEMO', 'OTRO')),
    CONSTRAINT ck_tar_prioridad CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA', 'URGENTE')),
    CONSTRAINT ck_tar_estado CHECK (estado IN ('PENDIENTE', 'EN_PROGRESO', 'COMPLETADA', 'CANCELADA')),
    CONSTRAINT ck_tar_ent_tipo CHECK (
        entidad_tipo IS NULL OR entidad_tipo IN ('CONTACTO', 'EMPRESA', 'LEAD', 'OPORTUNIDAD', 'PEDIDO', 'TICKET')
    ),
    INDEX idx_tar_resp_venc (responsable_id, estado, fecha_vencimiento),
    INDEX idx_tar_entidad (entidad_tipo, entidad_id),
    INDEX idx_tar_contacto (contacto_id),
    INDEX idx_tar_empresa (empresa_id),
    INDEX idx_tar_oportunidad (oportunidad_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =============================================================================
-- Catalogo inicial obligatorio: Pipeline Comercial Principal y Motivos de Cierre
-- =============================================================================

INSERT INTO pipeline (nombre, descripcion, por_defecto, activo) VALUES
    ('Pipeline Comercial Principal', 'Embudo estandar B2B desde prospeccion hasta cierre', 1, 1);

INSERT INTO etapa_pipeline (pipeline_id, nombre, orden, probabilidad, tipo, color, campos_obligatorios, activo)
SELECT p.id, 'Prospeccion', 1, 10.00, 'ABIERTA', '#64748B', JSON_ARRAY(), 1
FROM pipeline p WHERE p.nombre = 'Pipeline Comercial Principal';

INSERT INTO etapa_pipeline (pipeline_id, nombre, orden, probabilidad, tipo, color, campos_obligatorios, activo)
SELECT p.id, 'Calificacion', 2, 25.00, 'ABIERTA', '#0EA5E9', JSON_ARRAY('contactoId'), 1
FROM pipeline p WHERE p.nombre = 'Pipeline Comercial Principal';

INSERT INTO etapa_pipeline (pipeline_id, nombre, orden, probabilidad, tipo, color, campos_obligatorios, activo)
SELECT p.id, 'Propuesta Enviada', 3, 50.00, 'ABIERTA', '#2563EB', JSON_ARRAY('monto', 'fechaCierreEsp'), 1
FROM pipeline p WHERE p.nombre = 'Pipeline Comercial Principal';

INSERT INTO etapa_pipeline (pipeline_id, nombre, orden, probabilidad, tipo, color, campos_obligatorios, activo)
SELECT p.id, 'Negociacion', 4, 75.00, 'ABIERTA', '#D97706', JSON_ARRAY('monto', 'fechaCierreEsp', 'empresaId'), 1
FROM pipeline p WHERE p.nombre = 'Pipeline Comercial Principal';

INSERT INTO etapa_pipeline (pipeline_id, nombre, orden, probabilidad, tipo, color, campos_obligatorios, activo)
SELECT p.id, 'Cierre Ganado', 5, 100.00, 'GANADA', '#16A34A', JSON_ARRAY(), 1
FROM pipeline p WHERE p.nombre = 'Pipeline Comercial Principal';

INSERT INTO etapa_pipeline (pipeline_id, nombre, orden, probabilidad, tipo, color, campos_obligatorios, activo)
SELECT p.id, 'Cierre Perdido', 6, 0.00, 'PERDIDA', '#DC2626', JSON_ARRAY(), 1
FROM pipeline p WHERE p.nombre = 'Pipeline Comercial Principal';

INSERT INTO motivo_cierre (codigo, nombre, tipo, activo) VALUES
    ('GAN_VALOR_INTEGRAL',   'Propuesta de valor y solucion integral', 'GANADA',  1),
    ('GAN_PRECIO_COMP',      'Condiciones comerciales y precio',       'GANADA',  1),
    ('GAN_RELACION_SOPORTE', 'Confianza y respaldo postventa',         'GANADA',  1),
    ('PER_PRECIO',           'Precio fuera de presupuesto',            'PERDIDA', 1),
    ('PER_COMPETENCIA',      'Selecciono oferta de la competencia',    'PERDIDA', 1),
    ('PER_SIN_PRESUPUESTO',  'Proyecto postergado sin presupuesto',    'PERDIDA', 1),
    ('PER_SIN_RESPUESTA',    'Sin respuesta del cliente',              'PERDIDA', 1);
