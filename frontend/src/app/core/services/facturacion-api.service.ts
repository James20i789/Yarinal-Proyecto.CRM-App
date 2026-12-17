import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AntiguedadSaldosResponse,
  AnularFacturaRequest,
  EmitirFacturaRequest,
  FacturaItem,
  NotaCreditoItem,
  NotaCreditoRequest,
  PagoItem,
  RegistrarPagoRequest,
} from '../models/facturacion-postventa.models';

@Injectable({ providedIn: 'root' })
export class FacturacionApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/facturacion`;

  listarFacturas(): Observable<readonly FacturaItem[]> {
    return this.http.get<readonly FacturaItem[]>(`${this.baseUrl}/facturas`);
  }

  obtenerFactura(id: number): Observable<FacturaItem> {
    return this.http.get<FacturaItem>(`${this.baseUrl}/facturas/${id}`);
  }

  emitirFactura(payload: EmitirFacturaRequest): Observable<FacturaItem> {
    return this.http.post<FacturaItem>(`${this.baseUrl}/facturas`, payload);
  }

  listarPagos(facturaId: number): Observable<readonly PagoItem[]> {
    return this.http.get<readonly PagoItem[]>(`${this.baseUrl}/facturas/${facturaId}/pagos`);
  }

  registrarPago(facturaId: number, payload: RegistrarPagoRequest): Observable<PagoItem> {
    return this.http.post<PagoItem>(`${this.baseUrl}/facturas/${facturaId}/pagos`, payload);
  }

  listarNotasCredito(facturaId: number): Observable<readonly NotaCreditoItem[]> {
    return this.http.get<readonly NotaCreditoItem[]>(
      `${this.baseUrl}/facturas/${facturaId}/notas-credito`
    );
  }

  emitirNotaCredito(
    facturaId: number,
    payload: NotaCreditoRequest
  ): Observable<NotaCreditoItem> {
    return this.http.post<NotaCreditoItem>(
      `${this.baseUrl}/facturas/${facturaId}/notas-credito`,
      payload
    );
  }

  anularFactura(facturaId: number, payload: AnularFacturaRequest): Observable<FacturaItem> {
    return this.http.post<FacturaItem>(`${this.baseUrl}/facturas/${facturaId}/anular`, payload);
  }

  obtenerAntiguedadSaldos(fechaCorte?: string | null): Observable<AntiguedadSaldosResponse> {
    let params = new HttpParams();
    if (fechaCorte?.trim()) {
      params = params.set('fechaCorte', fechaCorte.trim());
    }
    return this.http.get<AntiguedadSaldosResponse>(
      `${this.baseUrl}/cuentas-por-cobrar/antiguedad`,
      { params }
    );
  }

  marcarFacturasVencidas(
    fechaCorte?: string | null
  ): Observable<{ readonly facturasVencidasActualizadas: number }> {
    let params = new HttpParams();
    if (fechaCorte?.trim()) {
      params = params.set('fechaCorte', fechaCorte.trim());
    }
    return this.http.post<{ readonly facturasVencidasActualizadas: number }>(
      `${this.baseUrl}/cuentas-por-cobrar/marcar-vencidas`,
      {},
      { params }
    );
  }
}
