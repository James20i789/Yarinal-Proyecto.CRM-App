package pe.yarinal.crm.service.reporte;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.reporte.ReporteDtos.*;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class ReporteService {

    private final NamedParameterJdbcTemplate jdbc;

    public ReporteService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public DashboardComercialResponse obtenerDashboardComercial(LocalDate desdeOpc, LocalDate hastaOpc) {
        RangoFechas rango = normalizarRango(desdeOpc, hastaOpc);
        Long propietarioRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        MapSqlParameterSource params = crearParametrosRango(rango)
                .addValue("propietarioId", propietarioRestringido, Types.BIGINT);

        String sqlKpis = """
                WITH metricas AS (
                    SELECT
                        (SELECT COUNT(*) FROM lead_prospecto
                          WHERE archivado = 0 AND fusionado_en_id IS NULL
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)
                            AND fecha_creacion >= :desdeTs AND fecha_creacion < :hastaTs) AS total_leads,
                        (SELECT COUNT(*) FROM lead_prospecto
                          WHERE archivado = 0 AND fusionado_en_id IS NULL AND estado = 'CONVERTIDO'
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)
                            AND fecha_creacion >= :desdeTs AND fecha_creacion < :hastaTs) AS leads_convertidos,
                        (SELECT COUNT(*) FROM oportunidad
                          WHERE archivado = 0 AND estado = 'GANADA'
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)
                            AND fecha_creacion >= :desdeTs AND fecha_creacion < :hastaTs) AS oport_ganadas,
                        (SELECT COUNT(*) FROM oportunidad
                          WHERE archivado = 0 AND estado = 'PERDIDA'
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)
                            AND fecha_creacion >= :desdeTs AND fecha_creacion < :hastaTs) AS oport_perdidas,
                        (SELECT COALESCE(ROUND(AVG(TIMESTAMPDIFF(SECOND, fecha_creacion, COALESCE(fecha_cierre_real, fecha_actualizacion)) / 86400.0), 2), 0.00)
                           FROM oportunidad
                          WHERE archivado = 0 AND estado = 'GANADA'
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)
                            AND fecha_creacion >= :desdeTs AND fecha_creacion < :hastaTs) AS ciclo_venta_dias,
                        (SELECT COALESCE(SUM(total), 0.00) FROM pedido
                          WHERE estado NOT IN ('BORRADOR', 'CANCELADO')
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)
                            AND fecha_creacion >= :desdeTs AND fecha_creacion < :hastaTs) AS ventas_confirmadas,
                        (SELECT COALESCE(SUM(ROUND(monto * probabilidad / 100.0, 2)), 0.00) FROM oportunidad
                          WHERE archivado = 0 AND estado = 'ABIERTA'
                            AND (:propietarioId IS NULL OR propietario_id = :propietarioId)) AS forecast_ponderado
                )
                SELECT total_leads,
                       leads_convertidos,
                       COALESCE(ROUND(100.0 * leads_convertidos / NULLIF(total_leads, 0), 2), 0.00) AS tasa_conversion_pct,
                       oport_ganadas,
                       oport_perdidas,
                       COALESCE(ROUND(100.0 * oport_ganadas / NULLIF(oport_ganadas + oport_perdidas, 0), 2), 0.00) AS win_rate_pct,
                       ciclo_venta_dias,
                       ventas_confirmadas,
                       forecast_ponderado
                FROM metricas
                """;

        KpisComercialesResponse kpis = jdbc.queryForObject(sqlKpis, params, (rs, rowNum) -> new KpisComercialesResponse(
                rs.getLong("total_leads"),
                rs.getLong("leads_convertidos"),
                rs.getBigDecimal("tasa_conversion_pct"),
                rs.getLong("oport_ganadas"),
                rs.getLong("oport_perdidas"),
                rs.getBigDecimal("win_rate_pct"),
                rs.getBigDecimal("ciclo_venta_dias"),
                rs.getBigDecimal("ventas_confirmadas"),
                rs.getBigDecimal("forecast_ponderado")
        ));

        String sqlEmbudo = """
                SELECT ep.id AS etapa_id,
                       ep.nombre AS etapa_nombre,
                       ep.orden AS orden_etapa,
                       ep.probabilidad AS probabilidad_pct,
                       COUNT(o.id) AS cantidad_oportunidades,
                       COALESCE(SUM(o.monto), 0.00) AS monto_total,
                       COALESCE(SUM(ROUND(o.monto * o.probabilidad / 100.0, 2)), 0.00) AS forecast_ponderado
                FROM etapa_pipeline ep
                LEFT JOIN oportunidad o ON o.etapa_id = ep.id AND o.archivado = 0
                  AND (:propietarioId IS NULL OR o.propietario_id = :propietarioId)
                WHERE ep.activo = 1
                GROUP BY ep.pipeline_id, ep.id, ep.nombre, ep.orden, ep.probabilidad
                ORDER BY ep.pipeline_id ASC, ep.orden ASC
                """;
        List<EmbudoEtapaItem> embudo = jdbc.query(sqlEmbudo, params, (rs, i) -> new EmbudoEtapaItem(
                rs.getLong("etapa_id"),
                rs.getString("etapa_nombre"),
                rs.getInt("orden_etapa"),
                rs.getBigDecimal("probabilidad_pct"),
                rs.getLong("cantidad_oportunidades"),
                rs.getBigDecimal("monto_total"),
                rs.getBigDecimal("forecast_ponderado")
        ));

        String sqlMotivos = """
                SELECT mc.codigo AS codigo,
                       mc.nombre AS motivo,
                       COUNT(o.id) AS cantidad,
                       COALESCE(SUM(o.monto), 0.00) AS monto_perdido
                FROM motivo_cierre mc
                JOIN oportunidad o ON o.motivo_cierre_id = mc.id
                WHERE o.archivado = 0
                  AND o.estado = 'PERDIDA'
                  AND (:propietarioId IS NULL OR o.propietario_id = :propietarioId)
                  AND o.fecha_creacion >= :desdeTs AND o.fecha_creacion < :hastaTs
                GROUP BY mc.id, mc.codigo, mc.nombre
                ORDER BY monto_perdido DESC, mc.id ASC
                """;
        List<MotivoPerdidaItem> motivos = jdbc.query(sqlMotivos, params, (rs, i) -> new MotivoPerdidaItem(
                rs.getString("codigo"),
                rs.getString("motivo"),
                rs.getLong("cantidad"),
                rs.getBigDecimal("monto_perdido")
        ));

        String sqlPeriodo = """
                SELECT DATE_FORMAT(p.fecha_creacion, '%Y-%m') AS periodo,
                       COUNT(p.id) AS cantidad_pedidos,
                       COALESCE(SUM(p.total), 0.00) AS monto_total
                FROM pedido p
                WHERE p.estado NOT IN ('BORRADOR', 'CANCELADO')
                  AND (:propietarioId IS NULL OR p.propietario_id = :propietarioId)
                  AND p.fecha_creacion >= :desdeTs AND p.fecha_creacion < :hastaTs
                GROUP BY DATE_FORMAT(p.fecha_creacion, '%Y-%m')
                ORDER BY periodo DESC
                """;
        List<VentaPeriodoItem> porPeriodo = jdbc.query(sqlPeriodo, params, (rs, i) -> new VentaPeriodoItem(
                rs.getString("periodo"),
                rs.getLong("cantidad_pedidos"),
                rs.getBigDecimal("monto_total")
        ));

        String sqlVendedor = """
                SELECT COALESCE(u.id, 0) AS vendedor_id,
                       COALESCE(u.nombre_completo, 'Sin asignar') AS vendedor_nombre,
                       COUNT(p.id) AS cantidad_pedidos,
                       COALESCE(SUM(p.total), 0.00) AS monto_total
                FROM pedido p
                LEFT JOIN usuario u ON u.id = p.propietario_id
                WHERE p.estado NOT IN ('BORRADOR', 'CANCELADO')
                  AND (:propietarioId IS NULL OR p.propietario_id = :propietarioId)
                  AND p.fecha_creacion >= :desdeTs AND p.fecha_creacion < :hastaTs
                GROUP BY COALESCE(u.id, 0), COALESCE(u.nombre_completo, 'Sin asignar')
                ORDER BY monto_total DESC
                """;
        List<VentaVendedorItem> porVendedor = jdbc.query(sqlVendedor, params, (rs, i) -> new VentaVendedorItem(
                rs.getLong("vendedor_id"),
                rs.getString("vendedor_nombre"),
                rs.getLong("cantidad_pedidos"),
                rs.getBigDecimal("monto_total")
        ));

        String sqlProducto = """
                SELECT pv.id AS variante_id,
                       pv.sku AS sku,
                       pv.nombre_variante AS producto_nombre,
                       COALESCE(SUM(pl.cantidad), 0.0000) AS cantidad_vendida,
                       COALESCE(SUM(pl.total_linea), 0.00) AS monto_total
                FROM pedido_linea pl
                JOIN pedido p ON p.id = pl.pedido_id
                JOIN producto_variante pv ON pv.id = pl.variante_id
                WHERE p.estado NOT IN ('BORRADOR', 'CANCELADO')
                  AND (:propietarioId IS NULL OR p.propietario_id = :propietarioId)
                  AND p.fecha_creacion >= :desdeTs AND p.fecha_creacion < :hastaTs
                GROUP BY pv.id, pv.sku, pv.nombre_variante
                ORDER BY monto_total DESC, pv.id ASC
                """;
        List<VentaProductoItem> porProducto = jdbc.query(sqlProducto, params, (rs, i) -> new VentaProductoItem(
                rs.getLong("variante_id"),
                rs.getString("sku"),
                rs.getString("producto_nombre"),
                rs.getBigDecimal("cantidad_vendida"),
                rs.getBigDecimal("monto_total")
        ));

        String sqlCategoria = """
                SELECT c.id AS categoria_id,
                       c.nombre AS categoria_nombre,
                       COALESCE(SUM(pl.cantidad), 0.0000) AS cantidad_vendida,
                       COALESCE(SUM(pl.total_linea), 0.00) AS monto_total
                FROM pedido_linea pl
                JOIN pedido p ON p.id = pl.pedido_id
                JOIN producto_variante pv ON pv.id = pl.variante_id
                JOIN producto pr ON pr.id = pv.producto_id
                JOIN categoria c ON c.id = pr.categoria_id
                WHERE p.estado NOT IN ('BORRADOR', 'CANCELADO')
                  AND (:propietarioId IS NULL OR p.propietario_id = :propietarioId)
                  AND p.fecha_creacion >= :desdeTs AND p.fecha_creacion < :hastaTs
                GROUP BY c.id, c.nombre
                ORDER BY monto_total DESC, c.id ASC
                """;
        List<VentaCategoriaItem> porCategoria = jdbc.query(sqlCategoria, params, (rs, i) -> new VentaCategoriaItem(
                rs.getLong("categoria_id"),
                rs.getString("categoria_nombre"),
                rs.getBigDecimal("cantidad_vendida"),
                rs.getBigDecimal("monto_total")
        ));

        String sqlFuente = """
                SELECT sub.fuente_origen AS fuente,
                       COUNT(sub.pedido_id) AS cantidad_pedidos,
                       COALESCE(SUM(sub.total), 0.00) AS monto_total
                FROM (
                    SELECT p.id AS pedido_id,
                           p.total AS total,
                           COALESCE(
                               (SELECT lp.fuente
                                  FROM lead_prospecto lp
                                 WHERE (cot.oportunidad_id IS NOT NULL AND lp.oportunidad_id = cot.oportunidad_id)
                                    OR (p.contacto_id IS NOT NULL AND lp.contacto_id = p.contacto_id)
                                 ORDER BY lp.id ASC
                                 LIMIT 1),
                               'DIRECTO'
                           ) AS fuente_origen
                    FROM pedido p
                    LEFT JOIN cotizacion cot ON cot.id = p.cotizacion_id
                    WHERE p.estado NOT IN ('BORRADOR', 'CANCELADO')
                      AND (:propietarioId IS NULL OR p.propietario_id = :propietarioId)
                      AND p.fecha_creacion >= :desdeTs AND p.fecha_creacion < :hastaTs
                ) sub
                GROUP BY sub.fuente_origen
                ORDER BY monto_total DESC, sub.fuente_origen ASC
                """;
        List<VentaFuenteItem> porFuente = jdbc.query(sqlFuente, params, (rs, i) -> new VentaFuenteItem(
                rs.getString("fuente"),
                rs.getLong("cantidad_pedidos"),
                rs.getBigDecimal("monto_total")
        ));

        return new DashboardComercialResponse(
                rango.desde(),
                rango.hasta(),
                kpis,
                embudo,
                motivos,
                porPeriodo,
                porVendedor,
                porProducto,
                porCategoria,
                porFuente
        );
    }

    @Transactional(readOnly = true)
    public DashboardInventarioResponse obtenerDashboardInventario(LocalDate desdeOpc, LocalDate hastaOpc) {
        RangoFechas rango = normalizarRango(desdeOpc, hastaOpc);
        MapSqlParameterSource params = crearParametrosRango(rango);

        String sqlKpisInv = """
                SELECT
                    (SELECT COALESCE(SUM(ROUND(e.cant_fisica * pv.costo_promedio, 2)), 0.00)
                       FROM existencia e
                       JOIN ubicacion u ON u.id = e.ubicacion_id
                       JOIN almacen a ON a.id = u.almacen_id
                       JOIN producto_variante pv ON pv.id = e.variante_id
                      WHERE a.activo = 1) AS stock_valorizado,
                    (SELECT COALESCE(SUM(e.cant_fisica), 0.0000)
                       FROM existencia e
                       JOIN ubicacion u ON u.id = e.ubicacion_id
                       JOIN almacen a ON a.id = u.almacen_id
                      WHERE a.activo = 1) AS total_unidades,
                    (SELECT COUNT(*) FROM (
                        SELECT r.id,
                               r.stock_minimo,
                               COALESCE((
                                   SELECT SUM(e.cant_fisica - e.cant_reservada)
                                     FROM existencia e
                                     JOIN ubicacion u ON u.id = e.ubicacion_id
                                    WHERE e.variante_id = r.variante_id AND u.almacen_id = r.almacen_id
                               ), 0.0000) AS disp
                          FROM regla_reabastecimiento r
                         WHERE r.activo = 1
                     ) sb WHERE sb.disp <= sb.stock_minimo) AS skus_stock_bajo,
                    (SELECT COUNT(*) FROM producto_variante pv
                      WHERE pv.activo = 1
                        AND NOT EXISTS (
                            SELECT 1 FROM movimiento_stock m
                             WHERE m.variante_id = pv.id
                               AND m.fecha >= :desdeTs AND m.fecha < :hastaTs
                        )) AS skus_sin_movimiento
                """;
        KpisInventarioResponse kpis = jdbc.queryForObject(sqlKpisInv, params, (rs, rowNum) -> new KpisInventarioResponse(
                rs.getBigDecimal("stock_valorizado"),
                rs.getBigDecimal("total_unidades"),
                rs.getLong("skus_stock_bajo"),
                rs.getLong("skus_sin_movimiento")
        ));

        String sqlAlmacenes = """
                SELECT a.id AS almacen_id,
                       a.codigo AS almacen_codigo,
                       a.nombre AS almacen_nombre,
                       COALESCE(SUM(e.cant_fisica), 0.0000) AS unidades_fisicas,
                       COALESCE(SUM(e.cant_fisica - e.cant_reservada), 0.0000) AS unidades_disponibles,
                       COALESCE(SUM(ROUND(e.cant_fisica * pv.costo_promedio, 2)), 0.00) AS valorizado_total
                FROM almacen a
                LEFT JOIN ubicacion u ON u.almacen_id = a.id
                LEFT JOIN existencia e ON e.ubicacion_id = u.id
                LEFT JOIN producto_variante pv ON pv.id = e.variante_id
                WHERE a.activo = 1
                GROUP BY a.id, a.codigo, a.nombre
                ORDER BY valorizado_total DESC, a.id ASC
                """;
        List<StockValorizadoAlmacenItem> porAlmacen = jdbc.query(sqlAlmacenes, Map.of(), (rs, i) -> new StockValorizadoAlmacenItem(
                rs.getLong("almacen_id"),
                rs.getString("almacen_codigo"),
                rs.getString("almacen_nombre"),
                rs.getBigDecimal("unidades_fisicas"),
                rs.getBigDecimal("unidades_disponibles"),
                rs.getBigDecimal("valorizado_total")
        ));

        String sqlRotacion = """
                SELECT sub.variante_id,
                       sub.sku,
                       sub.nombre_variante,
                       sub.salidas_periodo,
                       sub.stock_actual,
                       COALESCE(ROUND(sub.salidas_periodo / NULLIF(sub.stock_actual, 0), 4), 0.0000) AS indice_rotacion
                FROM (
                    SELECT pv.id AS variante_id,
                           pv.sku AS sku,
                           pv.nombre_variante AS nombre_variante,
                           COALESCE((
                               SELECT SUM(m.cantidad) FROM movimiento_stock m
                                WHERE m.variante_id = pv.id AND m.tipo = 'SALIDA'
                                  AND m.fecha >= :desdeTs AND m.fecha < :hastaTs
                           ), 0.0000) AS salidas_periodo,
                           COALESCE((
                               SELECT SUM(e.cant_fisica) FROM existencia e WHERE e.variante_id = pv.id
                           ), 0.0000) AS stock_actual
                    FROM producto_variante pv
                    WHERE pv.activo = 1
                ) sub
                ORDER BY indice_rotacion DESC, sub.salidas_periodo DESC, sub.variante_id ASC
                """;
        List<RotacionProductoItem> rotacion = jdbc.query(sqlRotacion, params, (rs, i) -> new RotacionProductoItem(
                rs.getLong("variante_id"),
                rs.getString("sku"),
                rs.getString("nombre_variante"),
                rs.getBigDecimal("salidas_periodo"),
                rs.getBigDecimal("stock_actual"),
                rs.getBigDecimal("indice_rotacion")
        ));

        String sqlSinMov = """
                SELECT pv.id AS variante_id,
                       pv.sku AS sku,
                       pv.nombre_variante AS nombre_variante,
                       COALESCE(SUM(e.cant_fisica), 0.0000) AS stock_actual,
                       COALESCE(ROUND(COALESCE(SUM(e.cant_fisica), 0.0000) * pv.costo_promedio, 2), 0.00) AS valorizado
                FROM producto_variante pv
                LEFT JOIN existencia e ON e.variante_id = pv.id
                WHERE pv.activo = 1
                  AND NOT EXISTS (
                      SELECT 1 FROM movimiento_stock m
                       WHERE m.variante_id = pv.id
                         AND m.fecha >= :desdeTs AND m.fecha < :hastaTs
                  )
                GROUP BY pv.id, pv.sku, pv.nombre_variante, pv.costo_promedio
                ORDER BY valorizado DESC, pv.id ASC
                """;
        List<ProductoSinMovimientoItem> sinMov = jdbc.query(sqlSinMov, params, (rs, i) -> new ProductoSinMovimientoItem(
                rs.getLong("variante_id"),
                rs.getString("sku"),
                rs.getString("nombre_variante"),
                rs.getBigDecimal("stock_actual"),
                rs.getBigDecimal("valorizado")
        ));

        String sqlStockBajo = """
                SELECT sub.variante_id,
                       sub.sku,
                       sub.almacen_nombre,
                       sub.stock_disponible,
                       sub.stock_minimo,
                       sub.cantidad_reorden
                FROM (
                    SELECT r.id AS regla_id,
                           pv.id AS variante_id,
                           pv.sku AS sku,
                           a.nombre AS almacen_nombre,
                           r.stock_minimo AS stock_minimo,
                           r.cantidad_reorden AS cantidad_reorden,
                           COALESCE((
                               SELECT SUM(e.cant_fisica - e.cant_reservada)
                                 FROM existencia e
                                 JOIN ubicacion u ON u.id = e.ubicacion_id
                                WHERE e.variante_id = r.variante_id AND u.almacen_id = r.almacen_id
                           ), 0.0000) AS stock_disponible
                    FROM regla_reabastecimiento r
                    JOIN producto_variante pv ON pv.id = r.variante_id
                    JOIN almacen a ON a.id = r.almacen_id
                    WHERE r.activo = 1
                ) sub
                WHERE sub.stock_disponible <= sub.stock_minimo
                ORDER BY sub.stock_disponible ASC, sub.regla_id ASC
                """;
        List<StockBajoReporteItem> stockBajo = jdbc.query(sqlStockBajo, Map.of(), (rs, i) -> new StockBajoReporteItem(
                rs.getLong("variante_id"),
                rs.getString("sku"),
                rs.getString("almacen_nombre"),
                rs.getBigDecimal("stock_disponible"),
                rs.getBigDecimal("stock_minimo"),
                rs.getBigDecimal("cantidad_reorden")
        ));

        String sqlKardexTipo = """
                SELECT m.tipo AS tipo_movimiento,
                       COUNT(m.id) AS cantidad_movimientos,
                       COALESCE(SUM(m.cantidad), 0.0000) AS unidades_totales
                FROM movimiento_stock m
                WHERE m.fecha >= :desdeTs AND m.fecha < :hastaTs
                GROUP BY m.tipo
                ORDER BY cantidad_movimientos DESC, m.tipo ASC
                """;
        List<KardexResumenTipoItem> resumenKardex = jdbc.query(sqlKardexTipo, params, (rs, i) -> new KardexResumenTipoItem(
                rs.getString("tipo_movimiento"),
                rs.getLong("cantidad_movimientos"),
                rs.getBigDecimal("unidades_totales")
        ));

        return new DashboardInventarioResponse(
                rango.desde(),
                rango.hasta(),
                kpis,
                porAlmacen,
                rotacion,
                sinMov,
                stockBajo,
                resumenKardex
        );
    }

    @Transactional(readOnly = true)
    public DashboardCobranzaResponse obtenerDashboardCobranza(
            LocalDate desdeOpc,
            LocalDate hastaOpc,
            LocalDate fechaCorteOpc
    ) {
        RangoFechas rango = normalizarRango(desdeOpc, hastaOpc);
        LocalDate fechaCorte = fechaCorteOpc != null ? fechaCorteOpc : LocalDate.now(ZoneOffset.UTC);
        Long propietarioRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        MapSqlParameterSource params = crearParametrosRango(rango)
                .addValue("fechaCorte", java.sql.Date.valueOf(fechaCorte))
                .addValue("propietarioId", propietarioRestringido, Types.BIGINT);

        String sqlAging = """
                SELECT COALESCE(SUM(f.saldo), 0.00) AS total_por_cobrar,
                       COALESCE(SUM(CASE WHEN GREATEST(0, DATEDIFF(:fechaCorte, f.fecha_vencimiento)) <= 30 THEN f.saldo ELSE 0.00 END), 0.00) AS tramo_0_30,
                       COALESCE(SUM(CASE WHEN DATEDIFF(:fechaCorte, f.fecha_vencimiento) BETWEEN 31 AND 60 THEN f.saldo ELSE 0.00 END), 0.00) AS tramo_31_60,
                       COALESCE(SUM(CASE WHEN DATEDIFF(:fechaCorte, f.fecha_vencimiento) BETWEEN 61 AND 90 THEN f.saldo ELSE 0.00 END), 0.00) AS tramo_61_90,
                       COALESCE(SUM(CASE WHEN DATEDIFF(:fechaCorte, f.fecha_vencimiento) > 90 THEN f.saldo ELSE 0.00 END), 0.00) AS tramo_mas_90,
                       (SELECT COALESCE(SUM(p.monto_aplicado), 0.00)
                          FROM pago p
                          JOIN factura fac ON fac.id = p.factura_id
                          JOIN pedido ped2 ON ped2.id = fac.pedido_id
                         WHERE p.revertido = 0
                           AND (:propietarioId IS NULL OR ped2.propietario_id = :propietarioId)
                           AND p.fecha_pago >= :desdeTs AND p.fecha_pago < :hastaTs) AS total_cobrado_periodo
                FROM factura f
                JOIN pedido ped ON ped.id = f.pedido_id
                WHERE f.estado IN ('EMITIDA', 'PAGADA_PARCIAL', 'VENCIDA')
                  AND f.saldo > 0.00
                  AND (:propietarioId IS NULL OR ped.propietario_id = :propietarioId)
                """;
        KpisCobranzaResponse kpis = jdbc.queryForObject(sqlAging, params, (rs, rowNum) -> new KpisCobranzaResponse(
                fechaCorte,
                rs.getBigDecimal("total_por_cobrar"),
                rs.getBigDecimal("tramo_0_30"),
                rs.getBigDecimal("tramo_31_60"),
                rs.getBigDecimal("tramo_61_90"),
                rs.getBigDecimal("tramo_mas_90"),
                rs.getBigDecimal("total_cobrado_periodo")
        ));

        String sqlMetodos = """
                SELECT pd.metodo AS metodo_pago,
                       COUNT(DISTINCT p.id) AS cantidad_pagos,
                       COALESCE(SUM(pd.monto), 0.00) AS monto_recibido_total
                FROM pago_detalle pd
                JOIN pago p ON p.id = pd.pago_id
                JOIN factura f ON f.id = p.factura_id
                JOIN pedido ped ON ped.id = f.pedido_id
                WHERE p.revertido = 0
                  AND (:propietarioId IS NULL OR ped.propietario_id = :propietarioId)
                  AND p.fecha_pago >= :desdeTs AND p.fecha_pago < :hastaTs
                GROUP BY pd.metodo
                ORDER BY monto_recibido_total DESC, pd.metodo ASC
                """;
        List<CobroMetodoPagoItem> porMetodo = jdbc.query(sqlMetodos, params, (rs, i) -> new CobroMetodoPagoItem(
                rs.getString("metodo_pago"),
                rs.getLong("cantidad_pagos"),
                rs.getBigDecimal("monto_recibido_total")
        ));

        String sqlActividad = """
                SELECT u.id AS usuario_id,
                       u.username AS username,
                       u.nombre_completo AS nombre_completo,
                       (SELECT COUNT(*) FROM actividad a
                         WHERE a.usuario_id = u.id
                           AND a.fecha_evento >= :desdeTs AND a.fecha_evento < :hastaTs) AS actividades_registradas,
                       (SELECT COUNT(*) FROM tarea t
                         WHERE t.responsable_id = u.id AND t.estado = 'COMPLETADA' AND t.archivado = 0) AS tareas_completadas,
                       (SELECT COUNT(*) FROM tarea t
                         WHERE t.responsable_id = u.id AND t.estado IN ('PENDIENTE', 'EN_PROGRESO') AND t.archivado = 0) AS tareas_pendientes
                FROM usuario u
                WHERE u.activo = 1
                  AND (:propietarioId IS NULL OR u.id = :propietarioId)
                ORDER BY actividades_registradas DESC, tareas_completadas DESC, u.id ASC
                """;
        List<ActividadVendedorItem> actividad = jdbc.query(sqlActividad, params, (rs, i) -> new ActividadVendedorItem(
                rs.getLong("usuario_id"),
                rs.getString("username"),
                rs.getString("nombre_completo"),
                rs.getLong("actividades_registradas"),
                rs.getLong("tareas_completadas"),
                rs.getLong("tareas_pendientes")
        ));

        return new DashboardCobranzaResponse(
                rango.desde(),
                rango.hasta(),
                kpis,
                porMetodo,
                actividad
        );
    }

    @Transactional(readOnly = true)
    public String exportarCsv(TipoReporteCsv tipo, LocalDate desdeOpc, LocalDate hastaOpc, LocalDate fechaCorteOpc) {
        StringBuilder csv = new StringBuilder();
        switch (tipo) {
            case COMERCIAL -> {
                DashboardComercialResponse d = obtenerDashboardComercial(desdeOpc, hastaOpc);
                csv.append("seccion,clave,cantidad,monto,extra\n");
                csv.append("KPI,LEADS_TOTALES,").append(d.kpis().totalLeads()).append(",0.00,").append(d.kpis().tasaConversionLeadClientePct()).append("%\n");
                csv.append("KPI,WIN_RATE,").append(d.kpis().oportunidadesGanadas()).append(",0.00,").append(d.kpis().winRatePct()).append("%\n");
                csv.append("KPI,VENTAS_CONFIRMADAS,0,").append(d.kpis().ventasConfirmadasTotal()).append(",ciclo_dias=").append(d.kpis().cicloVentaPromedioDias()).append("\n");
                csv.append("KPI,FORECAST_PONDERADO,0,").append(d.kpis().forecastPonderadoTotal()).append(",\n");
                for (EmbudoEtapaItem e : d.embudoPorEtapa()) {
                    csv.append("EMBUDO,").append(escaparCsv(e.etapaNombre())).append(",")
                            .append(e.cantidadOportunidades()).append(",")
                            .append(e.montoTotal()).append(",forecast=").append(e.forecastPonderado()).append("\n");
                }
                for (VentaProductoItem vp : d.ventasPorProducto()) {
                    csv.append("VENTA_PRODUCTO,").append(escaparCsv(vp.sku())).append(",")
                            .append(vp.cantidadVendida()).append(",")
                            .append(vp.montoTotal()).append(",").append(escaparCsv(vp.productoNombre())).append("\n");
                }
            }
            case INVENTARIO -> {
                DashboardInventarioResponse d = obtenerDashboardInventario(desdeOpc, hastaOpc);
                csv.append("seccion,codigo,descripcion,unidades,valorizado\n");
                csv.append("KPI,STOCK_VALORIZADO,Total global,").append(d.kpis().totalUnidadesFisicas())
                        .append(",").append(d.kpis().stockValorizadoTotal()).append("\n");
                for (StockValorizadoAlmacenItem a : d.stockValorizadoPorAlmacen()) {
                    csv.append("ALMACEN,").append(escaparCsv(a.almacenCodigo())).append(",")
                            .append(escaparCsv(a.almacenNombre())).append(",")
                            .append(a.unidadesFisicas()).append(",")
                            .append(a.valorizadoTotal()).append("\n");
                }
                for (RotacionProductoItem r : d.rotacionInventario()) {
                    csv.append("ROTACION,").append(escaparCsv(r.sku())).append(",")
                            .append(escaparCsv(r.nombreVariante())).append(",")
                            .append(r.salidasPeriodo()).append(",rotacion=").append(r.indiceRotacion()).append("\n");
                }
            }
            case COBRANZA -> {
                DashboardCobranzaResponse d = obtenerDashboardCobranza(desdeOpc, hastaOpc, fechaCorteOpc);
                csv.append("seccion,concepto,cantidad,monto\n");
                csv.append("AGING,TOTAL_POR_COBRAR,0,").append(d.kpis().totalPorCobrar()).append("\n");
                csv.append("AGING,TRAMO_0_30,0,").append(d.kpis().tramo0a30()).append("\n");
                csv.append("AGING,TRAMO_31_60,0,").append(d.kpis().tramo31a60()).append("\n");
                csv.append("AGING,TRAMO_61_90,0,").append(d.kpis().tramo61a90()).append("\n");
                csv.append("AGING,TRAMO_MAS_90,0,").append(d.kpis().tramoMas90()).append("\n");
                for (CobroMetodoPagoItem m : d.cobrosPorMetodoPago()) {
                    csv.append("METODO_PAGO,").append(escaparCsv(m.metodoPago())).append(",")
                            .append(m.cantidadPagos()).append(",").append(m.montoRecibidoTotal()).append("\n");
                }
            }
        }
        return csv.toString();
    }

    private RangoFechas normalizarRango(LocalDate desdeOpc, LocalDate hastaOpc) {
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
        LocalDate desde = desdeOpc != null ? desdeOpc : hoy.minusDays(180);
        LocalDate hasta = hastaOpc != null ? hastaOpc : hoy.plusDays(1);
        if (hasta.isBefore(desde)) {
            hasta = desde;
        }
        Instant desdeTs = desde.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant hastaTs = hasta.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return new RangoFechas(desde, hasta, desdeTs, hastaTs);
    }

    private MapSqlParameterSource crearParametrosRango(RangoFechas rango) {
        return new MapSqlParameterSource()
                .addValue("desdeTs", Timestamp.from(rango.desdeTs()))
                .addValue("hastaTs", Timestamp.from(rango.hastaTs()));
    }

    private static String escaparCsv(String texto) {
        return NormalizacionCrmUtils.escaparCeldaCsv(texto);
    }

    private record RangoFechas(LocalDate desde, LocalDate hasta, Instant desdeTs, Instant hastaTs) {
    }
}
