import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse } from '../models/api.models';
import {
  EstadoTarea,
  FiltroTareaRequest,
  MisTareasHoyResponse,
  TareaItem,
  TareaRequest,
} from '../models/pipeline-tarea.models';

@Injectable({ providedIn: 'root' })
export class TareaApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/tareas`;

  buscarTareas(filtro: FiltroTareaRequest): Observable<PageResponse<TareaItem>> {
    return this.http.post<PageResponse<TareaItem>>(`${this.baseUrl}/buscar`, filtro);
  }

  obtenerMisTareasHoy(responsableId?: number | null): Observable<MisTareasHoyResponse> {
    let params = new HttpParams();
    if (responsableId !== undefined && responsableId !== null) {
      params = params.set('responsableId', String(responsableId));
    }
    return this.http.get<MisTareasHoyResponse>(`${this.baseUrl}/mis-tareas-hoy`, { params });
  }

  crearTarea(payload: TareaRequest): Observable<TareaItem> {
    return this.http.post<TareaItem>(this.baseUrl, payload);
  }

  actualizarTarea(id: number, payload: TareaRequest): Observable<TareaItem> {
    return this.http.put<TareaItem>(`${this.baseUrl}/${id}`, payload);
  }

  completarTarea(id: number, resultado?: string | null): Observable<TareaItem> {
    return this.http.patch<TareaItem>(`${this.baseUrl}/${id}/completar`, {
      resultado: resultado?.trim() || null,
    });
  }

  cambiarEstado(id: number, estado: EstadoTarea, resultado?: string | null): Observable<TareaItem> {
    return this.http.patch<TareaItem>(`${this.baseUrl}/${id}/estado`, {
      estado,
      resultado: resultado?.trim() || null,
    });
  }

  archivarTarea(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
