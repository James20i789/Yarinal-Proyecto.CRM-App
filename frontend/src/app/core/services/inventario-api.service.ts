import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse } from '../models/api.models';
import {
  AlertaReabastecimientoItem,
  AlmacenItem,
  ConciliacionKardexResponse,
  ConteoFisicoItem,
  ConteoFisicoRequest,
  ExistenciaItem,
  MovimientoStockItem,
  MovimientoStockRequest,
  ReglaReabastecimientoRequest,
  UbicacionItem,
} from '../models/catalogo-inventario.models';

@Injectable({ providedIn: 'root' })
export class InventarioApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/inventario`;

  listarAlmacenes(): Observable<readonly AlmacenItem[]> {
    return this.http.get<readonly AlmacenItem[]>(`${this.baseUrl}/almacenes`);
  }

  listarUbicaciones(almacenId?: number | null): Observable<readonly UbicacionItem[]> {
    let params = new HttpParams();
    if (almacenId !== undefined && almacenId !== null) {
      params = params.set('almacenId', String(almacenId));
    }
    return this.http.get<readonly UbicacionItem[]>(`${this.baseUrl}/ubicaciones`, { params });
  }

  listarExistencias(
    almacenId?: number | null,
    varianteId?: number | null
  ): Observable<readonly ExistenciaItem[]> {
    let params = new HttpParams();
    if (almacenId !== undefined && almacenId !== null) {
      params = params.set('almacenId', String(almacenId));
    }
    if (varianteId !== undefined && varianteId !== null) {
      params = params.set('varianteId', String(varianteId));
    }
    return this.http.get<readonly ExistenciaItem[]>(`${this.baseUrl}/existencias`, { params });
  }

  registrarMovimiento(payload: MovimientoStockRequest): Observable<MovimientoStockItem> {
    return this.http.post<MovimientoStockItem>(`${this.baseUrl}/movimientos`, payload);
  }

  consultarKardex(
    varianteId: number | null,
    page = 0,
    size = 20
  ): Observable<PageResponse<MovimientoStockItem>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (varianteId !== null) {
      params = params.set('varianteId', String(varianteId));
    }
    return this.http.get<PageResponse<MovimientoStockItem>>(`${this.baseUrl}/kardex`, { params });
  }

  conciliarKardex(varianteId: number): Observable<ConciliacionKardexResponse> {
    return this.http.get<ConciliacionKardexResponse>(`${this.baseUrl}/conciliacion/${varianteId}`);
  }

  listarReabastecimiento(soloBajoStock = false): Observable<readonly AlertaReabastecimientoItem[]> {
    const params = new HttpParams().set('soloBajoStock', String(soloBajoStock));
    return this.http.get<readonly AlertaReabastecimientoItem[]>(
      `${this.baseUrl}/reabastecimiento`,
      { params }
    );
  }

  crearReglaReabastecimiento(
    payload: ReglaReabastecimientoRequest
  ): Observable<AlertaReabastecimientoItem> {
    return this.http.post<AlertaReabastecimientoItem>(`${this.baseUrl}/reabastecimiento`, payload);
  }

  listarConteos(): Observable<readonly ConteoFisicoItem[]> {
    return this.http.get<readonly ConteoFisicoItem[]>(`${this.baseUrl}/conteos`);
  }

  crearConteo(payload: ConteoFisicoRequest): Observable<ConteoFisicoItem> {
    return this.http.post<ConteoFisicoItem>(`${this.baseUrl}/conteos`, payload);
  }

  aprobarConteo(conteoId: number): Observable<ConteoFisicoItem> {
    return this.http.post<ConteoFisicoItem>(`${this.baseUrl}/conteos/${conteoId}/aprobar`, {});
  }
}
