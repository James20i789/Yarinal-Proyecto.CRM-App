import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  DashboardCobranzaResponse,
  DashboardComercialResponse,
  DashboardInventarioResponse,
  TipoReporteCsv,
} from '../models/automatizacion-reporte.models';

@Injectable({ providedIn: 'root' })
export class ReporteApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/reportes`;

  obtenerDashboardComercial(
    desde?: string | null,
    hasta?: string | null
  ): Observable<DashboardComercialResponse> {
    const params = this.construirParamsRango(desde, hasta);
    return this.http.get<DashboardComercialResponse>(`${this.baseUrl}/comercial`, { params });
  }

  obtenerDashboardInventario(
    desde?: string | null,
    hasta?: string | null
  ): Observable<DashboardInventarioResponse> {
    const params = this.construirParamsRango(desde, hasta);
    return this.http.get<DashboardInventarioResponse>(`${this.baseUrl}/inventario`, { params });
  }

  obtenerDashboardCobranza(
    desde?: string | null,
    hasta?: string | null,
    fechaCorte?: string | null
  ): Observable<DashboardCobranzaResponse> {
    let params = this.construirParamsRango(desde, hasta);
    if (fechaCorte?.trim()) {
      params = params.set('fechaCorte', fechaCorte.trim());
    }
    return this.http.get<DashboardCobranzaResponse>(`${this.baseUrl}/cobranza`, { params });
  }

  exportarCsv(
    tipo: TipoReporteCsv,
    desde?: string | null,
    hasta?: string | null,
    fechaCorte?: string | null
  ): Observable<string> {
    let params = this.construirParamsRango(desde, hasta).set('tipo', tipo);
    if (fechaCorte?.trim()) {
      params = params.set('fechaCorte', fechaCorte.trim());
    }
    return this.http.get(`${this.baseUrl}/exportar-csv`, {
      params,
      responseType: 'text',
    });
  }

  descargarArchivoCsv(nombreArchivo: string, contenidoCsv: string): void {
    if (typeof document === 'undefined' || typeof URL.createObjectURL !== 'function') {
      return;
    }
    const blob = new Blob([contenidoCsv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = nombreArchivo;
    enlace.click();
    URL.revokeObjectURL(url);
  }

  private construirParamsRango(desde?: string | null, hasta?: string | null): HttpParams {
    let params = new HttpParams();
    if (desde?.trim()) {
      params = params.set('desde', desde.trim());
    }
    if (hasta?.trim()) {
      params = params.set('hasta', hasta.trim());
    }
    return params;
  }
}
