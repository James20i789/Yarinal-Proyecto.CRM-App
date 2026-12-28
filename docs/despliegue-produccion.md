# Guía Operativa de Despliegue y Gate de Producción · Yarinal CRM App

> **Regla crítica:** Nunca utilice `docker-compose.yml` ni `.env.example` directamente frente a Internet. Para entornos productivos utilice exclusivamente [`docker-compose.prod.yml`](../docker-compose.prod.yml) con un archivo `.env.prod` creado en el servidor (nunca versionado en Git) y detrás de un terminador TLS/HTTPS válido.

---

## Fase 1 · Protección de línea base y ramas
1. Conservar congelada la línea base **`v1.0.0`** (`main` en `414bbe5` y los 10 tags históricos `v0.1.0`–`v1.0.0`).
2. Configurar en GitHub (**Settings → Branches → Branch protection rules** sobre `main`):
   - Exigir Pull Request y revisión aprobada antes de integrar.
   - Exigir checks obligatorios en verde: `Backend (Java 21 + MySQL 8.4 Testcontainers)`, `Frontend (Angular + TypeScript strict)` y `Smoke Test Docker Compose`.
   - Bloquear `force-push` y borrado de rama.
3. Revisar diff completo y checks del PR antes de aprobar cualquier integración.

## Fase 2 · Dominio, DNS y TLS/HTTPS
1. Configurar registros DNS `A` (y `AAAA` si aplica) apuntando exclusivamente a la IP del servidor productivo y eliminar registros heredados.
2. Instalar un proxy inverso con TLS renovable (Caddy o Nginx + Certbot/Let's Encrypt) en el host:
   - Forzar redirección `HTTP (80) → HTTPS (443)` y habilitar `Strict-Transport-Security` (HSTS).
   - Reenviar tráfico HTTPS a `http://127.0.0.1:8081` (el puerto local donde se enlaza el contenedor `frontend` en `docker-compose.prod.yml`).
3. Validar certificado TLS y cadena de confianza desde una red externa antes de abrir acceso al CRM.

## Fase 3 · Secretos y validación fail-fast
El backend incorpora [`ProduccionSeguridadValidator`](../backend/src/main/java/pe/yarinal/crm/config/ProduccionSeguridadValidator.java) (`@Profile("prod")`) y [`application-prod.yml`](../backend/src/main/resources/application-prod.yml), que **abortan el arranque** si falta `JWT_SECRET`, `DB_PASSWORD` o `CORS_ALLOWED_ORIGINS`, si contienen valores de ejemplo/respaldo, si `JWT_COOKIE_SECURE != true`, si `SWAGGER_ENABLED != false`, o si `CORS_ALLOWED_ORIGINS` usa HTTP/comodines/localhost.

En el servidor (nunca en Git):
```bash
cp .env.prod.example .env.prod
chmod 600 .env.prod

# Generar secretos criptograficamente seguros (ejecutar en el servidor):
openssl rand -base64 48   # -> JWT_SECRET
openssl rand -base64 32   # -> MYSQL_PASSWORD
openssl rand -base64 32   # -> MYSQL_ROOT_PASSWORD
```
Configurar en `.env.prod`:
- `CORS_ALLOWED_ORIGINS=https://crm.tu-dominio-real.com` (origen HTTPS exacto).
- `docker-compose.prod.yml` fija automáticamente `SPRING_PROFILES_ACTIVE=prod`, `JWT_COOKIE_SECURE=true` y `SWAGGER_ENABLED=false`.

## Fase 4 · Red, firewall, contenedores y respaldos
- **Aislamiento de red en `docker-compose.prod.yml`:**
  - `mysql` (`mysql:8.4.8`): **sin puertos publicados en host**, unido únicamente a `db_net` (`internal: true`).
  - `backend`: **sin puertos publicados en host**, accesible únicamente desde `frontend` en `app_net`, ejecutado como usuario no-root `yarinal`.
  - `frontend`: imagen sin privilegios `nginxinc/nginx-unprivileged:1.27.4-alpine` en puerto interno `8080`, enlazado en host a `127.0.0.1:8081` (solo accesible vía el terminador HTTPS local) con cabecera `Content-Security-Policy` estricta.
- **Firewall del host (`ufw`):** permitir únicamente `443/tcp` (y `80/tcp` solo para reto ACME/redirección HTTPS) + administración SSH restringida por IP/llave. Bloquear `3306`, `8080`, `8081`.
- **Backup cifrado y prueba de restauración antes de cada migración:**
```bash
# Backup cifrado con GPG (ejecutar en servidor)
docker compose --env-file .env.prod -f docker-compose.prod.yml exec -T mysql \
  mysqldump --single-transaction --routines --triggers -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE" \
  | gzip | gpg --symmetric --cipher-algo AES256 -o "backup-yarinal-$(date -u +%Y%m%dT%H%M%SZ).sql.gz.gpg"
```
Probar la restauración en una base temporal de staging antes de considerar el backup válido.

## Fases 5 y 6 · Aislamiento entre usuarios y SQL Injection
- Cobertura automatizada en [`AislamientoYSeguridadIntegrationIT.java`](../backend/src/test/java/pe/yarinal/crm/integration/AislamientoYSeguridadIntegrationIT.java) (MySQL 8.4 real) y [`AislamientoCarteraSecurityTest.java`](../backend/src/test/java/pe/yarinal/crm/service/AislamientoCarteraSecurityTest.java) (pruebas unitarias):
  - Aislamiento horizontal `VENDEDOR A` vs `VENDEDOR B` en M1 (Leads), M2 (Contactos/Empresas), M3 (Oportunidades/Kanban/CSV), M4 (Tareas/Mis tareas de hoy), M9 (Cotizaciones/Pedidos), M10 (Facturas/Pagos/Notas de crédito/Antigüedad), M11 (Tickets Postventa) y M12 (Reportes Comercial y Cobranza), incluyendo bloqueo de asociaciones cruzadas por ID.
  - Rate-limit por IP en `/api/v1/auth/login` (`RateLimiterLoginService`), sesión sin `refreshToken` en `sessionStorage` (solo cookie `HttpOnly; SameSite=Strict`), pruebas negativas de SQL Injection en `q`, `sort` (whitelist en `PaginacionUtils`), motor de filtros Nivel 3 (`MotorFiltroUniversal`), entradas sobredimensionadas y neutralización de CSV Formula Injection (`NormalizacionCrmUtils.escaparCeldaCsv`).

## Fases 7 y 8 · Validación en staging, apertura gradual y rollback
Verificaciones externas obligatorias antes de tráfico real:
```bash
# 1. Confirmar HTTPS y cabeceras de seguridad
curl -fsSI https://crm.tu-dominio-real.com/

# 2. Confirmar que Swagger y api-docs estan deshabilitados (404)
curl -s -o /dev/null -w "%{http_code}\n" https://crm.tu-dominio-real.com/swagger-ui/index.html
curl -s -o /dev/null -w "%{http_code}\n" https://crm.tu-dominio-real.com/v3/api-docs

# 3. Confirmar que puertos internos (3306, 8080) NO responden desde el exterior
```
- **Rollback probado:** detener stack, restaurar snapshot de `mysql_prod_data` desde el último backup cifrado y desplegar el tag estable anterior (`git checkout v1.0.0`).
- **Apertura gradual:** habilitar primero un grupo piloto monitoreando respuestas `4xx`/`5xx`, intentos fallidos de login, uso de disco/RAM y rotación de logs sin datos personales.

---

## Gate Obligatorio de Producción

Marcar **LISTO PARA PRODUCCIÓN** únicamente cuando **todas** las filas estén en `VERIFICADO`:

| Control | Alcance | Estado en código/CI | Estado en servidor destino |
|---|---|---|---|
| Validación fail-fast de secretos y perfil `prod` | Código + Test unitario | Verificado en `main` (`v1.1.0`) | Pendiente de despliegue |
| Aislamiento de red Docker (`mysql` y `backend` sin puertos, Nginx sin `root`) | `docker-compose.prod.yml` + `frontend/Dockerfile` | Verificado en `main` (`v1.1.0`) | Pendiente de despliegue |
| Aislamiento horizontal entre usuarios (M1–M4, M9–M12) y asociaciones cruzadas | `AislamientoCarteraSecurityTest` + `AislamientoYSeguridadIntegrationIT` | Verificado en CI MySQL 8.4 (`main`) | Pendiente de validación en staging |
| Rate-limit login por IP, cookie `HttpOnly` sin `sessionStorage` y páginas legales | `RateLimiterLoginServiceTest` + Vitest 44/44 | Verificado en CI (`main`) | Pendiente de validación en staging |
| Pruebas negativas de SQL Injection y whitelists | `AislamientoYSeguridadIntegrationIT` | Verificado en CI MySQL 8.4 | Pendiente de validación en staging |
| Dominio real, DNS A/AAAA y certificado TLS/HTTPS | Infraestructura | N/A (operativo) | **PENDIENTE EN SERVIDOR** |
| Rotación real de `JWT_SECRET` y contraseñas MySQL | Infraestructura | N/A (nunca en Git) | **PENDIENTE EN SERVIDOR** |
| Swagger deshabilitado (`404`) y firewall externo verificado | Infraestructura | Forzado en `prod` | **PENDIENTE EN SERVIDOR** |
| Backup cifrado + prueba de restauración + rollback probado | Infraestructura | Documentado en runbook | **PENDIENTE EN SERVIDOR** |
