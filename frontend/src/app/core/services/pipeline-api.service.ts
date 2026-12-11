import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse } from '../models/api.models';
import { EstadoHistorialItem } from '../models/lead.models';
import {
  CerrarOportunidadRequest,
  FiltroOportunidadRequest,
  ForecastPipelineResponse,
  MotivoCierreItem,
  MoverEtapaRequest,
  OportunidadEtapaHistorialItem,
  OportunidadItem,
  OportunidadRequest,
  PipelineItem,
  ReabrirOportunidadRequest,
  TableroKanbanResponse,
  TipoMotivoCierre,
} from '../models/pipeline-tarea.models';

@Injectable({ providedIn: 'root' })
export class PipelineApiService {
  private readonly http = inject(HttpClient);
  private readonly pipelinesUrl = `${environment.apiBaseUrl}/pipelines`;
  private readonly oportunidadesUrl = `${environment.apiBaseUrl}/oportunidades`;

  listarPipelines(): Observable<readonly PipelineItem[]> {
    return this.http.get<readonly PipelineItem[]>(this.pipelinesUrl);
  }

  listarMotivosCierre(tipo?: TipoMotivoCierre): Observable<readonly MotivoCierreItem[]> {
    let params = new HttpParams();
    if (tipo) {
      params = params.set('tipo', tipo);
    }
    return this.http.get<readonly MotivoCierreItem[]>(`${this.pipelinesUrl}/motivos-cierre`, { params });
  }

  obtenerKanban(pipelineId?: number | null): Observable<TableroKanbanResponse> {
    let params = new HttpParams();
    if (pipelineId !== undefined && pipelineId !== null) {
      params = params.set('pipelineId', String(pipelineId));
    }
    return this.http.get<TableroKanbanResponse>(`${this.oportunidadesUrl}/kanban`, { params });
  }

  obtenerForecast(pipelineId?: number | null): Observable<ForecastPipelineResponse> {
    let params = new HttpParams();
    if (pipelineId !== undefined && pipelineId !== null) {
      params = params.set('pipelineId', String(pipelineId));
    }
    return this.http.get<ForecastPipelineResponse>(`${this.oportunidadesUrl}/forecast`, { params });
  }

  buscarOportunidades(filtro: FiltroOportunidadRequest): Observable<PageResponse<OportunidadItem>> {
    return this.http.post<PageResponse<OportunidadItem>>(`${this.oportunidadesUrl}/buscar`, filtro);
  }

  crearOportunidad(payload: OportunidadRequest): Observable<OportunidadItem> {
    return this.http.post<OportunidadItem>(this.oportunidadesUrl, payload);
  }

  actualizarOportunidad(id: number, payload: OportunidadRequest): Observable<OportunidadItem> {
    return this.http.put<OportunidadItem>(`${this.oportunidadesUrl}/${id}`, payload);
  }

  moverEtapa(id: number, payload: MoverEtapaRequest): Observable<OportunidadItem> {
    return this.http.patch<OportunidadItem>(`${this.oportunidadesUrl}/${id}/mover-etapa`, payload);
  }

  cerrarOportunidad(id: number, payload: CerrarOportunidadRequest): Observable<OportunidadItem> {
    return this.http.post<OportunidadItem>(`${this.oportunidadesUrl}/${id}/cerrar`, payload);
  }

  reabrirOportunidad(id: number, payload: ReabrirOportunidadRequest): Observable<OportunidadItem> {
    return this.http.post<OportunidadItem>(`${this.oportunidadesUrl}/${id}/reabrir`, payload);
  }

  archivarOportunidad(id: number): Observable<OportunidadItem> {
    return this.http.post<OportunidadItem>(`${this.oportunidadesUrl}/${id}/archivar`, {});
  }

  listarHistorialEtapas(id: number): Observable<readonly OportunidadEtapaHistorialItem[]> {
    return this.http.get<readonly OportunidadEtapaHistorialItem[]>(
      `${this.oportunidadesUrl}/${id}/historial-etapas`
    );
  }

  listarHistorialEstados(id: number): Observable<readonly EstadoHistorialItem[]> {
    return this.http.get<readonly EstadoHistorialItem[]>(
      `${this.oportunidadesUrl}/${id}/historial-estados`
    );
  }

  exportarCsv(filtro: FiltroOportunidadRequest): Observable<Blob> {
    return this.http.post(`${this.oportunidadesUrl}/exportar-csv`, filtro, { responseType: 'blob' });
  }
}
