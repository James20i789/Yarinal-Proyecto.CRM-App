-- =============================================================================
-- Flyway V9: Modulos M5 (Automatizacion Idempotente) y M12 (Reportes SQL)
-- Motor: MySQL 8.4 LTS (sin CHECK sobre AUTO_INCREMENT ni FKs con acciones)
-- =============================================================================

-- 1. Plantillas de correo transaccional con variables {{clave}} (M5)
CREATE TABLE plantilla_correo (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(50)   NOT NULL,
    nombre              VARCHAR(120)  NOT NULL,
    asunto              VARCHAR(200)  NOT NULL,
    cuerpo              VARCHAR(4000) NOT NULL,
    variables_json      JSON          NULL,
    activo              TINYINT(1)    NOT NULL DEFAULT 1,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_plantilla_correo PRIMARY KEY (id),
    CONSTRAINT uk_plantilla_cod UNIQUE (codigo),
    INDEX idx_plantilla_activo (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. Reglas de automatizacion: disparador -> condiciones -> acciones (M5)
CREATE TABLE regla_automatizacion (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(50)   NOT NULL,
    nombre              VARCHAR(150)  NOT NULL,
    descripcion         VARCHAR(500)  NULL,
    disparador          VARCHAR(40)   NOT NULL,
    condiciones_json    JSON          NULL,
    acciones_json       JSON          NOT NULL,
    plantilla_id        BIGINT        NULL,
    activo              TINYINT(1)    NOT NULL DEFAULT 1,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_regla_auto PRIMARY KEY (id),
    CONSTRAINT uk_regla_auto_cod UNIQUE (codigo),
    CONSTRAINT fk_regla_plantilla FOREIGN KEY (plantilla_id) REFERENCES plantilla_correo (id),
    CONSTRAINT ck_regla_disp CHECK (
        disparador IN ('LEAD_NUEVO', 'OPORTUNIDAD_INACTIVA', 'STOCK_BAJO', 'FACTURA_VENCIDA')
    ),
    INDEX idx_regla_disp_act (disparador, activo),
    INDEX idx_regla_plantilla (plantilla_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. Historial inmutable de ejecuciones con clave de deduplicacion unica (M5)
CREATE TABLE regla_ejecucion (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    regla_id        BIGINT        NOT NULL,
    clave_idemp     VARCHAR(120)  NOT NULL,
    entidad_tipo    VARCHAR(30)   NOT NULL,
    entidad_id      BIGINT        NOT NULL,
    resultado       VARCHAR(20)   NOT NULL,
    detalle         VARCHAR(1000) NULL,
    fecha_ejecucion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_regla_ejecucion PRIMARY KEY (id),
    CONSTRAINT uk_regla_ejec_idemp UNIQUE (clave_idemp),
    CONSTRAINT fk_reje_regla FOREIGN KEY (regla_id) REFERENCES regla_automatizacion (id),
    CONSTRAINT ck_reje_res CHECK (resultado IN ('EXITOSA', 'OMITIDA', 'ERROR')),
    INDEX idx_reje_regla_fecha (regla_id, fecha_ejecucion),
    INDEX idx_reje_entidad (entidad_tipo, entidad_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. Registro individual de correos (SMTP opcional, siempre auditado, sin envios masivos)
CREATE TABLE envio_correo_log (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    regla_ejecucion_id BIGINT        NULL,
    plantilla_id       BIGINT        NULL,
    destinatario       VARCHAR(180)  NOT NULL,
    asunto_renderizado VARCHAR(250)  NOT NULL,
    cuerpo_renderizado VARCHAR(4000) NOT NULL,
    estado_envio       VARCHAR(25)   NOT NULL,
    detalle_smtp       VARCHAR(500)  NULL,
    fecha_registro     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_envio_correo_log PRIMARY KEY (id),
    CONSTRAINT fk_ecl_ejec FOREIGN KEY (regla_ejecucion_id) REFERENCES regla_ejecucion (id),
    CONSTRAINT fk_ecl_plant FOREIGN KEY (plantilla_id) REFERENCES plantilla_correo (id),
    CONSTRAINT ck_ecl_estado CHECK (
        estado_envio IN ('ENVIADO_SMTP', 'REGISTRADO_LOCAL', 'ERROR_SMTP')
    ),
    INDEX idx_ecl_fecha (fecha_registro),
    INDEX idx_ecl_ejec (regla_ejecucion_id),
    INDEX idx_ecl_plant (plantilla_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 5. Indices compuestos adicionales para agregaciones SQL de Reportes y Dashboards (M12)
CREATE INDEX idx_op_est_arch_cierre ON oportunidad (estado, archivado, fecha_cierre_real);
CREATE INDEX idx_pago_rev_fecha ON pago (revertido, fecha_pago);
