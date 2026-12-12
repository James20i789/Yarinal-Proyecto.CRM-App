import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CotizacionItem,
  CotizacionRequest,
  EntregaVentaRequest,
  EntregaVentaResponse,
  EstadoCotizacion,
  PedidoItem,
  PedidoRequest,
} from '../models/compra-venta.models';

@Injectable({ providedIn: 'root' })
export class VentaApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/ventas`;

  listarCotizaciones(): Observable<readonly CotizacionItem[]> {
    return this.http.get<readonly CotizacionItem[]>(`${this.baseUrl}/cotizaciones`);
  }

  crearCotizacion(payload: CotizacionRequest): Observable<CotizacionItem> {
    return this.http.post<CotizacionItem>(`${this.baseUrl}/cotizaciones`, payload);
  }

  crearNuevaVersion(cotizacionId: number, payload: CotizacionRequest): Observable<CotizacionItem> {
    return this.http.post<CotizacionItem>(
      `${this.baseUrl}/cotizaciones/${cotizacionId}/nueva-version`,
      payload
    );
  }

  cambiarEstadoCotizacion(
    id: number,
    estado: EstadoCotizacion,
    motivo?: string
  ): Observable<CotizacionItem> {
    let params = new HttpParams().set('estado', estado);
    if (motivo?.trim()) {
      params = params.set('motivo', motivo.trim());
    }
    return this.http.patch<CotizacionItem>(
      `${this.baseUrl}/cotizaciones/${id}/estado`,
      {},
      { params }
    );
  }

  convertirAPedido(
    cotizacionId: number,
    almacenId: number,
    observaciones?: string | null
  ): Observable<PedidoItem> {
    return this.http.post<PedidoItem>(
      `${this.baseUrl}/cotizaciones/${cotizacionId}/convertir-pedido`,
      { almacenId, observaciones: observaciones?.trim() || null }
    );
  }

  listarPedidos(): Observable<readonly PedidoItem[]> {
    return this.http.get<readonly PedidoItem[]>(`${this.baseUrl}/pedidos`);
  }

  crearPedido(payload: PedidoRequest): Observable<PedidoItem> {
    return this.http.post<PedidoItem>(`${this.baseUrl}/pedidos`, payload);
  }

  confirmarPedido(id: number): Observable<PedidoItem> {
    return this.http.post<PedidoItem>(`${this.baseUrl}/pedidos/${id}/confirmar`, {});
  }

  registrarEntrega(
    pedidoId: number,
    payload: EntregaVentaRequest
  ): Observable<EntregaVentaResponse> {
    return this.http.post<EntregaVentaResponse>(
      `${this.baseUrl}/pedidos/${pedidoId}/entregar`,
      payload
    );
  }

  cancelarPedido(id: number, motivo?: string): Observable<PedidoItem> {
    let params = new HttpParams();
    if (motivo?.trim()) {
      params = params.set('motivo', motivo.trim());
    }
    return this.http.post<PedidoItem>(`${this.baseUrl}/pedidos/${id}/cancelar`, {}, { params });
  }
}
