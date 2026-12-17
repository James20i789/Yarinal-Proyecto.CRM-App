# Yarinal CRM APP

[![CI](https://github.com/James20i789/Yarinal-Proyecto.CRM-App/actions/workflows/ci.yml/badge.svg)](https://github.com/James20i789/Yarinal-Proyecto.CRM-App/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21_LTS-0F766E)
![Spring Boot 3.5](https://img.shields.io/badge/Spring_Boot-3.5-16A34A)
![Angular 22](https://img.shields.io/badge/Angular-22-DC2626)
![MySQL 8.4](https://img.shields.io/badge/MySQL-8.4_LTS-2563EB)
![License MIT](https://img.shields.io/badge/License-MIT-F59E0B)

**Yarinal CRM App** es una plataforma integral **CRM + Inventario + Ventas + Cobranza** diseñada para pequeñas y medianas empresas. Combina la experiencia comercial centrada en el cliente de **HubSpot** (captación omnicanal con UTM, scoring, línea de tiempo unificada, tablero kanban con pronóstico, listas inteligentes y automatización) con la trazabilidad operativa de **Odoo** (cotización, pedido, reserva de stock, inventario con movimientos inmutables, compras, valoración con costo promedio ponderado y facturación interna).

Todo el flujo de negocio opera sobre un único modelo relacional transaccional en **MySQL 8.4 LTS**, con migraciones versionadas en **Flyway**, API REST documentada en **OpenAPI/Swagger**, manejo uniforme de errores **RFC 9457 (`ProblemDetail`)**, frontend **Angular standalone** en CSS puro sin frameworks visuales externos y despliegue reproducible mediante un solo comando `docker compose up`.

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
| **Fase 10** | Pruebas E2E Playwright del flujo completo, optimización N+1, datos demo y publicación | `v1.0.0` | Pendiente |

---

## Alcance funcional por módulo

- **M1 Captación:** formulario público con honeypot y límite de tasa, alta manual, importación CSV con vista previa, UTM, scoring configurable, round-robin y conversión atómica.
- **M2 Contactos y empresas:** ciclo de vida, propiedades personalizadas, etiquetas, relación N:M con rol, fusión de duplicados, consentimiento/anonimización (Ley N.º 29733), segmentación RFM y ficha 360°.
- **M3 Pipeline:** múltiples embudos, tablero kanban con validación de etapa, motivos de cierre e historial de permanencia con forecast ponderado.
- **M4 Actividades y tareas:** línea de tiempo polimórfica verificada en servicio, agenda y bandeja *Mis tareas de hoy*.
- **M5 Automatización:** reglas disparador → condiciones → acciones, plantillas de correo y tareas programadas idempotentes.
- **M6 Catálogo:** árbol de categorías, productos almacenables/consumibles/servicios, variantes, kits y listas de precios.
- **M7 Inventario:** multi-almacén, ubicaciones, lotes/series, movimientos inmutables, bloqueo pesimista sin stock negativo y conteo físico con aprobación.
- **M8 Compras:** proveedores, órdenes de compra, recepciones parciales/totales con recálculo de costo promedio y devoluciones.
- **M9 Ventas:** cotizaciones versionadas con PDF, pedidos con reserva automática de stock, entregas y devoluciones.
- **M10 Facturación y pagos:** comprobantes internos con serie/correlativo sin huecos, pagos mixtos con vuelto exacto, notas de crédito, anulación atómica y antigüedad de saldos.
- **M11 Postventa:** tickets de soporte vinculados a contacto y pedido con control de SLA.
- **M12 Reportes y dashboards:** KPIs comerciales, inventario valorizado, rotación y cuentas por cobrar agregados en base de datos con exportación CSV.
- **M13 Administración y seguridad:** usuarios, 7 roles, permisos granulares por módulo/acción, equipos, auditoría y parámetros de empresa.

---

## Arquitectura y modelo de datos

```mermaid
flowchart LR
  Browser["Cliente Web"] --> Frontend["Angular Standalone + Nginx (:4200)"]
  Frontend -->|"/api/v1/*"| Backend["Spring Boot 3.5 · Java 21 (:8080)"]
  Backend -->|"Flyway + JPA"| MySQL[("MySQL 8.4 LTS (:3306)")]
```

Documentación detallada en [`/docs`](./docs):
- [Modelo ER completo y diccionario de tablas](./docs/er/modelo-datos.md)
- [Arquitectura, las 7 máquinas de estado y matriz Rol × Permiso](./docs/diagramas/arquitectura.md)
- [Decisiones técnicas (ADRs)](./docs/adr/README.md)

---

## Stack tecnológico

| Capa | Tecnología |
|---|---|
| **Base de datos** | MySQL 8.4 LTS (`InnoDB`, `utf8mb4_0900_ai_ci`, UTC) |
| **Backend** | Java 21, Spring Boot 3.5, Spring Data JPA/Hibernate (`ddl-auto=validate`), Spring Security, Bean Validation, Actuator, Flyway, MapStruct 1.6, springdoc-openapi 2.10 |
| **Frontend** | Angular 22 (standalone, TypeScript `strict`, lazy loading, formularios reactivos), `@angular/cdk/drag-drop`, CSS puro (`:root`, Grid, Flexbox) |
| **Infraestructura y QA** | Docker Compose, Nginx, GitHub Actions, JUnit 5 + Testcontainers (`mysql:8.4`), Vitest, Playwright |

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
├── backend/                # API REST Spring Boot 3.5 + Flyway + Testcontainers
├── frontend/               # SPA Angular 22 standalone + CSS puro + Nginx
├── docs/                   # Modelo ER, máquinas de estado, ADRs y capturas
├── .github/workflows/      # Pipeline CI (backend, frontend y smoke test Docker)
├── docker-compose.yml      # Orquestación MySQL 8.4 + Backend + Frontend
├── .env.example            # Plantilla de variables de entorno
├── LICENSE                 # Licencia MIT
└── README.md
```

---

## Ejecución de pruebas

```bash
# Backend: pruebas unitarias e integración con Testcontainers MySQL 8.4
cd backend
mvn verify

# Frontend: compilación estricta y pruebas unitarias
cd ../frontend
npm ci
npm run build
npm test
```

---

## Fuera de alcance y Roadmap

- **Fuera de alcance:** contabilidad general (libro diario/mayor), planillas laborales, facturación electrónica fiscal oficial (OSE/SUNAT), envío masivo de campañas de correo (ESP) e inteligencia artificial generativa.
- **Roadmap posterior a `v1.0.0`:** integración opcional con facturadores electrónicos vía webhook, caché distribuida con Redis para catálogos de alto tráfico y aplicación móvil progresiva (PWA) para fuerza de ventas en campo.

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
Programador en formación | Autor de este proyecto <strong>Yarinal CRM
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
