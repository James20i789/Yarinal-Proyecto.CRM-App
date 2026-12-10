-- =============================================================================
-- Flyway V2: Modulo M13 Seguridad y Administracion (MySQL 8.4 LTS)
-- Reglas: snake_case minuscula, identificadores <= 30 caracteres, fechas UTC
-- =============================================================================

-- 1. Roles del sistema (7 roles base + soporte de consulta)
CREATE TABLE rol (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    codigo      VARCHAR(30)  NOT NULL,
    nombre      VARCHAR(80)  NOT NULL,
    descripcion VARCHAR(255) NULL,
    es_sistema  TINYINT(1)   NOT NULL DEFAULT 1,
    CONSTRAINT pk_rol PRIMARY KEY (id),
    CONSTRAINT uk_rol_codigo UNIQUE (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. Permisos granulares por modulo y accion
CREATE TABLE permiso (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    codigo      VARCHAR(60)  NOT NULL,
    modulo      VARCHAR(30)  NOT NULL,
    accion      VARCHAR(30)  NOT NULL,
    descripcion VARCHAR(255) NULL,
    CONSTRAINT pk_permiso PRIMARY KEY (id),
    CONSTRAINT uk_permiso_codigo UNIQUE (codigo),
    CONSTRAINT uk_permiso_mod_acc UNIQUE (modulo, accion),
    CONSTRAINT ck_permiso_accion CHECK (accion IN ('LEER', 'CREAR', 'EDITAR', 'ELIMINAR', 'APROBAR', 'EXPORTAR'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. Relacion Rol x Permiso
CREATE TABLE rol_permiso (
    rol_id     BIGINT NOT NULL,
    permiso_id BIGINT NOT NULL,
    CONSTRAINT pk_rol_permiso PRIMARY KEY (rol_id, permiso_id),
    CONSTRAINT fk_rol_perm_rol FOREIGN KEY (rol_id) REFERENCES rol (id) ON DELETE CASCADE,
    CONSTRAINT fk_rol_perm_permiso FOREIGN KEY (permiso_id) REFERENCES permiso (id) ON DELETE CASCADE,
    -- Indice FK inverso: consulta de roles que poseen un permiso especifico
    INDEX idx_rol_perm_permiso (permiso_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. Usuarios con control de bloqueo tras intentos fallidos
CREATE TABLE usuario (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    username            VARCHAR(50)  NOT NULL,
    email               VARCHAR(150) NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    nombre_completo     VARCHAR(150) NOT NULL,
    telefono            VARCHAR(30)  NULL,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    intentos_fallidos   INT          NOT NULL DEFAULT 0,
    bloqueado_hasta     DATETIME(6)  NULL,
    ultimo_acceso       DATETIME(6)  NULL,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_usuario PRIMARY KEY (id),
    CONSTRAINT uk_usuario_username UNIQUE (username),
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT ck_usr_intentos_no_neg CHECK (intentos_fallidos >= 0),
    -- Indice compuesto: listado paginado filtrando por estado activo y orden de alta
    INDEX idx_usuario_act_fecha (activo, fecha_creacion),
    -- Indice busqueda por nombre completo en listados administrativos
    INDEX idx_usuario_nombre (nombre_completo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 5. Relacion Usuario x Rol
CREATE TABLE usuario_rol (
    usuario_id BIGINT NOT NULL,
    rol_id     BIGINT NOT NULL,
    CONSTRAINT pk_usuario_rol PRIMARY KEY (usuario_id, rol_id),
    CONSTRAINT fk_usr_rol_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT fk_usr_rol_rol FOREIGN KEY (rol_id) REFERENCES rol (id),
    -- Indice FK inverso: listado de usuarios por rol
    INDEX idx_usr_rol_rol (rol_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 6. Equipos de trabajo (con puntero round-robin para asignacion automatica)
CREATE TABLE equipo (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    nombre              VARCHAR(80)  NOT NULL,
    descripcion         VARCHAR(255) NULL,
    activo              TINYINT(1)   NOT NULL DEFAULT 1,
    ultimo_asignado_id  BIGINT       NULL,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_equipo PRIMARY KEY (id),
    CONSTRAINT uk_equipo_nombre UNIQUE (nombre),
    CONSTRAINT fk_equipo_ult_usr FOREIGN KEY (ultimo_asignado_id) REFERENCES usuario (id) ON DELETE SET NULL,
    -- Indice FK: verificacion de integridad al desactivar/reasignar usuario puntero
    INDEX idx_equipo_ult_usr (ultimo_asignado_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 7. Miembros por equipo (con liderazgo y orden de turno round-robin)
CREATE TABLE equipo_miembro (
    equipo_id     BIGINT      NOT NULL,
    usuario_id    BIGINT      NOT NULL,
    es_lider      TINYINT(1)  NOT NULL DEFAULT 0,
    orden         INT         NOT NULL DEFAULT 1,
    fecha_ingreso DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_equipo_miembro PRIMARY KEY (equipo_id, usuario_id),
    CONSTRAINT fk_eq_miem_equipo FOREIGN KEY (equipo_id) REFERENCES equipo (id) ON DELETE CASCADE,
    CONSTRAINT fk_eq_miem_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_eq_miem_orden CHECK (orden >= 1),
    -- Indice FK inverso: consulta de equipos a los que pertenece un usuario
    INDEX idx_eq_miem_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 8. Refresh tokens rotativos almacenados como hash SHA-256
CREATE TABLE refresh_token (
    id                   BIGINT      NOT NULL AUTO_INCREMENT,
    usuario_id           BIGINT      NOT NULL,
    token_hash           VARCHAR(64) NOT NULL,
    expira_en            DATETIME(6) NOT NULL,
    revocado             TINYINT(1)  NOT NULL DEFAULT 0,
    reemplazado_por_hash VARCHAR(64) NULL,
    fecha_creacion       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_refresh_token PRIMARY KEY (id),
    CONSTRAINT uk_reftok_hash UNIQUE (token_hash),
    CONSTRAINT fk_reftok_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    -- Indice compuesto: revocacion masiva de sesiones activas de un usuario
    INDEX idx_reftok_usr_rev (usuario_id, revocado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 9. Bitacora de auditoria de cambios criticos y seguridad
CREATE TABLE auditoria (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    entidad    VARCHAR(40) NOT NULL,
    entidad_id BIGINT      NULL,
    accion     VARCHAR(30) NOT NULL,
    usuario_id BIGINT      NULL,
    username   VARCHAR(50) NULL,
    fecha      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ip_hash    VARCHAR(64) NULL,
    cambios    JSON        NULL,
    CONSTRAINT pk_auditoria PRIMARY KEY (id),
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE SET NULL,
    -- Indice: historial cronologico de una entidad especifica
    INDEX idx_aud_ent_fecha (entidad, entidad_id, fecha),
    -- Indice: actividad auditada por usuario y rango de fechas
    INDEX idx_aud_usr_fecha (usuario_id, fecha),
    -- Indice: filtrado de eventos de seguridad por tipo de accion y fecha
    INDEX idx_aud_acc_fecha (accion, fecha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 10. Impuestos configurables (ej. IGV 18%, Exonerado, Inafecto)
CREATE TABLE impuesto (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    codigo              VARCHAR(20)   NOT NULL,
    nombre              VARCHAR(80)   NOT NULL,
    tasa                DECIMAL(5, 2) NOT NULL,
    tipo                VARCHAR(30)   NOT NULL,
    por_defecto         TINYINT(1)    NOT NULL DEFAULT 0,
    activo              TINYINT(1)    NOT NULL DEFAULT 1,
    creado_por          BIGINT        NULL,
    fecha_creacion      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT        NULL,
    fecha_actualizacion DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_impuesto PRIMARY KEY (id),
    CONSTRAINT uk_impuesto_codigo UNIQUE (codigo),
    CONSTRAINT ck_impuesto_tasa CHECK (tasa >= 0.00 AND tasa <= 100.00),
    CONSTRAINT ck_impuesto_tipo CHECK (tipo IN ('AFECTO', 'EXONERADO', 'INAFECTO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 11. Configuracion unica de empresa (singleton id = 1)
CREATE TABLE configuracion_empresa (
    id                  BIGINT       NOT NULL,
    nombre_comercial    VARCHAR(150) NOT NULL,
    razon_social        VARCHAR(200) NOT NULL,
    ruc                 VARCHAR(20)  NOT NULL,
    direccion_fiscal    VARCHAR(255) NULL,
    telefono            VARCHAR(30)  NULL,
    email_contacto      VARCHAR(150) NULL,
    moneda              CHAR(3)      NOT NULL DEFAULT 'PEN',
    zona_horaria        VARCHAR(50)  NOT NULL DEFAULT 'America/Lima',
    impuesto_defecto_id BIGINT       NOT NULL,
    logo_url            VARCHAR(255) NULL,
    creado_por          BIGINT       NULL,
    fecha_creacion      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por     BIGINT       NULL,
    fecha_actualizacion DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version             INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_config_empresa PRIMARY KEY (id),
    CONSTRAINT ck_cfg_emp_unica CHECK (id = 1),
    CONSTRAINT fk_cfg_emp_impuesto FOREIGN KEY (impuesto_defecto_id) REFERENCES impuesto (id),
    -- Indice FK hacia impuesto por defecto
    INDEX idx_cfg_emp_imp (impuesto_defecto_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 12. Series y correlativos transaccionales de documentos
CREATE TABLE serie_documento (
    id                   BIGINT      NOT NULL AUTO_INCREMENT,
    tipo_documento       VARCHAR(20) NOT NULL,
    serie                VARCHAR(10) NOT NULL,
    correlativo_actual   INT         NOT NULL DEFAULT 0,
    longitud_correlativo INT         NOT NULL DEFAULT 6,
    activo               TINYINT(1)  NOT NULL DEFAULT 1,
    creado_por           BIGINT      NULL,
    fecha_creacion       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    actualizado_por      BIGINT      NULL,
    fecha_actualizacion  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version              INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_serie_documento PRIMARY KEY (id),
    CONSTRAINT uk_serie_doc_tipo UNIQUE (tipo_documento, serie),
    CONSTRAINT ck_serie_corr_no_neg CHECK (correlativo_actual >= 0),
    CONSTRAINT ck_serie_long_rango CHECK (longitud_correlativo BETWEEN 4 AND 10),
    CONSTRAINT ck_serie_tipo_doc CHECK (tipo_documento IN ('COT', 'PED', 'FAC', 'NC', 'OC', 'REC', 'ENT', 'DEV', 'TKT', 'CNT', 'PAG'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- =============================================================================
-- Datos estructurales base de seguridad y configuracion
-- =============================================================================

INSERT INTO rol (codigo, nombre, descripcion, es_sistema) VALUES
    ('ADMIN',          'Administrador General',   'Control total de usuarios, configuracion y todos los modulos', 1),
    ('GERENTE_VENTAS', 'Gerente Comercial',       'Gestion integral comercial, aprobaciones comerciales y reportes', 1),
    ('VENDEDOR',       'Ejecutivo de Ventas',     'Gestion de cartera propia, leads, oportunidades, cotizaciones y pedidos', 1),
    ('ALMACENERO',     'Responsable de Almacen',  'Gestion de existencias, movimientos, recepciones, entregas y conteos', 1),
    ('COMPRAS',        'Analista de Compras',     'Gestion de proveedores, catalogo y ordenes de compra', 1),
    ('SOPORTE',        'Agente Postventa',        'Atencion de tickets con SLA y consulta de clientes y pedidos', 1),
    ('SOLO_LECTURA',   'Consulta Solo Lectura',   'Visualizacion transversal sin permisos de modificacion ni administracion', 1);

INSERT INTO permiso (codigo, modulo, accion, descripcion) VALUES
    ('ADMIN:LEER',             'ADMIN',          'LEER',     'Consultar usuarios, roles, equipos y configuracion'),
    ('ADMIN:CREAR',            'ADMIN',          'CREAR',    'Crear usuarios, equipos, impuestos y series'),
    ('ADMIN:EDITAR',           'ADMIN',          'EDITAR',   'Modificar usuarios, permisos, equipos y configuracion'),
    ('ADMIN:ELIMINAR',         'ADMIN',          'ELIMINAR', 'Desactivar o eliminar recursos administrativos'),
    ('AUDITORIA:LEER',         'AUDITORIA',      'LEER',     'Consultar bitacora de auditoria'),
    ('AUDITORIA:EXPORTAR',     'AUDITORIA',      'EXPORTAR', 'Exportar registros de auditoria'),
    ('CRM:LEER',               'CRM',            'LEER',     'Consultar contactos, empresas y ficha 360'),
    ('CRM:CREAR',              'CRM',            'CREAR',    'Registrar contactos y empresas'),
    ('CRM:EDITAR',             'CRM',            'EDITAR',   'Editar contactos, empresas y fusionar duplicados'),
    ('CRM:ELIMINAR',           'CRM',            'ELIMINAR', 'Archivar o anonimizar contactos y empresas'),
    ('CRM:EXPORTAR',           'CRM',            'EXPORTAR', 'Exportar listados de contactos y empresas'),
    ('LEAD:LEER',              'LEAD',           'LEER',     'Consultar bandeja de leads e importaciones'),
    ('LEAD:CREAR',             'LEAD',           'CREAR',    'Crear e importar leads'),
    ('LEAD:EDITAR',            'LEAD',           'EDITAR',   'Calificar, asignar y convertir leads'),
    ('LEAD:ELIMINAR',          'LEAD',           'ELIMINAR', 'Descartar o eliminar leads'),
    ('LEAD:EXPORTAR',          'LEAD',           'EXPORTAR', 'Exportar bandeja de leads'),
    ('PIPELINE:LEER',          'PIPELINE',       'LEER',     'Consultar tablero kanban, oportunidades y pronostico'),
    ('PIPELINE:CREAR',         'PIPELINE',       'CREAR',    'Crear oportunidades y pipelines'),
    ('PIPELINE:EDITAR',        'PIPELINE',       'EDITAR',   'Mover etapas, editar y cerrar oportunidades'),
    ('PIPELINE:ELIMINAR',      'PIPELINE',       'ELIMINAR', 'Reabrir o eliminar oportunidades y configurar etapas'),
    ('PIPELINE:EXPORTAR',      'PIPELINE',       'EXPORTAR', 'Exportar oportunidades'),
    ('ACTIVIDAD:LEER',         'ACTIVIDAD',      'LEER',     'Consultar linea de tiempo, actividades y tareas'),
    ('ACTIVIDAD:CREAR',        'ACTIVIDAD',      'CREAR',    'Registrar actividades y crear tareas'),
    ('ACTIVIDAD:EDITAR',       'ACTIVIDAD',      'EDITAR',   'Actualizar y completar tareas'),
    ('ACTIVIDAD:ELIMINAR',     'ACTIVIDAD',      'ELIMINAR', 'Eliminar tareas o notas'),
    ('AUTOMATIZACION:LEER',    'AUTOMATIZACION', 'LEER',     'Consultar reglas, plantillas y ejecuciones'),
    ('AUTOMATIZACION:CREAR',   'AUTOMATIZACION', 'CREAR',    'Crear reglas y plantillas de correo'),
    ('AUTOMATIZACION:EDITAR',  'AUTOMATIZACION', 'EDITAR',   'Activar, desactivar o editar reglas'),
    ('AUTOMATIZACION:ELIMINAR','AUTOMATIZACION', 'ELIMINAR', 'Eliminar reglas de automatizacion'),
    ('CATALOGO:LEER',          'CATALOGO',       'LEER',     'Consultar categorias, productos y listas de precios'),
    ('CATALOGO:CREAR',         'CATALOGO',       'CREAR',    'Crear categorias, productos y variantes'),
    ('CATALOGO:EDITAR',        'CATALOGO',       'EDITAR',   'Editar productos, variantes y listas de precios'),
    ('CATALOGO:ELIMINAR',      'CATALOGO',       'ELIMINAR', 'Desactivar productos o categorias'),
    ('INVENTARIO:LEER',        'INVENTARIO',     'LEER',     'Consultar almacenes, existencias y kardex'),
    ('INVENTARIO:CREAR',       'INVENTARIO',     'CREAR',    'Crear almacenes, movimientos y conteos fisicos'),
    ('INVENTARIO:EDITAR',      'INVENTARIO',     'EDITAR',   'Actualizar ubicaciones, reglas de stock y conteos'),
    ('INVENTARIO:APROBAR',     'INVENTARIO',     'APROBAR',  'Aprobar ajustes de inventario fisico'),
    ('INVENTARIO:EXPORTAR',    'INVENTARIO',     'EXPORTAR', 'Exportar kardex y existencias'),
    ('COMPRA:LEER',            'COMPRA',         'LEER',     'Consultar proveedores y ordenes de compra'),
    ('COMPRA:CREAR',           'COMPRA',         'CREAR',    'Crear proveedores y ordenes de compra'),
    ('COMPRA:EDITAR',          'COMPRA',         'EDITAR',   'Confirmar compras y registrar recepciones'),
    ('COMPRA:ELIMINAR',        'COMPRA',         'ELIMINAR', 'Cancelar ordenes de compra'),
    ('VENTA:LEER',             'VENTA',          'LEER',     'Consultar cotizaciones, pedidos y entregas'),
    ('VENTA:CREAR',            'VENTA',          'CREAR',    'Crear cotizaciones y pedidos'),
    ('VENTA:EDITAR',           'VENTA',          'EDITAR',   'Confirmar pedidos y registrar entregas/devoluciones'),
    ('VENTA:ELIMINAR',         'VENTA',          'ELIMINAR', 'Cancelar pedidos o rechazar cotizaciones'),
    ('VENTA:EXPORTAR',         'VENTA',          'EXPORTAR', 'Exportar cotizaciones y pedidos'),
    ('FACTURACION:LEER',       'FACTURACION',    'LEER',     'Consultar comprobantes, pagos y cuentas por cobrar'),
    ('FACTURACION:CREAR',      'FACTURACION',    'CREAR',    'Emitir comprobantes, pagos y notas de credito'),
    ('FACTURACION:ELIMINAR',   'FACTURACION',    'ELIMINAR', 'Anular comprobantes revirtiendo pagos y stock'),
    ('FACTURACION:EXPORTAR',   'FACTURACION',    'EXPORTAR', 'Exportar facturacion y cobranza'),
    ('POSTVENTA:LEER',         'POSTVENTA',      'LEER',     'Consultar tickets y politicas SLA'),
    ('POSTVENTA:CREAR',        'POSTVENTA',      'CREAR',    'Abrir tickets de soporte'),
    ('POSTVENTA:EDITAR',       'POSTVENTA',      'EDITAR',   'Gestionar estados, respuestas y asignacion de tickets'),
    ('POSTVENTA:ELIMINAR',     'POSTVENTA',      'ELIMINAR', 'Cerrar o eliminar categorias SLA'),
    ('REPORTE:LEER',           'REPORTE',        'LEER',     'Consultar dashboards y reportes'),
    ('REPORTE:EXPORTAR',       'REPORTE',        'EXPORTAR', 'Exportar reportes en CSV');

-- ADMIN: todos los permisos
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r CROSS JOIN permiso p WHERE r.codigo = 'ADMIN';

-- GERENTE_VENTAS
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN (
    'ADMIN:LEER', 'AUDITORIA:LEER',
    'CRM:LEER', 'CRM:CREAR', 'CRM:EDITAR', 'CRM:ELIMINAR', 'CRM:EXPORTAR',
    'LEAD:LEER', 'LEAD:CREAR', 'LEAD:EDITAR', 'LEAD:ELIMINAR', 'LEAD:EXPORTAR',
    'PIPELINE:LEER', 'PIPELINE:CREAR', 'PIPELINE:EDITAR', 'PIPELINE:ELIMINAR', 'PIPELINE:EXPORTAR',
    'ACTIVIDAD:LEER', 'ACTIVIDAD:CREAR', 'ACTIVIDAD:EDITAR', 'ACTIVIDAD:ELIMINAR',
    'AUTOMATIZACION:LEER', 'AUTOMATIZACION:CREAR', 'AUTOMATIZACION:EDITAR',
    'CATALOGO:LEER', 'CATALOGO:EDITAR',
    'INVENTARIO:LEER', 'COMPRA:LEER',
    'VENTA:LEER', 'VENTA:CREAR', 'VENTA:EDITAR', 'VENTA:ELIMINAR', 'VENTA:EXPORTAR',
    'FACTURACION:LEER', 'FACTURACION:CREAR', 'FACTURACION:ELIMINAR', 'FACTURACION:EXPORTAR',
    'POSTVENTA:LEER',
    'REPORTE:LEER', 'REPORTE:EXPORTAR'
) WHERE r.codigo = 'GERENTE_VENTAS';

-- VENDEDOR
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN (
    'CRM:LEER', 'CRM:CREAR', 'CRM:EDITAR',
    'LEAD:LEER', 'LEAD:CREAR', 'LEAD:EDITAR',
    'PIPELINE:LEER', 'PIPELINE:CREAR', 'PIPELINE:EDITAR',
    'ACTIVIDAD:LEER', 'ACTIVIDAD:CREAR', 'ACTIVIDAD:EDITAR',
    'CATALOGO:LEER', 'INVENTARIO:LEER',
    'VENTA:LEER', 'VENTA:CREAR', 'VENTA:EDITAR',
    'FACTURACION:LEER',
    'POSTVENTA:LEER', 'POSTVENTA:CREAR',
    'REPORTE:LEER'
) WHERE r.codigo = 'VENDEDOR';

-- ALMACENERO
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN (
    'CRM:LEER',
    'ACTIVIDAD:LEER', 'ACTIVIDAD:CREAR', 'ACTIVIDAD:EDITAR',
    'CATALOGO:LEER', 'CATALOGO:CREAR', 'CATALOGO:EDITAR',
    'INVENTARIO:LEER', 'INVENTARIO:CREAR', 'INVENTARIO:EDITAR',
    'COMPRA:LEER', 'COMPRA:EDITAR',
    'VENTA:LEER', 'VENTA:EDITAR',
    'REPORTE:LEER'
) WHERE r.codigo = 'ALMACENERO';

-- COMPRAS
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN (
    'CRM:LEER',
    'ACTIVIDAD:LEER', 'ACTIVIDAD:CREAR', 'ACTIVIDAD:EDITAR',
    'CATALOGO:LEER', 'CATALOGO:CREAR', 'CATALOGO:EDITAR',
    'INVENTARIO:LEER',
    'COMPRA:LEER', 'COMPRA:CREAR', 'COMPRA:EDITAR', 'COMPRA:ELIMINAR',
    'VENTA:LEER',
    'REPORTE:LEER'
) WHERE r.codigo = 'COMPRAS';

-- SOPORTE
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN (
    'CRM:LEER', 'CRM:EDITAR',
    'LEAD:LEER',
    'ACTIVIDAD:LEER', 'ACTIVIDAD:CREAR', 'ACTIVIDAD:EDITAR',
    'CATALOGO:LEER', 'VENTA:LEER', 'FACTURACION:LEER',
    'POSTVENTA:LEER', 'POSTVENTA:CREAR', 'POSTVENTA:EDITAR',
    'REPORTE:LEER'
) WHERE r.codigo = 'SOPORTE';

-- SOLO_LECTURA (lectura de modulos de negocio, sin ADMIN ni AUDITORIA)
INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p ON p.codigo IN (
    'CRM:LEER', 'LEAD:LEER', 'PIPELINE:LEER', 'ACTIVIDAD:LEER',
    'AUTOMATIZACION:LEER', 'CATALOGO:LEER', 'INVENTARIO:LEER',
    'COMPRA:LEER', 'VENTA:LEER', 'FACTURACION:LEER', 'POSTVENTA:LEER', 'REPORTE:LEER'
) WHERE r.codigo = 'SOLO_LECTURA';

-- Impuestos base (Peru: IGV 18%, Exonerado e Inafecto)
INSERT INTO impuesto (codigo, nombre, tasa, tipo, por_defecto, activo) VALUES
    ('IGV18', 'IGV 18%',       18.00, 'AFECTO',    1, 1),
    ('EXO',   'Exonerado 0%',   0.00, 'EXONERADO', 0, 1),
    ('INA',   'Inafecto 0%',    0.00, 'INAFECTO',  0, 1);

-- Configuracion unica de empresa
INSERT INTO configuracion_empresa (
    id, nombre_comercial, razon_social, ruc, direccion_fiscal,
    telefono, email_contacto, moneda, zona_horaria, impuesto_defecto_id
)
SELECT 1, 'Yarinal CRM App', 'Yarinal Comercial S.A.C.', '20601234567',
       'Av. Javier Prado Este 1234, San Isidro, Lima', '+51 1 7001234',
       'contacto@yarinal.pe', 'PEN', 'America/Lima', i.id
FROM impuesto i WHERE i.codigo = 'IGV18';

-- Series transaccionales predeterminadas por tipo de documento
INSERT INTO serie_documento (tipo_documento, serie, correlativo_actual, longitud_correlativo, activo) VALUES
    ('COT', 'COT01', 0, 6, 1),
    ('PED', 'PED01', 0, 6, 1),
    ('FAC', 'B001',  0, 6, 1),
    ('NC',  'NC01',  0, 6, 1),
    ('OC',  'OC01',  0, 6, 1),
    ('REC', 'REC01', 0, 6, 1),
    ('ENT', 'ENT01', 0, 6, 1),
    ('DEV', 'DEV01', 0, 6, 1),
    ('TKT', 'TKT01', 0, 6, 1),
    ('CNT', 'CNT01', 0, 6, 1),
    ('PAG', 'PAG01', 0, 6, 1);
