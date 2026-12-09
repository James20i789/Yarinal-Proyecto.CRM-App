# Modelo de Datos y Diccionario ER · Yarinal CRM App

Motor activo (bloqueado tras Fase 0): **MySQL 8.4 LTS** (`InnoDB`, `utf8mb4_0900_ai_ci`, fechas en UTC `DATETIME(6)`).

## Reglas transversales

- **Dinero y cantidades:** importes monetarios en `DECIMAL(15,2)` (`BigDecimal`); cantidades y costos promedio ponderados en `DECIMAL(15,4)`. Prohibido `double` o `float`.
- **Auditoría común (`AUD`):** `creado_por BIGINT`, `fecha_creacion DATETIME(6) NOT NULL`, `actualizado_por BIGINT`, `fecha_actualizacion DATETIME(6) NOT NULL`, `version INT NOT NULL DEFAULT 0` (`@Version`).
- **Identificadores:** `snake_case` en minúscula con longitud máxima de 30 caracteres para tablas, columnas, claves primarias (`pk_`), foráneas (`fk_`), únicas (`uk_`), validaciones (`ck_`) e índices (`idx_`).
- **Numeración transaccional:** bloqueo pesimista (`SELECT ... FOR UPDATE`) sobre `serie_documento` dentro de la misma transacción del documento para evitar huecos o duplicados bajo concurrencia.
- **Inmutabilidad de stock:** `movimiento_stock` nunca admite `UPDATE` ni `DELETE` (protegido por triggers MySQL y `@Immutable`); toda corrección genera un movimiento inverso y actualiza `existencia` en la misma transacción.

---

## 1. Seguridad y administración (M13)

```mermaid
erDiagram
  usuario ||--o{ usuario_rol : tiene
  rol ||--o{ usuario_rol : asignado
  rol ||--o{ rol_permiso : concede
  permiso ||--o{ rol_permiso : incluido
  equipo ||--o{ equipo_miembro : agrupa
  usuario ||--o{ equipo_miembro : pertenece
  usuario ||--o{ refresh_token : emite
  usuario ||--o{ auditoria : registra
  impuesto ||--o| configuracion_empresa : por_defecto
```

| Tabla | Columnas clave | Restricciones e índices |
|---|---|---|
| `parametro_sistema` | `id`, `clave VARCHAR(60)`, `valor VARCHAR(500)`, `tipo VARCHAR(30)`, `descripcion VARCHAR(255)`, +AUD | `pk_parametro_sistema`, `uk_param_sis_clave`, `ck_param_sis_tipo` |
| `usuario` | `id`, `username VARCHAR(50)`, `email VARCHAR(150)`, `password_hash VARCHAR(100)`, `nombre_completo VARCHAR(150)`, `activo TINYINT(1)`, `intentos_fallidos INT`, `bloqueado_hasta DATETIME(6)`, `ultimo_acceso DATETIME(6)`, +AUD | `uk_usuario_username`, `uk_usuario_email` |
| `rol` | `id`, `codigo VARCHAR(30)`, `nombre VARCHAR(80)`, `descripcion VARCHAR(255)` | `uk_rol_codigo` (7 roles base) |
| `permiso` | `id`, `codigo VARCHAR(60)`, `modulo VARCHAR(30)`, `accion VARCHAR(30)` | `uk_permiso_codigo`, `uk_permiso_mod_acc` |
| `rol_permiso` / `usuario_rol` | PK compuesta de ambas FK | `fk_*` + índice sobre segunda columna |
| `equipo` | `id`, `nombre VARCHAR(80)`, `descripcion VARCHAR(255)`, `ultimo_asignado_id`, +AUD | `uk_equipo_nombre`, `fk_equipo_ult_usr` |
| `equipo_miembro` | `equipo_id`, `usuario_id`, `es_lider TINYINT(1)`, `orden INT` | `pk_equipo_miembro(equipo_id, usuario_id)` |
| `refresh_token` | `id`, `usuario_id`, `token_hash VARCHAR(64)`, `expira_en DATETIME(6)`, `revocado TINYINT(1)`, `reemplazado_por_id` | `uk_reftok_hash`, `idx_reftok_usr_rev` |
| `auditoria` | `id`, `entidad VARCHAR(40)`, `entidad_id BIGINT`, `accion VARCHAR(30)`, `usuario_id`, `fecha DATETIME(6)`, `ip_hash VARCHAR(64)`, `cambios JSON` | `idx_aud_ent_fecha`, `idx_aud_usr_fecha` |
| `configuracion_empresa` | `id`, `nombre_comercial`, `razon_social`, `ruc VARCHAR(20)`, `moneda CHAR(3)`, `zona_horaria VARCHAR(50)`, `impuesto_defecto_id`, `logo_url`, +AUD | `ck_cfg_emp_unica (id = 1)` |
| `impuesto` | `id`, `codigo VARCHAR(20)`, `nombre VARCHAR(80)`, `tasa DECIMAL(5,2)`, `tipo VARCHAR(30)`, `activo TINYINT(1)` | `uk_impuesto_codigo`, `ck_impuesto_tasa` |
| `serie_documento` | `id`, `tipo_documento VARCHAR(20)`, `serie VARCHAR(10)`, `correlativo INT`, `activo TINYINT(1)` | `uk_serie_doc_tipo` |

