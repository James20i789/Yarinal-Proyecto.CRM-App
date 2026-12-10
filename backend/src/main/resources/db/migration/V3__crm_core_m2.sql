-- =============================================================================
-- Flyway V3: Modulo M2 CRM Core y Motor de Filtros Universal (MySQL 8.4 LTS)
-- Reglas: snake_case minuscula, identificadores <= 30 caracteres, fechas UTC
-- =============================================================================

-- 1. Catalogo transversal de etiquetas para contactos y empresas
CREATE TABLE etiqueta (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    nombre              VARCHAR(50) NOT NULL,
    color               VARCHAR(20) NOT NULL DEFAULT '#0F766E',
    creado_por          BIGINT      NULL,
    fecha_creacion      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT      NULL,
    fecha_actualizacion DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_etiqueta PRIMARY KEY (id),
    CONSTRAINT uk_etiqueta_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. Empresas con soporte de jerarquia matriz / sucursal
CREATE TABLE empresa (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    razon_social        VARCHAR(200)  NOT NULL,
    nombre_comercial    VARCHAR(150)  NULL,
    ruc                 VARCHAR(20)   NULL,
    rubro               VARCHAR(80)   NULL,
    tamano              VARCHAR(20)   NULL,
    sitio_web           VARCHAR(255)  NULL,
    telefono            VARCHAR(30)   NULL,
    email               VARCHAR(150)  NULL,
    matriz_id           BIGINT        NULL,
    propietario_id      BIGINT        NULL,
    ciclo_vida          VARCHAR(20)   NOT NULL DEFAULT 'LEAD',
    notas               VARCHAR(2000) NULL,
    ultima_actividad_en DATETIME(6)   NULL,
    archivado           TINYINT(1)    NOT NULL DEFAULT 0,
    fusionada_en_id     BIGINT        NULL,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_empresa PRIMARY KEY (id),
    CONSTRAINT uk_empresa_ruc UNIQUE (ruc),
    CONSTRAINT fk_empresa_matriz FOREIGN KEY (matriz_id) REFERENCES empresa (id) ON DELETE SET NULL,
    CONSTRAINT fk_empresa_propietario FOREIGN KEY (propietario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT fk_empresa_fusionada FOREIGN KEY (fusionada_en_id) REFERENCES empresa (id) ON DELETE SET NULL,
    -- La ausencia de auto-referencia y ciclos matriz/sucursal se valida en EmpresaService (MySQL 8.4 prohibe CHECK sobre AUTO_INCREMENT/FK con SET NULL)
    CONSTRAINT ck_emp_tamano CHECK (
        tamano IS NULL OR tamano IN ('MICRO', 'PEQUENA', 'MEDIANA', 'GRANDE', 'CORPORATIVA')
    ),
    CONSTRAINT ck_emp_ciclo_vida CHECK (
        ciclo_vida IN ('SUSCRIPTOR', 'LEAD', 'MQL', 'SQL', 'OPORTUNIDAD', 'CLIENTE', 'EVANGELISTA', 'INACTIVO')
    ),
    -- Indice busqueda textual por razon social
    INDEX idx_emp_razon (razon_social),
    -- Indice filtro combinado por propietario y estado de archivado
    INDEX idx_emp_prop (propietario_id, archivado),
    -- Indice FK jerarquia matriz -> sucursales
    INDEX idx_emp_matriz (matriz_id),
    -- Indice filtro por etapa de ciclo de vida y fecha de alta
    INDEX idx_emp_ciclo_fecha (ciclo_vida, fecha_creacion),
    -- Indice filtro de empresas sin actividad desde hace N dias
    INDEX idx_emp_ult_act (ultima_actividad_en),
    -- Indice FK trazabilidad de empresas fusionadas
    INDEX idx_emp_fusionada (fusionada_en_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. Contactos con ciclo de vida, segmentacion RFM y proteccion Ley N. 29733
CREATE TABLE contacto (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    nombres             VARCHAR(100)   NOT NULL,
    apellidos           VARCHAR(100)   NOT NULL,
    tipo_doc            VARCHAR(20)    NULL,
    num_doc             VARCHAR(30)    NULL,
    cargo               VARCHAR(100)   NULL,
    fecha_nacimiento    DATE           NULL,
    canal_preferido     VARCHAR(20)    NOT NULL DEFAULT 'EMAIL',
    ciclo_vida          VARCHAR(20)    NOT NULL DEFAULT 'LEAD',
    segmento_rfm        VARCHAR(20)    NOT NULL DEFAULT 'NUEVO',
    propietario_id      BIGINT         NULL,
    notas               VARCHAR(2000)  NULL,
    ultima_actividad_en DATETIME(6)    NULL,
    ultima_compra_en    DATETIME(6)    NULL,
    total_compras_cant  INT            NOT NULL DEFAULT 0,
    total_compras_monto DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    anonimizado         TINYINT(1)     NOT NULL DEFAULT 0,
    archivado           TINYINT(1)     NOT NULL DEFAULT 0,
    fusionado_en_id     BIGINT         NULL,
    creado_por          BIGINT         NULL,
    fecha_creacion      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT         NULL,
    fecha_actualizacion DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_contacto PRIMARY KEY (id),
    CONSTRAINT uk_cto_doc UNIQUE (tipo_doc, num_doc),
    CONSTRAINT fk_contacto_propietario FOREIGN KEY (propietario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT fk_contacto_fusionado FOREIGN KEY (fusionado_en_id) REFERENCES contacto (id) ON DELETE SET NULL,
    CONSTRAINT ck_cto_tipo_doc CHECK (
        tipo_doc IS NULL OR tipo_doc IN ('DNI', 'RUC', 'CE', 'PASAPORTE', 'OTRO')
    ),
    CONSTRAINT ck_cto_canal CHECK (
        canal_preferido IN ('EMAIL', 'TELEFONO', 'WHATSAPP', 'PRESENCIAL')
    ),
    CONSTRAINT ck_cto_ciclo_vida CHECK (
        ciclo_vida IN ('SUSCRIPTOR', 'LEAD', 'MQL', 'SQL', 'OPORTUNIDAD', 'CLIENTE', 'EVANGELISTA', 'INACTIVO')
    ),
    CONSTRAINT ck_cto_seg_rfm CHECK (
        segmento_rfm IN ('NUEVO', 'FRECUENTE', 'VIP', 'EN_RIESGO', 'INACTIVO')
    ),
    CONSTRAINT ck_cto_comp_cant CHECK (total_compras_cant >= 0),
    CONSTRAINT ck_cto_comp_monto CHECK (total_compras_monto >= 0.00),
    -- Indice filtro comercial por cartera de propietario, ciclo de vida y archivado
    INDEX idx_cto_prop_ciclo (propietario_id, ciclo_vida, archivado),
    -- Indice segmentacion RFM en listados y segmentos dinamicos
    INDEX idx_cto_rfm (segmento_rfm, archivado),
    -- Indice busqueda y ordenamiento alfabetico por apellidos y nombres
    INDEX idx_cto_apellidos_nom (apellidos, nombres),
    -- Indice filtro de contactos sin actividad desde hace N dias
    INDEX idx_cto_ult_act (ultima_actividad_en),
    -- Indice filtro de contactos creados en rango de fechas o ultimos N dias
    INDEX idx_cto_fecha_crea (fecha_creacion),
    -- Indice FK trazabilidad de contactos fusionados
    INDEX idx_cto_fusionado (fusionado_en_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. Correos electronicos por contacto (con valor normalizado para duplicados)
CREATE TABLE contacto_email (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    contacto_id BIGINT       NOT NULL,
    email       VARCHAR(150) NOT NULL,
    email_norm  VARCHAR(150) NOT NULL,
    principal   TINYINT(1)   NOT NULL DEFAULT 0,
    CONSTRAINT pk_contacto_email PRIMARY KEY (id),
    CONSTRAINT uk_cto_email_par UNIQUE (contacto_id, email_norm),
    CONSTRAINT fk_cto_email_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE CASCADE,
    -- Indice deteccion rapida de duplicados y busqueda por correo normalizado
    INDEX idx_cto_email_norm (email_norm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 5. Telefonos por contacto (con valor normalizado para duplicados)
CREATE TABLE contacto_telefono (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    contacto_id   BIGINT      NOT NULL,
    telefono      VARCHAR(30) NOT NULL,
    telefono_norm VARCHAR(30) NOT NULL,
    etiqueta      VARCHAR(30) NULL,
    principal     TINYINT(1)  NOT NULL DEFAULT 0,
    CONSTRAINT pk_contacto_telefono PRIMARY KEY (id),
    CONSTRAINT uk_cto_tel_par UNIQUE (contacto_id, telefono_norm),
    CONSTRAINT fk_cto_tel_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE CASCADE,
    -- Indice deteccion rapida de duplicados y busqueda por telefono normalizado
    INDEX idx_cto_tel_norm (telefono_norm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 6. Direcciones fisicas asociadas a contacto o empresa
CREATE TABLE direccion (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    contacto_id   BIGINT       NULL,
    empresa_id    BIGINT       NULL,
    tipo          VARCHAR(30)  NOT NULL DEFAULT 'PRINCIPAL',
    linea         VARCHAR(255) NOT NULL,
    ciudad        VARCHAR(80)  NULL,
    region        VARCHAR(80)  NULL,
    pais          VARCHAR(60)  NOT NULL DEFAULT 'Peru',
    codigo_postal VARCHAR(20)  NULL,
    principal     TINYINT(1)   NOT NULL DEFAULT 0,
    CONSTRAINT pk_direccion PRIMARY KEY (id),
    CONSTRAINT fk_dir_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE CASCADE,
    CONSTRAINT fk_dir_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE CASCADE,
    -- La exclusividad titular contacto XOR empresa se valida en Direccion (@PrePersist/@PreUpdate) (MySQL 8.4 prohibe CHECK sobre FK con accion referencial)
    -- Indice FK carga de direcciones por contacto
    INDEX idx_dir_contacto (contacto_id),
    -- Indice FK carga de direcciones por empresa
    INDEX idx_dir_empresa (empresa_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 7. Relacion N:M Contacto x Empresa con rol desempenado
CREATE TABLE contacto_empresa (
    contacto_id   BIGINT      NOT NULL,
    empresa_id    BIGINT      NOT NULL,
    rol           VARCHAR(60) NOT NULL,
    principal     TINYINT(1)  NOT NULL DEFAULT 0,
    fecha_vinculo DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_contacto_empresa PRIMARY KEY (contacto_id, empresa_id),
    CONSTRAINT fk_cto_emp_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE CASCADE,
    CONSTRAINT fk_cto_emp_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE CASCADE,
    -- Indice FK inverso: consulta de contactos vinculados a una empresa en ficha 360
    INDEX idx_cto_emp_empresa (empresa_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 8. Etiquetado N:M de contactos y empresas
CREATE TABLE contacto_etiqueta (
    contacto_id BIGINT NOT NULL,
    etiqueta_id BIGINT NOT NULL,
    CONSTRAINT pk_contacto_etiqueta PRIMARY KEY (contacto_id, etiqueta_id),
    CONSTRAINT fk_cto_eti_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE CASCADE,
    CONSTRAINT fk_cto_eti_etiqueta FOREIGN KEY (etiqueta_id) REFERENCES etiqueta (id) ON DELETE CASCADE,
    -- Indice FK inverso: filtrado multiseleccion de contactos por etiquetas
    INDEX idx_cto_eti_etiqueta (etiqueta_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE empresa_etiqueta (
    empresa_id  BIGINT NOT NULL,
    etiqueta_id BIGINT NOT NULL,
    CONSTRAINT pk_empresa_etiqueta PRIMARY KEY (empresa_id, etiqueta_id),
    CONSTRAINT fk_emp_eti_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE CASCADE,
    CONSTRAINT fk_emp_eti_etiqueta FOREIGN KEY (etiqueta_id) REFERENCES etiqueta (id) ON DELETE CASCADE,
    -- Indice FK inverso: filtrado multiseleccion de empresas por etiquetas
    INDEX idx_emp_eti_etiqueta (etiqueta_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 9. Definicion y valores tipados de propiedades personalizadas (disponibles en filtros)
CREATE TABLE propiedad_def (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    entidad_tipo        VARCHAR(20) NOT NULL,
    codigo              VARCHAR(40) NOT NULL,
    etiqueta            VARCHAR(80) NOT NULL,
    tipo_dato           VARCHAR(20) NOT NULL,
    obligatorio         TINYINT(1)  NOT NULL DEFAULT 0,
    filtrable           TINYINT(1)  NOT NULL DEFAULT 1,
    opciones_json       JSON        NULL,
    activo              TINYINT(1)  NOT NULL DEFAULT 1,
    creado_por          BIGINT      NULL,
    fecha_creacion      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT      NULL,
    fecha_actualizacion DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_propiedad_def PRIMARY KEY (id),
    CONSTRAINT uk_prop_ent_cod UNIQUE (entidad_tipo, codigo),
    CONSTRAINT ck_pdef_entidad CHECK (entidad_tipo IN ('CONTACTO', 'EMPRESA')),
    CONSTRAINT ck_pdef_tipo CHECK (tipo_dato IN ('TEXTO', 'NUMERO', 'FECHA', 'LISTA', 'BOOLEANO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE propiedad_valor (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    definicion_id       BIGINT         NOT NULL,
    entidad_tipo        VARCHAR(20)    NOT NULL,
    entidad_id          BIGINT         NOT NULL,
    valor_texto         VARCHAR(500)   NULL,
    valor_numero        DECIMAL(15, 4) NULL,
    valor_fecha         DATE           NULL,
    valor_booleano      TINYINT(1)     NULL,
    fecha_actualizacion DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_propiedad_valor PRIMARY KEY (id),
    CONSTRAINT uk_prop_val_unica UNIQUE (definicion_id, entidad_id),
    CONSTRAINT fk_pval_definicion FOREIGN KEY (definicion_id) REFERENCES propiedad_def (id) ON DELETE CASCADE,
    CONSTRAINT ck_pval_entidad CHECK (entidad_tipo IN ('CONTACTO', 'EMPRESA')),
    -- Indice carga por lote de todas las propiedades personalizadas de una entidad
    INDEX idx_pval_entidad (entidad_tipo, entidad_id),
    -- Indices selectivos por tipo de dato para subconsultas del motor de filtros Nivel 3
    INDEX idx_pval_def_txt (definicion_id, valor_texto(100)),
    INDEX idx_pval_def_num (definicion_id, valor_numero),
    INDEX idx_pval_def_fec (definicion_id, valor_fecha),
    INDEX idx_pval_def_bol (definicion_id, valor_booleano)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 10. Registro de consentimientos de datos personales (Ley N. 29733, Peru)
CREATE TABLE consentimiento (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    contacto_id    BIGINT       NOT NULL,
    finalidad      VARCHAR(60)  NOT NULL,
    otorgado       TINYINT(1)   NOT NULL,
    canal          VARCHAR(30)  NOT NULL,
    evidencia      VARCHAR(255) NULL,
    fecha          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    registrado_por BIGINT       NULL,
    CONSTRAINT pk_consentimiento PRIMARY KEY (id),
    CONSTRAINT fk_cons_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE CASCADE,
    CONSTRAINT fk_cons_usuario FOREIGN KEY (registrado_por) REFERENCES usuario (id) ON DELETE SET NULL,
    -- Indice consulta cronologica de consentimientos vigentes por contacto y finalidad
    INDEX idx_cons_cto_fin (contacto_id, finalidad, fecha),
    -- Indice FK auditoria por usuario registrador
    INDEX idx_cons_usuario (registrado_por)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 11. Linea de tiempo unificada polimorfica (base para M2 y extensible en M4)
CREATE TABLE actividad (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    tipo         VARCHAR(30)   NOT NULL,
    entidad_tipo VARCHAR(20)   NOT NULL,
    entidad_id   BIGINT        NOT NULL,
    contacto_id  BIGINT        NULL,
    empresa_id   BIGINT        NULL,
    resumen      VARCHAR(255)  NOT NULL,
    detalle      VARCHAR(2000) NULL,
    metadata     JSON          NULL,
    usuario_id   BIGINT        NULL,
    username     VARCHAR(50)   NULL,
    fecha_evento DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_actividad PRIMARY KEY (id),
    CONSTRAINT fk_act_contacto FOREIGN KEY (contacto_id) REFERENCES contacto (id) ON DELETE SET NULL,
    CONSTRAINT fk_act_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id) ON DELETE SET NULL,
    CONSTRAINT fk_act_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT ck_act_tipo CHECK (
        tipo IN ('NOTA', 'LLAMADA', 'REUNION', 'CORREO', 'CAMBIO_ETAPA', 'CAMBIO_ESTADO', 'FUSION', 'CONSENTIMIENTO', 'SISTEMA')
    ),
    CONSTRAINT ck_act_ent_tipo CHECK (
        entidad_tipo IN ('CONTACTO', 'EMPRESA', 'LEAD', 'OPORTUNIDAD', 'PEDIDO', 'TICKET')
    ),
    -- Indice linea de tiempo polimorfica por entidad origen
    INDEX idx_act_ent_fecha (entidad_tipo, entidad_id, fecha_evento),
    -- Indice ficha 360 consolidada por contacto desnormalizado
    INDEX idx_act_cto_fecha (contacto_id, fecha_evento),
    -- Indice ficha 360 consolidada por empresa desnormalizada
    INDEX idx_act_emp_fecha (empresa_id, fecha_evento),
    -- Indice FK actividad registrada por usuario
    INDEX idx_act_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 12. Vistas guardadas por usuario (privadas o compartidas) del motor de filtros
CREATE TABLE vista_guardada (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    usuario_id          BIGINT      NOT NULL,
    entidad             VARCHAR(30) NOT NULL,
    nombre              VARCHAR(80) NOT NULL,
    filtro              JSON        NOT NULL,
    compartida          TINYINT(1)  NOT NULL DEFAULT 0,
    creado_por          BIGINT      NULL,
    fecha_creacion      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT      NULL,
    fecha_actualizacion DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_vista_guardada PRIMARY KEY (id),
    CONSTRAINT uk_vista_usr_ent_nom UNIQUE (usuario_id, entidad, nombre),
    CONSTRAINT fk_vista_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_vista_entidad CHECK (entidad IN ('CONTACTO', 'EMPRESA')),
    -- Indice listado de vistas disponibles (propias del usuario o compartidas por entidad)
    INDEX idx_vista_ent_comp (entidad, compartida)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 13. Segmentos dinamicos (listas inteligentes recalculables)
CREATE TABLE segmento (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    entidad             VARCHAR(30)  NOT NULL,
    nombre              VARCHAR(80)  NOT NULL,
    descripcion         VARCHAR(255) NULL,
    filtro              JSON         NOT NULL,
    total_miembros      INT          NOT NULL DEFAULT 0,
    ultimo_calculo      DATETIME(6)  NULL,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_segmento PRIMARY KEY (id),
    CONSTRAINT uk_segmento_nom UNIQUE (entidad, nombre),
    CONSTRAINT ck_seg_entidad CHECK (entidad IN ('CONTACTO', 'EMPRESA')),
    CONSTRAINT ck_seg_tot_no_neg CHECK (total_miembros >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Parametros adicionales de segmentacion RFM en parametro_sistema
INSERT INTO parametro_sistema (clave, valor, tipo, descripcion)
VALUES
    ('crm.rfm_monto_vip', '5000.00', 'NUMERO', 'Monto acumulado minimo en moneda base para segmento VIP'),
    ('crm.rfm_compras_frecuente', '3', 'NUMERO', 'Cantidad minima de compras para segmento FRECUENTE'),
    ('crm.rfm_dias_riesgo', '90', 'NUMERO', 'Dias sin compra a partir de los cuales un comprador pasa a EN_RIESGO'),
    ('crm.rfm_dias_inactivo', '180', 'NUMERO', 'Dias sin actividad o compra para clasificar como INACTIVO');
