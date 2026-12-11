-- =============================================================================
-- Flyway V6: Modulos M6 (Catalogo de Productos) y M7 (Inventario estilo Odoo)
-- Motor: MySQL 8.4 LTS (sin CHECK sobre AUTO_INCREMENT ni FKs con acciones)
-- =============================================================================

-- 1. Arbol jerarquico de categorias de productos
CREATE TABLE categoria (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    nombre              VARCHAR(120) NOT NULL,
    padre_id            BIGINT       NULL,
    ruta                VARCHAR(500) NOT NULL,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_categoria PRIMARY KEY (id),
    CONSTRAINT fk_cat_padre FOREIGN KEY (padre_id) REFERENCES categoria (id) ON DELETE SET NULL,
    INDEX idx_cat_padre (padre_id),
    INDEX idx_cat_ruta (ruta(191)),
    INDEX idx_cat_activo (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. Productos (ALMACENABLE, CONSUMIBLE, SERVICIO, combos/kits)
CREATE TABLE producto (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    nombre              VARCHAR(180)   NOT NULL,
    descripcion         VARCHAR(1000)  NULL,
    categoria_id        BIGINT         NOT NULL,
    unidad_medida       VARCHAR(20)    NOT NULL DEFAULT 'UND',
    tipo                VARCHAR(20)    NOT NULL DEFAULT 'ALMACENABLE',
    es_kit              TINYINT(1)     NOT NULL DEFAULT 0,
    impuesto_id         BIGINT         NOT NULL,
    precio_venta        DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    ctrl_lote           TINYINT(1)     NOT NULL DEFAULT 0,
    ctrl_serie          TINYINT(1)     NOT NULL DEFAULT 0,
    activo              TINYINT(1)     NOT NULL DEFAULT 1,
    creado_por          BIGINT         NULL,
    fecha_creacion      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT         NULL,
    fecha_actualizacion DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_producto PRIMARY KEY (id),
    CONSTRAINT fk_prod_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT fk_prod_impuesto FOREIGN KEY (impuesto_id) REFERENCES impuesto (id),
    CONSTRAINT ck_prod_tipo CHECK (tipo IN ('ALMACENABLE', 'CONSUMIBLE', 'SERVICIO')),
    CONSTRAINT ck_prod_precio CHECK (precio_venta >= 0.00),
    INDEX idx_prod_cat_act (categoria_id, activo),
    INDEX idx_prod_tipo (tipo, activo),
    INDEX idx_prod_impuesto (impuesto_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. Variantes por atributos (SKU unico, codigo de barras, costo promedio ponderado)
CREATE TABLE producto_variante (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    producto_id         BIGINT         NOT NULL,
    sku                 VARCHAR(50)    NOT NULL,
    codigo_barras       VARCHAR(60)    NULL,
    nombre_variante     VARCHAR(180)   NOT NULL,
    atributos_json      JSON           NULL,
    precio_venta        DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    costo_promedio      DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    por_defecto         TINYINT(1)     NOT NULL DEFAULT 0,
    activo              TINYINT(1)     NOT NULL DEFAULT 1,
    creado_por          BIGINT         NULL,
    fecha_creacion      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT         NULL,
    fecha_actualizacion DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_producto_variante PRIMARY KEY (id),
    CONSTRAINT fk_var_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE CASCADE,
    CONSTRAINT uk_variante_sku UNIQUE (sku),
    CONSTRAINT uk_variante_barras UNIQUE (codigo_barras),
    CONSTRAINT ck_var_precio CHECK (precio_venta >= 0.00),
    CONSTRAINT ck_var_costo CHECK (costo_promedio >= 0.0000),
    INDEX idx_var_prod_act (producto_id, activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. Componentes de combos / kits
CREATE TABLE producto_kit_componente (
    id                     BIGINT         NOT NULL AUTO_INCREMENT,
    kit_producto_id        BIGINT         NOT NULL,
    componente_variante_id BIGINT         NOT NULL,
    cantidad               DECIMAL(15, 4) NOT NULL,
    CONSTRAINT pk_kit_comp PRIMARY KEY (id),
    CONSTRAINT fk_kit_producto FOREIGN KEY (kit_producto_id) REFERENCES producto (id) ON DELETE CASCADE,
    CONSTRAINT fk_kit_componente FOREIGN KEY (componente_variante_id) REFERENCES producto_variante (id),
    CONSTRAINT uk_kit_comp UNIQUE (kit_producto_id, componente_variante_id),
    CONSTRAINT ck_kit_cant CHECK (cantidad > 0.0000),
    INDEX idx_kit_comp_var (componente_variante_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 5. Listas de precios por segmento o volumen
CREATE TABLE lista_precio (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(40)  NOT NULL,
    nombre              VARCHAR(120) NOT NULL,
    segmento            VARCHAR(40)  NOT NULL DEFAULT 'GENERAL',
    moneda              CHAR(3)      NOT NULL DEFAULT 'PEN',
    vigente_desde       DATE         NULL,
    vigente_hasta       DATE         NULL,
    prioridad           INT          NOT NULL DEFAULT 10,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_lista_precio PRIMARY KEY (id),
    CONSTRAINT uk_lp_codigo UNIQUE (codigo),
    INDEX idx_lp_seg_act (segmento, activo, prioridad)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lista_precio_item (
    id                   BIGINT         NOT NULL AUTO_INCREMENT,
    lista_precio_id      BIGINT         NOT NULL,
    variante_id          BIGINT         NOT NULL,
    cantidad_minima      DECIMAL(15, 4) NOT NULL DEFAULT 1.0000,
    precio_fijo          DECIMAL(15, 2) NULL,
    descuento_porcentaje DECIMAL(5, 2)  NULL,
    CONSTRAINT pk_lista_precio_item PRIMARY KEY (id),
    CONSTRAINT fk_lpi_lista FOREIGN KEY (lista_precio_id) REFERENCES lista_precio (id) ON DELETE CASCADE,
    CONSTRAINT fk_lpi_variante FOREIGN KEY (variante_id) REFERENCES producto_variante (id) ON DELETE CASCADE,
    CONSTRAINT uk_lpi_var_cant UNIQUE (lista_precio_id, variante_id, cantidad_minima),
    CONSTRAINT ck_lpi_cant CHECK (cantidad_minima > 0.0000),
    CONSTRAINT ck_lpi_desc CHECK (descuento_porcentaje IS NULL OR (descuento_porcentaje >= 0.00 AND descuento_porcentaje <= 100.00)),
    INDEX idx_lpi_variante (variante_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 6. Almacenes y ubicaciones internas (M7)
CREATE TABLE almacen (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(30)  NOT NULL,
    nombre              VARCHAR(120) NOT NULL,
    direccion           VARCHAR(255) NULL,
    tipo                VARCHAR(20)  NOT NULL DEFAULT 'FISICO',
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_almacen PRIMARY KEY (id),
    CONSTRAINT uk_almacen_cod UNIQUE (codigo),
    CONSTRAINT ck_almacen_tipo CHECK (tipo IN ('FISICO', 'TRANSITO', 'VIRTUAL')),
    INDEX idx_almacen_act (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ubicacion (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    almacen_id          BIGINT       NOT NULL,
    codigo              VARCHAR(40)  NOT NULL,
    nombre              VARCHAR(120) NOT NULL,
    tipo                VARCHAR(20)  NOT NULL DEFAULT 'INTERNA',
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_ubicacion PRIMARY KEY (id),
    CONSTRAINT fk_ubic_almacen FOREIGN KEY (almacen_id) REFERENCES almacen (id) ON DELETE CASCADE,
    CONSTRAINT uk_ubic_alm_cod UNIQUE (almacen_id, codigo),
    CONSTRAINT ck_ubic_tipo CHECK (tipo IN ('INTERNA', 'RECEPCION', 'DESPACHO', 'MERMA')),
    INDEX idx_ubic_alm_act (almacen_id, activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 7. Lotes y numeros de serie con trazabilidad y vencimiento
CREATE TABLE lote_serie (
    id                  BIGINT      NOT NULL AUTO_INCREMENT,
    variante_id         BIGINT      NOT NULL,
    codigo              VARCHAR(80) NOT NULL,
    tipo                VARCHAR(10) NOT NULL DEFAULT 'LOTE',
    fecha_fabricacion   DATE        NULL,
    fecha_vencimiento   DATE        NULL,
    activo              TINYINT(1)  NOT NULL DEFAULT 1,
    creado_por          BIGINT      NULL,
    fecha_creacion      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT      NULL,
    fecha_actualizacion DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_lote_serie PRIMARY KEY (id),
    CONSTRAINT fk_lote_variante FOREIGN KEY (variante_id) REFERENCES producto_variante (id),
    CONSTRAINT uk_lote_var_cod UNIQUE (variante_id, codigo),
    CONSTRAINT ck_lote_tipo CHECK (tipo IN ('LOTE', 'SERIE')),
    INDEX idx_lote_venc (fecha_vencimiento, activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 8. Existencias por variante, ubicacion y lote (bloqueo pesimista sin stock negativo)
CREATE TABLE existencia (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    variante_id         BIGINT         NOT NULL,
    ubicacion_id        BIGINT         NOT NULL,
    lote_id             BIGINT         NULL,
    lote_key            BIGINT         NOT NULL DEFAULT 0,
    cant_fisica         DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    cant_reservada      DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    fecha_actualizacion DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_existencia PRIMARY KEY (id),
    CONSTRAINT fk_exist_variante FOREIGN KEY (variante_id) REFERENCES producto_variante (id),
    CONSTRAINT fk_exist_ubicacion FOREIGN KEY (ubicacion_id) REFERENCES ubicacion (id),
    CONSTRAINT fk_exist_lote FOREIGN KEY (lote_id) REFERENCES lote_serie (id),
    CONSTRAINT uk_exist_var_ubi_lot UNIQUE (variante_id, ubicacion_id, lote_key),
    CONSTRAINT ck_exist_no_neg CHECK (cant_fisica >= 0.0000 AND cant_reservada >= 0.0000),
    CONSTRAINT ck_exist_res_fis CHECK (cant_reservada <= cant_fisica),
    INDEX idx_exist_ubic (ubicacion_id),
    INDEX idx_exist_lote (lote_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 9. Movimientos de stock INMUTABLES (Kardex - prohibido UPDATE/DELETE)
CREATE TABLE movimiento_stock (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    tipo             VARCHAR(20)    NOT NULL,
    variante_id      BIGINT         NOT NULL,
    ubic_origen_id   BIGINT         NULL,
    ubic_destino_id  BIGINT         NULL,
    lote_id          BIGINT         NULL,
    cantidad         DECIMAL(15, 4) NOT NULL,
    costo_unitario   DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    saldo_resultante DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    motivo           VARCHAR(255)   NOT NULL,
    doc_origen_tipo  VARCHAR(30)    NULL,
    doc_origen_id    BIGINT         NULL,
    usuario_id       BIGINT         NULL,
    username         VARCHAR(50)    NULL,
    fecha            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_movimiento_stock PRIMARY KEY (id),
    CONSTRAINT fk_mov_variante FOREIGN KEY (variante_id) REFERENCES producto_variante (id),
    CONSTRAINT fk_mov_origen FOREIGN KEY (ubic_origen_id) REFERENCES ubicacion (id),
    CONSTRAINT fk_mov_destino FOREIGN KEY (ubic_destino_id) REFERENCES ubicacion (id),
    CONSTRAINT fk_mov_lote FOREIGN KEY (lote_id) REFERENCES lote_serie (id),
    CONSTRAINT fk_mov_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT ck_mov_tipo CHECK (tipo IN ('ENTRADA', 'SALIDA', 'TRANSFERENCIA', 'AJUSTE', 'DEVOLUCION')),
    CONSTRAINT ck_mov_cant_pos CHECK (cantidad > 0.0000),
    CONSTRAINT ck_mov_costo_no_neg CHECK (costo_unitario >= 0.0000),
    INDEX idx_mov_kardex (variante_id, fecha, id),
    INDEX idx_mov_origen (ubic_origen_id),
    INDEX idx_mov_destino (ubic_destino_id),
    INDEX idx_mov_lote (lote_id),
    INDEX idx_mov_doc (doc_origen_tipo, doc_origen_id),
    INDEX idx_mov_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 10. Reglas de reabastecimiento (alertas de stock bajo)
CREATE TABLE regla_reabastecimiento (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    variante_id         BIGINT         NOT NULL,
    almacen_id          BIGINT         NOT NULL,
    stock_minimo        DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    stock_maximo        DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    cantidad_reorden    DECIMAL(15, 4) NOT NULL DEFAULT 1.0000,
    activo              TINYINT(1)     NOT NULL DEFAULT 1,
    creado_por          BIGINT         NULL,
    fecha_creacion      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT         NULL,
    fecha_actualizacion DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_regla_reab PRIMARY KEY (id),
    CONSTRAINT fk_reab_variante FOREIGN KEY (variante_id) REFERENCES producto_variante (id) ON DELETE CASCADE,
    CONSTRAINT fk_reab_almacen FOREIGN KEY (almacen_id) REFERENCES almacen (id) ON DELETE CASCADE,
    CONSTRAINT uk_reab_var_alm UNIQUE (variante_id, almacen_id),
    CONSTRAINT ck_reab_min CHECK (stock_minimo >= 0.0000 AND stock_maximo >= stock_minimo),
    CONSTRAINT ck_reab_reord CHECK (cantidad_reorden > 0.0000),
    INDEX idx_reab_almacen (almacen_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 11. Conteo fisico de inventario con flujo de aprobacion
CREATE TABLE conteo_fisico (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    serie               VARCHAR(20)  NOT NULL,
    numero              INT          NOT NULL,
    codigo_documento    VARCHAR(40)  NOT NULL,
    almacen_id          BIGINT       NOT NULL,
    estado              VARCHAR(20)  NOT NULL DEFAULT 'BORRADOR',
    observaciones       VARCHAR(500) NULL,
    aprobado_por        BIGINT       NULL,
    fecha_aprobacion    DATETIME(6)  NULL,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_conteo_fisico PRIMARY KEY (id),
    CONSTRAINT uk_conteo_cod UNIQUE (codigo_documento),
    CONSTRAINT uk_conteo_ser_num UNIQUE (serie, numero),
    CONSTRAINT fk_conteo_almacen FOREIGN KEY (almacen_id) REFERENCES almacen (id),
    CONSTRAINT fk_conteo_aprobador FOREIGN KEY (aprobado_por) REFERENCES usuario (id) ON DELETE SET NULL,
    CONSTRAINT ck_conteo_estado CHECK (estado IN ('BORRADOR', 'EN_CONTEO', 'APROBADO', 'CANCELADO')),
    INDEX idx_conteo_alm_est (almacen_id, estado),
    INDEX idx_conteo_aprob (aprobado_por)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE conteo_fisico_linea (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    conteo_id    BIGINT         NOT NULL,
    variante_id  BIGINT         NOT NULL,
    ubicacion_id BIGINT         NOT NULL,
    lote_id      BIGINT         NULL,
    cant_sistema DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    cant_contada DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    diferencia   DECIMAL(15, 4) NOT NULL DEFAULT 0.0000,
    CONSTRAINT pk_conteo_linea PRIMARY KEY (id),
    CONSTRAINT fk_clin_conteo FOREIGN KEY (conteo_id) REFERENCES conteo_fisico (id) ON DELETE CASCADE,
    CONSTRAINT fk_clin_variante FOREIGN KEY (variante_id) REFERENCES producto_variante (id),
    CONSTRAINT fk_clin_ubicacion FOREIGN KEY (ubicacion_id) REFERENCES ubicacion (id),
    CONSTRAINT fk_clin_lote FOREIGN KEY (lote_id) REFERENCES lote_serie (id),
    CONSTRAINT ck_clin_contada CHECK (cant_contada >= 0.0000),
    INDEX idx_clin_conteo (conteo_id),
    INDEX idx_clin_variante (variante_id),
    INDEX idx_clin_ubicacion (ubicacion_id),
    INDEX idx_clin_lote (lote_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =============================================================================
-- Catalogo inicial base: Almacen Principal + Ubicaciones + Categoria Raiz
-- =============================================================================

INSERT INTO almacen (codigo, nombre, direccion, tipo, activo) VALUES
    ('ALM-PRI', 'Almacen Principal Lima', 'Av. Industrial 450, Ate, Lima', 'FISICO', 1),
    ('ALM-NOR', 'Almacen Sucursal Norte', 'Panamericana Norte Km 18, Los Olivos', 'FISICO', 1);

INSERT INTO ubicacion (almacen_id, codigo, nombre, tipo, activo)
SELECT a.id, 'A1-STOCK', 'Pasillo A1 · Stock Disponible', 'INTERNA', 1
FROM almacen a WHERE a.codigo = 'ALM-PRI';

INSERT INTO ubicacion (almacen_id, codigo, nombre, tipo, activo)
SELECT a.id, 'A1-RECEP', 'Zona de Recepcion', 'RECEPCION', 1
FROM almacen a WHERE a.codigo = 'ALM-PRI';

INSERT INTO ubicacion (almacen_id, codigo, nombre, tipo, activo)
SELECT a.id, 'N1-STOCK', 'Stock Principal Norte', 'INTERNA', 1
FROM almacen a WHERE a.codigo = 'ALM-NOR';

INSERT INTO lista_precio (codigo, nombre, segmento, moneda, prioridad, activo) VALUES
    ('LP-GENERAL',   'Lista General Publico',       'GENERAL',   'PEN', 100, 1),
    ('LP-MAYORISTA', 'Lista Mayorista por Volumen', 'MAYORISTA', 'PEN',  20, 1),
    ('LP-VIP',       'Lista Clientes VIP',          'VIP',       'PEN',  10, 1);