---

## 2. CRM Core, Captación, Pipeline y Actividades (M1, M2, M3, M4)

```mermaid
erDiagram
  empresa ||--o{ empresa : matriz_de
  contacto ||--o{ contacto_email : tiene
  contacto ||--o{ contacto_telefono : tiene
  contacto ||--o{ direccion : tiene
  empresa ||--o{ direccion : tiene
  contacto ||--o{ contacto_empresa : rol
  empresa ||--o{ contacto_empresa : rol
  etiqueta ||--o{ contacto_etiqueta : marca
  contacto ||--o{ contacto_etiqueta : marcado
  propiedad_def ||--o{ propiedad_valor : define
  contacto ||--o{ consentimiento : otorga
  lead }o--o| contacto : convierte_en
  lead }o--o| empresa : convierte_en
  lead }o--o| oportunidad : convierte_en
  pipeline ||--o{ etapa : ordena
  pipeline ||--o{ oportunidad : contiene
  etapa ||--o{ oportunidad : actual
  oportunidad ||--o{ oportunidad_producto : incluye
  oportunidad ||--o{ oportunidad_etapa_hist : historial
  usuario ||--o{ actividad : registra
  usuario ||--o{ tarea : responsable
```

| Tabla | Columnas clave | Restricciones e índices |
|---|---|---|
| `empresa` | `razon_social`, `ruc`, `rubro`, `tamano`, `sitio_web`, `matriz_id`, `propietario_id`, `ciclo_vida`, `archivado`, +AUD | `uk_empresa_ruc`, `idx_emp_razon`, `idx_emp_prop` |
| `contacto` | `nombres`, `apellidos`, `tipo_doc`, `num_doc`, `cargo`, `fecha_nacimiento`, `canal_preferido`, `ciclo_vida`, `segmento_rfm`, `propietario_id`, `anonimizado`, `archivado`, +AUD | `uk_cto_doc`, `idx_cto_prop_ciclo`, `idx_cto_rfm` |
| `contacto_email` / `contacto_telefono` | `contacto_id`, valor original y normalizado (`email_norm`, `telefono_norm`), `principal` | `idx_cto_email_norm`, `idx_cto_tel_norm` |
| `contacto_empresa` | `contacto_id`, `empresa_id`, `rol VARCHAR(60)`, `principal` | `pk_contacto_empresa` |
| `propiedad_def` / `propiedad_valor` | Definición tipada (`TEXTO`, `NUMERO`, `FECHA`, `LISTA`, `BOOLEANO`) y valores indexados | `uk_prop_ent_cod`, `uk_prop_val_unica` |
| `consentimiento` | `contacto_id`, `finalidad`, `otorgado`, `canal`, `evidencia`, `fecha` | `idx_cons_cto_fin` (Ley N.º 29733) |
| `vista_guardada` / `segmento` | `entidad`, `nombre`, `filtro JSON`, `compartida`, `ultimo_calculo` | `uk_vista_usr_ent_nom`, `uk_segmento_nom` |
| `lead` | `nombres`, `apellidos`, `email_norm`, `telefono_norm`, `fuente`, `utm_*`, `estado`, `motivo_descarte`, `score`, `propietario_id`, `contacto_id`, `empresa_id`, `oportunidad_id`, +AUD | `idx_lead_est_fecha`, `idx_lead_email`, `idx_lead_tel` |
| `pipeline` / `etapa` | `nombre`, `orden`, `probabilidad DECIMAL(5,2)`, `tipo`, `campos_obligatorios JSON` | `uk_pipeline_nom`, `uk_etapa_pip_ord` |
| `oportunidad` | `nombre`, `pipeline_id`, `etapa_id`, `contacto_id`, `empresa_id`, `monto DECIMAL(15,2)`, `fecha_cierre_esp`, `estado`, `motivo_cierre_id`, `propietario_id`, +AUD | `idx_op_pip_etapa`, `idx_op_prop_est` |
| `actividad` / `tarea` | Asociación polimórfica (`entidad_tipo`, `entidad_id`) verificada en servicio + `contacto_id` desnormalizado | `idx_act_ent_fecha`, `idx_tar_resp_venc` |

---

