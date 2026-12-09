# Arquitectura, Máquinas de Estado y Permisos · Yarinal CRM App

## 1. Arquitectura de contenedores y capas

```mermaid
flowchart LR
  U["Navegador Web"] --> N["Frontend Angular + Nginx :4200"]
  N -->|"/api/v1/*"| B["Backend Spring Boot 3.5 (Java 21) :8080"]
  B -->|"JDBC + Flyway"| M[("MySQL 8.4 LTS :3306")]
```

### Capas del Backend (`pe.yarinal.crm`)
- `config`: propiedades tipadas (`AppProperties`), OpenAPI/Swagger, CORS, auditoría UTC.
- `security`: filtro JWT stateless, RBAC granular con `@PreAuthorize`, manejadores 401/403 RFC 9457.
- `controller`: adaptadores REST `/api/v1/...`, validación `@Valid` de DTOs de entrada.
- `service`: reglas de negocio, máquinas de estado explícitas, transacciones ACID `@Transactional`.
- `repository`: Spring Data JPA, `JpaSpecificationExecutor` con lista blanca de campos, bloqueo pesimista para stock y numeración.
- `entity`: entidades JPA con relaciones `LAZY`, `@Version` y auditoría base (`EntidadAuditable`).
- `dto` / `mapper`: DTOs `request`/`response` desacoplados mediante MapStruct.
- `exception`: `GlobalExceptionHandler` con formato estándar `ProblemDetail` (RFC 9457).

---

## 2. Las siete máquinas de estado explícitas

Toda transición inválida devuelve `409 Conflict` (`ProblemDetail`) y toda transición válida queda registrada en `estado_historial`.

### 2.1 Lead (M1)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> NUEVO
  NUEVO --> CONTACTADO
  NUEVO --> CALIFICADO
  CONTACTADO --> CALIFICADO
  NUEVO --> DESCARTADO
  CONTACTADO --> DESCARTADO
  CALIFICADO --> DESCARTADO
  DESCARTADO --> NUEVO : reactivar
  CALIFICADO --> CONVERTIDO : conversion atomica
  CONVERTIDO --> [*]
```

### 2.2 Oportunidad (M3)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> ABIERTA
  ABIERTA --> ABIERTA : cambio de etapa validado
  ABIERTA --> GANADA : motivo obligatorio
  ABIERTA --> PERDIDA : motivo obligatorio
  GANADA --> ABIERTA : reabrir (GERENTE_VENTAS / ADMIN)
  PERDIDA --> ABIERTA : reabrir (GERENTE_VENTAS / ADMIN)
```

### 2.3 Cotización (M9)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> BORRADOR
  BORRADOR --> ENVIADA
  ENVIADA --> ACEPTADA
  ENVIADA --> RECHAZADA
  ENVIADA --> VENCIDA : expiracion vigencia
  BORRADOR --> VENCIDA : expiracion vigencia
  ACEPTADA --> [*]
```

### 2.4 Pedido de venta (M9)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> BORRADOR
  BORRADOR --> CONFIRMADO : reserva stock
  BORRADOR --> CANCELADO
  CONFIRMADO --> EN_PREPARACION
  CONFIRMADO --> CANCELADO : libera reservas
  EN_PREPARACION --> CANCELADO : libera reservas
  EN_PREPARACION --> ENTREGADO_PARCIAL
  EN_PREPARACION --> ENTREGADO
  ENTREGADO_PARCIAL --> ENTREGADO
  ENTREGADO --> FACTURADO
```

### 2.5 Orden de compra (M8)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> BORRADOR
  BORRADOR --> CONFIRMADA
  BORRADOR --> CANCELADA
  CONFIRMADA --> CANCELADA
  CONFIRMADA --> RECIBIDA_PARCIAL
  CONFIRMADA --> RECIBIDA
  RECIBIDA_PARCIAL --> RECIBIDA
```

### 2.6 Factura / Comprobante interno (M10)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> EMITIDA
  EMITIDA --> PAGADA_PARCIAL
  EMITIDA --> PAGADA
  EMITIDA --> VENCIDA
  PAGADA_PARCIAL --> PAGADA
  PAGADA_PARCIAL --> VENCIDA
  VENCIDA --> PAGADA
  EMITIDA --> ANULADA
  PAGADA_PARCIAL --> ANULADA
  VENCIDA --> ANULADA
  PAGADA --> ANULADA : revierte pagos y stock
```

### 2.7 Ticket de postventa (M11)
```mermaid
stateDiagram-v2
  direction LR
  [*] --> ABIERTO
  ABIERTO --> EN_PROCESO
  EN_PROCESO --> ESPERANDO_CLIENTE : pausa SLA
  ESPERANDO_CLIENTE --> EN_PROCESO : reanuda SLA
  EN_PROCESO --> RESUELTO
  RESUELTO --> EN_PROCESO
  RESUELTO --> CERRADO
  CERRADO --> [*]
```

---

## 3. Matriz Rol × Permiso

Leyenda: `L` Leer · `C` Crear · `E` Editar · `X` Eliminar/Anular · `A` Aprobar · `Ex` Exportar.

| Módulo | ADMIN | GERENTE_VENTAS | VENDEDOR | ALMACENERO | COMPRAS | SOPORTE | SOLO_LECTURA |
|---|---|---|---|---|---|---|---|
| Administración y configuración | L C E X | L | - | - | - | - | - |
| Auditoría | L Ex | L | - | - | - | - | - |
| Contactos y empresas | L C E X Ex | L C E X Ex | L C E (propios) | L | L | L E | L |
| Leads e importación | L C E X Ex | L C E Ex | L C E (propios) | - | - | L | L |
| Pipeline y oportunidades | L C E X Ex | L C E X Ex | L C E (propios) | - | - | - | L |
| Actividades y tareas | L C E X | L C E X | L C E (propias) | L C E (propias) | L C E (propias) | L C E (propias) | L |
| Automatización | L C E X | L C E | - | - | - | - | L |
| Catálogo | L C E X | L E | L | L C E | L C E | L | L |
| Inventario y conteos | L C E A Ex | L | L | L C E | L | - | L |
| Compras | L C E X | L | - | L (recepción) | L C E X | - | L |
| Ventas (cotizaciones/pedidos) | L C E X | L C E X | L C E (propios) | L (entregas) | L | L | L |
| Facturación y pagos | L C E X | L C X | L (propios) | - | - | L | L |
| Tickets postventa | L C E X | L | L C | - | - | L C E | L |
| Reportes y dashboards | L Ex | L Ex | L (propios) | L (inventario) | L (compras) | L (postventa) | L |
