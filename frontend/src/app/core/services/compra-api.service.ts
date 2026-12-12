import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { MovimientoStockItem } from '../models/catalogo-inventario.models';
import {
  DevolucionProveedorRequest,
  OrdenCompraItem,
  OrdenCompraRequest,
  ProveedorItem,
  ProveedorRequest,
  RecepcionCompraRequest,
  RecepcionCompraResponse,
} from '../models/compra-venta.models';

@Injectable({ providedIn: 'root' })
export class CompraApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/compras`;

  listarProveedores(): Observable<readonly ProveedorItem[]> {
    return this.http.get<readonly ProveedorItem[]>(`${this.baseUrl}/proveedores`);
  }

  crearProveedor(payload: ProveedorRequest): Observable<ProveedorItem> {
    return this.http.post<ProveedorItem>(`${this.baseUrl}/proveedores`, payload);
  }

  actualizarProveedor(id: number, payload: ProveedorRequest): Observable<ProveedorItem> {
    return this.http.put<ProveedorItem>(`${this.baseUrl}/proveedores/${id}`, payload);
  }

  listarOrdenes(): Observable<readonly OrdenCompraItem[]> {
    return this.http.get<readonly OrdenCompraItem[]>(`${this.baseUrl}/ordenes`);
  }

  crearOrden(payload: OrdenCompraRequest): Observable<OrdenCompraItem> {
    return this.http.post<OrdenCompraItem>(`${this.baseUrl}/ordenes`, payload);
  }

  confirmarOrden(id: number): Observable<OrdenCompraItem> {
    return this.http.post<OrdenCompraItem>(`${this.baseUrl}/ordenes/${id}/confirmar`, {});
  }

  cancelarOrden(id: number, motivo?: string): Observable<OrdenCompraItem> {
    let params = new HttpParams();
    if (motivo?.trim()) {
      params = params.set('motivo', motivo.trim());
    }
    return this.http.post<OrdenCompraItem>(`${this.baseUrl}/ordenes/${id}/cancelar`, {}, { params });
  }

  recibirMercaderia(
    ordenId: number,
    payload: RecepcionCompraRequest
  ): Observable<RecepcionCompraResponse> {
    return this.http.post<RecepcionCompraResponse>(
      `${this.baseUrl}/ordenes/${ordenId}/recibir`,
      payload
    );
  }

  devolverProveedor(
    ordenId: number,
    payload: DevolucionProveedorRequest
  ): Observable<MovimientoStockItem> {
    return this.http.post<MovimientoStockItem>(
      `${this.baseUrl}/ordenes/${ordenId}/devolver`,
      payload
    );
  }
}
