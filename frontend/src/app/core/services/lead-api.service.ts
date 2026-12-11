import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse } from '../models/api.models';
import { DuplicadoCandidato, FusionRegistroRequest } from '../models/crm.models';
import {
  AsignacionLeadRequest,
  CambioEstadoLeadRequest,
  ConversionLeadRequest,
  ConversionLeadResponse,
  EstadoHistorialItem,
  FiltroLeadRequest,
  ImportacionCsvLeadRequest,
  ImportacionCsvLeadResponse,
  LeadItem,
  LeadPublicoRequest,
  LeadPublicoResponse,
  LeadRequest,
  ReglaScoringLeadItem,
  ReglaScoringLeadRequest,
} from '../models/lead.models';

@Injectable({ providedIn: 'root' })
export class LeadApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/leads`;
  private readonly publicUrl = `${environment.apiBaseUrl}/public/leads`;

  enviarFormularioPublico(payload: LeadPublicoRequest): Observable<LeadPublicoResponse> {
    return this.http.post<LeadPublicoResponse>(this.publicUrl, payload);
  }

  buscarLeads(filtro: FiltroLeadRequest): Observable<PageResponse<LeadItem>> {
    return this.http.post<PageResponse<LeadItem>>(`${this.baseUrl}/buscar`, filtro);
  }

  exportarCsv(filtro: FiltroLeadRequest): Observable<Blob> {
    return this.http.post(`${this.baseUrl}/exportar-csv`, filtro, { responseType: 'blob' });
  }

  obtenerLead(id: number): Observable<LeadItem> {
    return this.http.get<LeadItem>(`${this.baseUrl}/${id}`);
  }

  listarHistorialEstados(id: number): Observable<readonly EstadoHistorialItem[]> {
    return this.http.get<readonly EstadoHistorialItem[]>(`${this.baseUrl}/${id}/historial-estados`);
  }

  detectarDuplicados(criterios: {
    readonly email?: string;
    readonly telefono?: string;
    readonly excluirId?: number | null;
  }): Observable<readonly DuplicadoCandidato[]> {
    let params = new HttpParams();
    if (criterios.email?.trim()) {
      params = params.set('email', criterios.email.trim());
    }
    if (criterios.telefono?.trim()) {
      params = params.set('telefono', criterios.telefono.trim());
    }
    if (criterios.excluirId !== undefined && criterios.excluirId !== null) {
      params = params.set('excluirId', String(criterios.excluirId));
    }
    return this.http.get<readonly DuplicadoCandidato[]>(`${this.baseUrl}/duplicados`, { params });
  }

  crearLead(payload: LeadRequest): Observable<LeadItem> {
    return this.http.post<LeadItem>(this.baseUrl, payload);
  }

  actualizarLead(id: number, payload: LeadRequest): Observable<LeadItem> {
    return this.http.put<LeadItem>(`${this.baseUrl}/${id}`, payload);
  }

  cambiarEstado(id: number, payload: CambioEstadoLeadRequest): Observable<LeadItem> {
    return this.http.patch<LeadItem>(`${this.baseUrl}/${id}/estado`, payload);
  }

  asignarManual(id: number, payload: AsignacionLeadRequest): Observable<LeadItem> {
    return this.http.patch<LeadItem>(`${this.baseUrl}/${id}/asignar`, payload);
  }

  asignarRoundRobin(id: number, equipoId?: number | null): Observable<LeadItem> {
    let params = new HttpParams();
    if (equipoId !== undefined && equipoId !== null) {
      params = params.set('equipoId', String(equipoId));
    }
    return this.http.post<LeadItem>(`${this.baseUrl}/${id}/asignar-round-robin`, {}, { params });
  }

  fusionarLead(id: number, payload: FusionRegistroRequest): Observable<LeadItem> {
    return this.http.post<LeadItem>(`${this.baseUrl}/${id}/fusionar`, payload);
  }

  convertirLead(id: number, payload: ConversionLeadRequest): Observable<ConversionLeadResponse> {
    return this.http.post<ConversionLeadResponse>(`${this.baseUrl}/${id}/convertir`, payload);
  }

  archivarLead(id: number): Observable<LeadItem> {
    return this.http.post<LeadItem>(`${this.baseUrl}/${id}/archivar`, {});
  }

  restaurarLead(id: number): Observable<LeadItem> {
    return this.http.post<LeadItem>(`${this.baseUrl}/${id}/restaurar`, {});
  }

  vistaPreviaCsv(payload: ImportacionCsvLeadRequest): Observable<ImportacionCsvLeadResponse> {
    return this.http.post<ImportacionCsvLeadResponse>(
      `${this.baseUrl}/importar/vista-previa`,
      payload
    );
  }

  ejecutarImportacionCsv(
    payload: ImportacionCsvLeadRequest
  ): Observable<ImportacionCsvLeadResponse> {
    return this.http.post<ImportacionCsvLeadResponse>(`${this.baseUrl}/importar`, payload);
  }

  listarReglasScoring(): Observable<readonly ReglaScoringLeadItem[]> {
    return this.http.get<readonly ReglaScoringLeadItem[]>(`${this.baseUrl}/reglas-scoring`);
  }

  crearReglaScoring(payload: ReglaScoringLeadRequest): Observable<ReglaScoringLeadItem> {
    return this.http.post<ReglaScoringLeadItem>(`${this.baseUrl}/reglas-scoring`, payload);
  }

  actualizarReglaScoring(
    id: number,
    payload: ReglaScoringLeadRequest
  ): Observable<ReglaScoringLeadItem> {
    return this.http.put<ReglaScoringLeadItem>(`${this.baseUrl}/reglas-scoring/${id}`, payload);
  }

  eliminarReglaScoring(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/reglas-scoring/${id}`);
  }

  recalcularScoring(): Observable<{ readonly leadsActualizados: number }> {
    return this.http.post<{ readonly leadsActualizados: number }>(
      `${this.baseUrl}/recalcular-scoring`,
      {}
    );
  }
}