## 3. Catálogo, Inventario y Compras (M6, M7, M8)

```mermaid
erDiagram
  categoria ||--o{ categoria : padre_de
  categoria ||--o{ producto : clasifica
  producto ||--|{ producto_variante : variantes
  almacen ||--o{ ubicacion : contiene
  producto_variante ||--o{ existencia : stock
  ubicacion ||--o{ existencia : guarda
  producto_variante ||--o{ movimiento_stock : kardex
  existencia ||--o{ reserva_stock : reserva
  proveedor ||--o{ orden_compra : provee
  orden_compra ||--o{ orden_compra_linea : lineas
  orden_compra ||--o{ recepcion : recibe
```

| Tabla | Columnas clave | Restricciones e índices |
|---|---|---|
| `categoria` | `nombre`, `padre_id`, `ruta VARCHAR(500)`, `activo` | `uk_cat_padre_nom`, `idx_cat_ruta` |
| `producto` | `nombre`, `categoria_id`, `unidad_id`, `tipo`, `es_kit`, `impuesto_id`, `precio_venta DECIMAL(15,2)`, `ctrl_lote`, `ctrl_serie`, `activo`, +AUD | `idx_prod_cat_act` |
| `producto_variante` | `producto_id`, `sku VARCHAR(50)`, `codigo_barras`, `precio_venta DECIMAL(15,2)`, `costo_promedio DECIMAL(15,4)`, `por_defecto` | `uk_variante_sku`, `uk_variante_barras` |
| `almacen` / `ubicacion` | `codigo`, `nombre`, `tipo`, `activo` | `uk_almacen_cod`, `uk_ubic_alm_cod` |
| `existencia` | `variante_id`, `ubicacion_id`, `lote_id`, `lote_key` generado, `cant_fisica DECIMAL(15,4)`, `cant_reservada DECIMAL(15,4)`, `version` | `uk_exist_var_ubi_lot`, `ck_exist_no_neg`, `ck_exist_res_fis` |
| `movimiento_stock` | `tipo`, `variante_id`, `ubic_origen_id`, `ubic_destino_id`, `cantidad DECIMAL(15,4)`, `costo_unitario DECIMAL(15,4)`, `motivo`, `doc_origen_tipo`, `doc_origen_id`, `fecha` | Inmutable; `idx_mov_kardex`, `ck_mov_cant_pos` |
| `orden_compra` / `orden_compra_linea` | `serie`, `numero`, `proveedor_id`, `estado`, `subtotal`, `impuesto_total`, `total` | `uk_oc_serie_num`, `idx_oc_prov_est` |

---

## 4. Ventas, Facturación, Postventa y Automatización (M5, M9, M10, M11)

```mermaid
erDiagram
  oportunidad ||--o{ cotizacion : origina
  cotizacion ||--o{ cotizacion_linea : lineas
  cotizacion ||--o| pedido : genera
  pedido ||--o{ pedido_linea : lineas
  pedido ||--o{ entrega : entrega
  pedido ||--o{ factura : factura
  factura ||--o{ pago : cobra
  pago ||--|{ pago_detalle : metodos
  contacto ||--o{ ticket : abre
  regla_automatizacion ||--o{ regla_ejecucion : registra
```

| Tabla | Columnas clave | Restricciones e índices |
|---|---|---|
| `cotizacion` / `cotizacion_linea` | `serie`, `numero`, `version`, `estado`, `fecha_vigencia`, `subtotal`, `descuento_total`, `impuesto_total`, `total`, `token_publico` | `uk_cot_ser_num_ver`, `uk_cot_token` |
| `pedido` / `pedido_linea` | `serie`, `numero`, `estado`, `precio_unitario` congelado, `cant_entregada`, `cant_facturada` | `uk_ped_serie_num`, `idx_ped_est_fecha` |
| `factura` / `factura_linea` | `serie`, `numero`, `pedido_id`, `estado`, `fecha_vencimiento`, `total`, `saldo DECIMAL(15,2)` | `uk_fac_serie_num`, `idx_fac_est_venc`, `ck_fac_saldo` |
| `pago` / `pago_detalle` | `factura_id`, `monto_aplicado`, `monto_recibido`, `vuelto`, `metodo` (`EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, `BILLETERA_QR`) | `uk_pago_serie_num`, `ck_pago_vuelto` |
| `ticket` | `serie`, `numero`, `contacto_id`, `pedido_id`, `prioridad`, `estado`, `limite_respuesta`, `limite_resolucion` | `uk_tkt_serie_num`, `idx_tkt_est_sla` |
| `regla_automatizacion` / `regla_ejecucion` | `disparador`, `condiciones JSON`, `clave_idemp VARCHAR(120)` | `uk_regla_ejec_idemp` (evita duplicados) |
