# Yarinal CRM App

[![CI](https://github.com/James20i789/Yarinal-Proyecto.CRM-App/actions/workflows/ci.yml/badge.svg)](https://github.com/James20i789/Yarinal-Proyecto.CRM-App/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21_LTS-0F766E)
![Spring Boot 3.5](https://img.shields.io/badge/Spring_Boot-3.5-16A34A)
![Angular 22](https://img.shields.io/badge/Angular-22-DC2626)
![MySQL 8.4](https://img.shields.io/badge/MySQL-8.4_LTS-2563EB)
![Release v1.0.0](https://img.shields.io/badge/Release-v1.0.0-7C3AED)
![License MIT](https://img.shields.io/badge/License-MIT-F59E0B)

**Yarinal CRM App** es una plataforma integral **CRM + Inventario + Ventas + Cobranza** diseñada para pequeñas y medianas empresas. Combina la experiencia comercial centrada en el cliente de **HubSpot** (captación omnicanal con UTM, scoring configurable, línea de tiempo unificada, tablero kanban con pronóstico ponderado, segmentos dinámicos y automatización) con la trazabilidad operativa de **Odoo** (cotización versionada, pedido con reserva atómica de stock, inventario multi-almacén con movimientos inmutables, compras con costo promedio ponderado y facturación interna con cobranza).

Todo el flujo de negocio opera sobre un único modelo relacional transaccional en **MySQL 8.4 LTS**, con migraciones versionadas en **Flyway** (`V1`–`V9`), API REST documentada en **OpenAPI/Swagger**, manejo uniforme de errores **RFC 9457 (`ProblemDetail`)**, frontend **Angular 22 standalone** en CSS puro sin frameworks visuales externos y despliegue reproducible mediante un solo comando `docker compose up`.

---

## Capturas de la aplicación (`v1.0.0`)

| Acceso JWT + Refresh (M13) | Panel Operativo y Menú RBAC |
|---|---|
| ![Pantalla de login](./docs/capturas/01-login.png) | ![Dashboard operativo](./docs/capturas/02-dashboard.png) |

| Pipeline Kanban y Pronóstico (M3) | Facturación Interna y Cobranza (M10) |
|---|---|
| ![Tablero Kanban](./docs/capturas/03-pipeline-kanban.png) | ![Facturación y Pagos](./docs/capturas/04-facturacion-pagos.png) |

| Reportes SQL y Dashboards Ejecutivos (M12) |
|---|
| ![Reportes SQL](./docs/capturas/05-reportes-dashboards.png) |

Galería completa en [`docs/capturas/README.md`](./docs/capturas/README.md).

---

## Estado de construcción por fases

| Fase | Alcance | Tag | Estado |
|---|---|---|---|
| **Fase 0** | Diseño arquitectónico, ER completo, máquinas de estado, matriz RBAC y ADRs | — | Completada |
| **Fase 1** | Andamiaje monorepo, Flyway V1, health DB real, Swagger, Angular base, Docker y CI | `v0.1.0` | Completada |
| **Fase 2** | Seguridad JWT + Refresh, RBAC granular, usuarios, equipos, auditoría y configuración (M13) | `v0.2.0` | Completada |
| **Fase 3** | CRM Core: contactos, empresas, ficha 360°, propiedades dinámicas, RFM y motor de filtros (M2) | `v0.3.0` | Completada |
| **Fase 4** | Captación de leads: formulario público, importación CSV, scoring y conversión atómica (M1) | `v0.4.0` | Completada |
| **Fase 5** | Pipeline kanban con pronóstico, línea de tiempo completa y gestión de tareas (M3, M4) | `v0.5.0` | Completada |
| **Fase 6** | Catálogo, variantes, listas de precios, almacenes, kardex inmutable y conteo físico (M6, M7) | `v0.6.0` | Completada |
| **Fase 7** | Compras y ventas: órdenes de compra, recepciones, cotizaciones, pedidos y entregas (M8, M9) | `v0.7.0` | Completada |
| **Fase 8** | Facturación interna, pagos mixtos/parciales, notas de crédito, cobranza y tickets SLA (M10, M11) | `v0.8.0` | Completada |
| **Fase 9** | Motor de automatización idempotente, reportes SQL y dashboards ejecutivos (M5, M12) | `v0.9.0` | Completada |
| **Fase 10** | Suite E2E Playwright del flujo completo, auditoría N+1/índices, capturas y publicación | `v1.0.0` | Completada |

---

## Alcance funcional por módulo

- **M1 Captación:** formulario público con honeypot y límite de tasa, alta manual, importación CSV con vista previa, trazabilidad UTM, scoring configurable, round-robin y conversión atómica a Contacto + Empresa.
- **M2 Contactos y empresas:** ciclo de vida, propiedades personalizadas, etiquetas, relación N:M con rol, jerarquía matriz/filial, fusión de duplicados, consentimiento/anonimización (Ley N.º 29733), segmentación RFM, motor de filtros universal (3 niveles) y ficha 360°.
- **M3 Pipeline:** múltiples embudos, tablero kanban interactivo (`@angular/cdk/drag-drop`) con validación de campos obligatorios por etapa, motivos de cierre, reapertura protegida e historial de permanencia con forecast ponderado.
- **M4 Actividades y tareas:** línea de tiempo polimórfica verificada en servicio, agenda y bandeja *Mis tareas de hoy* (vencidas, hoy y próximas).
- **M5 Automatización:** reglas disparador → condiciones → acciones, plantillas de correo con variables, envío SMTP opcional siempre registrado e historial idempotente con clave única de deduplicación.
- **M6 Catálogo:** árbol jerárquico de categorías, productos almacenables/consumibles/servicios, variantes con SKU único, kits/combos y listas de precios por volumen/segmento.
- **M7 Inventario:** multi-almacén, ubicaciones, lotes/series con vencimiento, movimientos inmutables (`ENTRADA`, `SALIDA`, `TRANSFERENCIA`, `AJUSTE`, `DEVOLUCION`), bloqueo pesimista `PESSIMISTIC_WRITE` sin stock negativo, conciliación exacta y conteo físico con aprobación.
- **M8 Compras:** proveedores, órdenes de compra con máquina de estados, recepciones parciales/totales con recálculo de costo promedio ponderado y devoluciones a proveedor.
- **M9 Ventas:** cotizaciones versionadas con vigencia y descuentos, conversión directa a pedido con precio congelado, reserva atómica de stock al confirmar, entregas y devoluciones.
- **M10 Facturación y pagos:** comprobantes internos (`B001`) con serie/correlativo bloqueado sin huecos, pagos parciales y mixtos (`EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, `BILLETERA_QR`) con vuelto exacto en `BigDecimal`, notas de crédito (`NC01`), anulación atómica y antigüedad de saldos en 4 tramos (`0-30`, `31-60`, `61-90`, `+90`).
- **M11 Postventa:** tickets vinculados a contacto y pedido con prioridad, categoría, cálculo/pausa de SLA en `ESPERANDO_CLIENTE` y registro en la línea de tiempo.
- **M12 Reportes y dashboards:** agregaciones SQL ejecutadas directamente en MySQL 8.4 para Comercial, Inventario y Cobranza, con exportación CSV protegida por permisos RBAC.
- **M13 Administración y seguridad:** usuarios, 7 roles, permisos granulares por módulo/acción, equipos, auditoría, bloqueo temporal por intentos fallidos y configuración de empresa/impuestos/series.

---

## Arquitectura y modelo de datos

```mermaid
flowchart LR
  Browser["Cliente Web"] --> Frontend["Angular 22 Standalone + Nginx (:4200)"]
  Frontend -->|"/api/v1/*"| Backend["Spring Boot 3.5 · Java 21 (:8080)"]
  Backend -->|"Flyway V1-V9 + JPA LAZY"| MySQL[("MySQL 8.4 LTS (:3306)")]
```

```mermaid
erDiagram
  LEAD_PROSPECTO ||--o| CONTACTO : convierte
  EMPRESA ||--o{ CONTACTO_EMPRESA : vincula
  CONTACTO ||--o{ CONTACTO_EMPRESA : vincula
  CONTACTO ||--o{ OPORTUNIDAD : participa
  OPORTUNIDAD ||--o{ COTIZACION : origina
  COTIZACION ||--o{ PEDIDO : convierte
  PRODUCTO ||--|{ PRODUCTO_VARIANTE : define
  PRODUCTO_VARIANTE ||--o{ EXISTENCIA : almacena
  PRODUCTO_VARIANTE ||--o{ MOVIMIENTO_STOCK : registra
  PEDIDO ||--o{ ENTREGA_VENTA : despacha
  PEDIDO ||--o{ FACTURA : factura
  FACTURA ||--o{ PAGO : cobra
  CONTACTO ||--o{ TICKET : reporta
  REGLA_AUTOMATIZACION ||--o{ REGLA_EJECUCION : audita
```

Documentación detallada en [`/docs`](./docs):
- [Modelo ER completo y diccionario de tablas](./docs/er/modelo-datos.md)
- [Arquitectura, las 7 máquinas de estado y matriz Rol × Permiso](./docs/diagramas/arquitectura.md)
- [Decisiones de arquitectura (ADR-01 a ADR-11)](./docs/adr/README.md)

---

## Stack tecnológico

| Capa | Tecnología |
|---|---|
| **Base de datos** | MySQL 8.4 LTS (`InnoDB`, `utf8mb4_0900_ai_ci`, `DECIMAL(15,2)` / `DECIMAL(15,4)`, UTC) |
| **Backend** | Java 21, Spring Boot 3.5, Spring Data JPA/Hibernate (`ddl-auto=validate`, `open-in-view=false`), Spring Security JWT HS256, Bean Validation, Actuator, Flyway, MapStruct 1.6, springdoc-openapi 2.10 |
| **Frontend** | Angular 22 (standalone, TypeScript `strict`, lazy loading, formularios reactivos), `@angular/cdk/drag-drop`, CSS puro (`:root`, Grid, Flexbox) |
| **Infraestructura y QA** | Docker Compose, Nginx, GitHub Actions, JUnit 5 + Testcontainers (`mysql:8.4`), Vitest, Playwright Chromium |

---

## Inicio rápido con Docker Compose

```bash
cp .env.example .env
docker compose up -d --build
```

Servicios disponibles una vez iniciados los contenedores:
- **Aplicación Web (Angular + Nginx):** `http://localhost:4200`
- **Health check (conexión real a MySQL):** `http://localhost:8080/api/v1/health`
- **Documentación interactiva Swagger UI:** `http://localhost:8080/swagger-ui.html`

### Credenciales de demostración (perfil `demo`)

Los datos demo viven en [`R__datos_demo.sql`](./backend/src/main/resources/db/demo/R__datos_demo.sql) y solo se cargan cuando `SPRING_PROFILES_ACTIVE=demo`.

Contraseña común para las cuentas semilla: `YarinalDemo2026!`

| Usuario | Rol asignado | Alcance principal |
|---|---|---|
| `admin` | `ADMIN` | Control total de usuarios, roles/permisos, equipos, configuración y auditoría |
| `gerente` | `GERENTE_VENTAS` | Gestión comercial integral y consulta de administración/auditoría en solo lectura |
| `vendedor` | `VENDEDOR` | Cartera propia de clientes, leads, pipeline, cotizaciones y pedidos |
| `almacenero` | `ALMACENERO` | Catálogo, almacenes, existencias, movimientos, recepciones y entregas |
| `compras` | `COMPRAS` | Catálogo, proveedores y órdenes de compra |
| `soporte` | `SOPORTE` | Mesa de ayuda postventa, tickets con SLA y consulta de clientes |
| `lectura` | `SOLO_LECTURA` | Visualización transversal de módulos operativos sin permisos de modificación |

---

## Estructura del monorepo

```text
Yarinal-Proyecto.CRM-App/
├── backend/                # API REST Spring Boot 3.5 + Flyway V1-V9 + Testcontainers
├── frontend/               # SPA Angular 22 standalone + CSS puro + Vitest + Playwright E2E
├── docs/                   # Modelo ER, máquinas de estado, ADRs (ADR-01..11) y capturas
├── .github/workflows/      # Pipeline CI (Backend MySQL 8.4, Frontend y Docker + Playwright E2E)
├── docker-compose.yml      # Orquestación MySQL 8.4 + Backend + Frontend
├── .env.example            # Plantilla de variables de entorno
├── LICENSE                 # Licencia MIT
└── README.md
```

---

## Ejecución de pruebas

```bash
# Backend: pruebas unitarias e integración real con Testcontainers MySQL 8.4
cd backend
mvn -B verify

# Frontend: compilación estricta y pruebas unitarias Vitest
cd ../frontend
npm ci
npm run build
npm test

# E2E Playwright (contra Docker Compose levantado en http://127.0.0.1:4200)
npx playwright install --with-deps chromium
npm run test:e2e
```

---

## Decisiones de arquitectura, fuera de alcance y roadmap

- **ADRs (`ADR-01` a `ADR-11`):** consultables en [`docs/adr/README.md`](./docs/adr/README.md), incluyendo la decisión [`ADR-11`](./docs/adr/README.md#adr-11-omisión-de-redis-en-v100-y-auditoría-de-índices-y-consultas-n1) sobre la omisión justificada de Redis en `v1.0.0` y la auditoría de índices y eliminación de consultas N+1.
- **Fuera de alcance:** contabilidad general (libro diario/mayor), planillas laborales, facturación electrónica fiscal oficial (OSE/SUNAT), envío masivo de campañas de correo (ESP) e inteligencia artificial generativa.
- **Roadmap posterior a `v1.0.0`:** integración opcional con facturadores electrónicos vía webhook, caché distribuida con Redis para dashboards y catálogos de alto tráfico, y aplicación móvil progresiva (PWA) para fuerza de ventas en campo.

## Autor

<table>
<tr>
<td align='center' valign='middle' width='120'>
<a href='https://github.com/James20i789'><img
src='https://avatars.githubusercontent.com/u/197356014?v=4' width='92'
height='92' alt='Avatar de James Rios'></a>
</td>
<td valign='middle'>
<strong><code>@author JamesRios</code></strong><br>
Programador en desarrollo y autor de este proyecto <strong>Yarinal CRM
App</strong>.<br><br>
<a href='https://github.com/James20i789'>@James20i789</a> · <a
href='https://www.instagram.com/jamechouu.rs__/'>Instagram</a> · <a
href='https://web.facebook.com/james.alfredo.3979489/'>Facebook</a>
</td>
</tr>
</table>

<sub>© 2026 James Rios</sub>

---
<div align="center">

⭐ Si este proyecto te resulta útil, no olvides dejar una estrella en el repositorio.

</div>
