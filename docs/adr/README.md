# Decisiones de Arquitectura (ADRs) · Yarinal CRM App

## ADR-01: Motor de base de datos MySQL 8.4 LTS
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Utilizar MySQL 8.4 LTS exclusivamente con `InnoDB`, `utf8mb4_0900_ai_ci`, `DECIMAL(15,2)` para moneda, `DECIMAL(15,4)` para cantidades, `DATETIME(6)` en UTC y restricciones `CHECK` nativas.
- **Motivo:** Despliegue liviano con un solo comando `docker compose up`, soporte nativo de JSON y diferenciación técnica respecto a proyectos previos sobre Oracle.

## ADR-02: Flyway como única fuente de verdad del esquema
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Versionar todas las migraciones DDL en `src/main/resources/db/migration/V*__*.sql` y configurar Hibernate con `ddl-auto=validate` y `open-in-view=false`. Los datos de demostración residen en `db/demo/R__*.sql` y solo se activan con el perfil `demo`.
- **Motivo:** Garantiza reproducibilidad exacta entre desarrollo, pruebas con Testcontainers y producción, evitando mutaciones silenciosas de esquema.

## ADR-03: Autenticación JWT stateless con rotación de Refresh Token
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Implementar JWT HS256 mediante `spring-boot-starter-oauth2-resource-server` (`NimbusJwtEncoder`/`NimbusJwtDecoder`), token de acceso de corta duración (15 min) y refresh token rotativo (7 días) almacenado como hash SHA-256 en base de datos, con bloqueo temporal tras 5 intentos fallidos.
- **Motivo:** Utiliza soporte criptográfico oficial de Spring Security sin librerías externas obsoletas y permite revocación inmediata de sesiones.

## ADR-04: Separación Producto (plantilla) y Variante
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Todo `producto` posee al menos una `producto_variante` por defecto con `sku` único; existencias, movimientos y líneas de compra/venta apuntan siempre a `variante_id`.
- **Motivo:** Elimina claves foráneas opcionales ambiguas en el kardex y soporta productos simples y con atributos (talla, color) bajo un mismo modelo.

## ADR-05: Inmutabilidad estricta de `movimiento_stock`
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Prohibir `UPDATE` y `DELETE` sobre `movimiento_stock` mediante triggers en MySQL y `@Immutable` en JPA. Toda anulación o ajuste inserta un movimiento inverso en la misma transacción que actualiza `existencia`.
- **Motivo:** Asegura trazabilidad contable de inventario y conciliación exacta `suma(movimientos) = existencia`.

## ADR-06: Control de concurrencia mixto (pesimista en stock/series, optimista en entidades)
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Aplicar `PESSIMISTIC_WRITE` ordenando las filas de `existencia` por `id ASC` al reservar o descontar stock y al incrementar `serie_documento`; usar `@Version` en entidades de negocio generales.
- **Motivo:** Impide stock negativo, deadlocks y saltos de numeración bajo peticiones simultáneas.

## ADR-07: Motor de filtros universal mediante Specifications y lista blanca
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Construir predicados dinámicos con `Specification<T>` validando campos y operadores contra una lista blanca por entidad, con paginación obligatoria en servidor (`size <= 100`) y respuesta uniforme `PageResponse<T>`.
- **Motivo:** Previene inyección SQL y exposición de atributos internos manteniendo soporte para filtros anidados AND/OR.

## ADR-08: Respuestas de error uniformes bajo RFC 9457 (`ProblemDetail`)
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Centralizar el manejo de errores en `GlobalExceptionHandler` devolviendo `ProblemDetail` para códigos 400, 401, 403, 404, 409, 422 y 500, traduciendo violaciones de integridad sin exponer SQL ni trazas internas.
- **Motivo:** Contrato HTTP predecible y seguro para el frontend Angular y consumidores externos.

## ADR-09: Nombre comercial centralizado
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Definir el nombre comercial en un único punto de configuración (`APP_COMMERCIAL_NAME` -> `app.nombre-comercial` en backend y `appConfig` en frontend).
- **Motivo:** Permite rebranding inmediato sin modificar vistas, controladores ni plantillas.

## ADR-10: Protección de datos personales (Ley N.º 29733, Perú)
- **Estado:** Aceptado (Fase 0).
- **Decisión:** Registrar evidencias de consentimiento por contacto, aplicar anonimización irreversible en lugar de borrado físico cuando existan documentos históricos asociados y evitar datos personales en logs.
- **Motivo:** Cumplimiento normativo sin romper integridad referencial de pedidos, facturas o auditoría.

## ADR-11: Omisión de Redis en `v1.0.0` y auditoría de índices y consultas N+1
- **Estado:** Aceptado (Fase 10).
- **Decisión:** No incorporar caché distribuida Redis en `v1.0.0`. Todas las agregaciones de reportes y dashboards (M12) se ejecutan directamente en MySQL 8.4 sobre índices compuestos declarados en las migraciones Flyway `V1`–`V9`, todas las relaciones JPA son `FetchType.LAZY` con `spring.jpa.open-in-view=false`, y se eliminaron los bucles N+1 detectados en listados y procesos programados (`FacturacionService.listarFacturas`, `CompraService.listarOrdenesCompra`, `VentaService.listarCotizaciones`, `VentaService.listarPedidos`, `InventarioService.listarConteos` y `AutomatizacionService.evaluarReglaOportunidadesInactivas`) mediante `@EntityGraph`.
- **Motivo:** Con la carga esperada de una PyME y las consultas agregadas en SQL nativo, MySQL 8.4 responde en milisegundos sin añadir un cuarto contenedor ni complejidad de invalidación de caché al arranque `docker compose up`. Si una futura versión requiere alta concurrencia de lectura para dashboards o catálogo público, Redis podrá habilitarse detrás de `@Cacheable` sin romper el contrato de la API.
