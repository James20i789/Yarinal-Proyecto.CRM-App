import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse } from '../models/api.models';
import {
  ActividadTimelineItem,
  CambioCicloVidaRequest,
  ConsentimientoItem,
  ConsentimientoRequest,
  ContactoFicha360,
  ContactoItem,
  ContactoRequest,
  DuplicadoCandidato,
  EmpresaFicha360,
  EmpresaItem,
  EmpresaRequest,
  EntidadPersonalizable,
  EtiquetaItem,
  EtiquetaRequest,
  FiltroRequest,
  FusionRegistroRequest,
  NotaTimelineRequest,
  PropiedadDefItem,
  PropiedadDefRequest,
  SegmentoItem,
  SegmentoRequest,
  TipoDocumentoIdentidad,
  VistaGuardadaItem,
  VistaGuardadaRequest,
} from '../models/crm.models';

@Injectable({ providedIn: 'root' })
export class CrmApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/crm`;

  // =========================================================================
  // 1. Contactos
  // =========================================================================
  buscarContactos(filtro: FiltroRequest): Observable<PageResponse<ContactoItem>> {
    return this.http.post<PageResponse<ContactoItem>>(
      `${this.baseUrl}/contactos/buscar`,
      filtro
    );
  }

  exportarContactosCsv(filtro: FiltroRequest): Observable<Blob> {
    return this.http.post(`${this.baseUrl}/contactos/exportar-csv`, filtro, {
      responseType: 'blob',
    });
  }

  detectarContactosDuplicados(criterios: {
    readonly email?: string;
    readonly telefono?: string;
    readonly tipoDoc?: TipoDocumentoIdentidad | null;
    readonly numDoc?: string;
    readonly excluirId?: number | null;
  }): Observable<readonly DuplicadoCandidato[]> {
    let params = new HttpParams();
    if (criterios.email?.trim()) {
      params = params.set('email', criterios.email.trim());
    }
    if (criterios.telefono?.trim()) {
      params = params.set('telefono', criterios.telefono.trim());
    }
    if (criterios.tipoDoc) {
      params = params.set('tipoDoc', criterios.tipoDoc);
    }
    if (criterios.numDoc?.trim()) {
      params = params.set('numDoc', criterios.numDoc.trim());
    }
    if (criterios.excluirId !== undefined && criterios.excluirId !== null) {
      params = params.set('excluirId', String(criterios.excluirId));
    }
    return this.http.get<readonly DuplicadoCandidato[]>(
      `${this.baseUrl}/contactos/duplicados`,
      { params }
    );
  }

  recalcularRfm(): Observable<{ readonly contactosActualizados: number }> {
    return this.http.post<{ readonly contactosActualizados: number }>(
      `${this.baseUrl}/contactos/recalcular-rfm`,
      {}
    );
  }

  obtenerContacto(id: number): Observable<ContactoItem> {
    return this.http.get<ContactoItem>(`${this.baseUrl}/contactos/${id}`);
  }

  obtenerFicha360Contacto(id: number): Observable<ContactoFicha360> {
    return this.http.get<ContactoFicha360>(`${this.baseUrl}/contactos/${id}/ficha-360`);
  }

  crearContacto(payload: ContactoRequest): Observable<ContactoItem> {
    return this.http.post<ContactoItem>(`${this.baseUrl}/contactos`, payload);
  }

  actualizarContacto(id: number, payload: ContactoRequest): Observable<ContactoItem> {
    return this.http.put<ContactoItem>(`${this.baseUrl}/contactos/${id}`, payload);
  }

  cambiarCicloVidaContacto(
    id: number,
    payload: CambioCicloVidaRequest
  ): Observable<ContactoItem> {
    return this.http.patch<ContactoItem>(
      `${this.baseUrl}/contactos/${id}/ciclo-vida`,
      payload
    );
  }

  archivarContacto(id: number): Observable<ContactoItem> {
    return this.http.post<ContactoItem>(`${this.baseUrl}/contactos/${id}/archivar`, {});
  }

  restaurarContacto(id: number): Observable<ContactoItem> {
    return this.http.post<ContactoItem>(`${this.baseUrl}/contactos/${id}/restaurar`, {});
  }

  anonimizarContacto(id: number): Observable<ContactoItem> {
    return this.http.post<ContactoItem>(`${this.baseUrl}/contactos/${id}/anonimizar`, {});
  }

  fusionarContacto(id: number, payload: FusionRegistroRequest): Observable<ContactoItem> {
    return this.http.post<ContactoItem>(`${this.baseUrl}/contactos/${id}/fusionar`, payload);
  }

  listarConsentimientosContacto(id: number): Observable<readonly ConsentimientoItem[]> {
    return this.http.get<readonly ConsentimientoItem[]>(
      `${this.baseUrl}/contactos/${id}/consentimientos`
    );
  }

  registrarConsentimientoContacto(
    id: number,
    payload: ConsentimientoRequest
  ): Observable<ConsentimientoItem> {
    return this.http.post<ConsentimientoItem>(
      `${this.baseUrl}/contactos/${id}/consentimientos`,
      payload
    );
  }

  listarLineaTiempoContacto(
    id: number,
    page = 0,
    size = 20
  ): Observable<PageResponse<ActividadTimelineItem>> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    return this.http.get<PageResponse<ActividadTimelineItem>>(
      `${this.baseUrl}/contactos/${id}/linea-tiempo`,
      { params }
    );
  }

  agregarNotaContacto(
    id: number,
    payload: NotaTimelineRequest
  ): Observable<ActividadTimelineItem> {
    return this.http.post<ActividadTimelineItem>(
      `${this.baseUrl}/contactos/${id}/notas`,
      payload
    );
  }

  // =========================================================================
  // 2. Empresas
  // =========================================================================
  buscarEmpresas(filtro: FiltroRequest): Observable<PageResponse<EmpresaItem>> {
    return this.http.post<PageResponse<EmpresaItem>>(
      `${this.baseUrl}/empresas/buscar`,
      filtro
    );
  }

  exportarEmpresasCsv(filtro: FiltroRequest): Observable<Blob> {
    return this.http.post(`${this.baseUrl}/empresas/exportar-csv`, filtro, {
      responseType: 'blob',
    });
  }

  detectarEmpresasDuplicadas(criterios: {
    readonly ruc?: string;
    readonly razonSocial?: string;
    readonly excluirId?: number | null;
  }): Observable<readonly DuplicadoCandidato[]> {
    let params = new HttpParams();
    if (criterios.ruc?.trim()) {
      params = params.set('ruc', criterios.ruc.trim());
    }
    if (criterios.razonSocial?.trim()) {
      params = params.set('razonSocial', criterios.razonSocial.trim());
    }
    if (criterios.excluirId !== undefined && criterios.excluirId !== null) {
      params = params.set('excluirId', String(criterios.excluirId));
    }
    return this.http.get<readonly DuplicadoCandidato[]>(
      `${this.baseUrl}/empresas/duplicados`,
      { params }
    );
  }

  obtenerEmpresa(id: number): Observable<EmpresaItem> {
    return this.http.get<EmpresaItem>(`${this.baseUrl}/empresas/${id}`);
  }

  obtenerFicha360Empresa(id: number): Observable<EmpresaFicha360> {
    return this.http.get<EmpresaFicha360>(`${this.baseUrl}/empresas/${id}/ficha-360`);
  }

  crearEmpresa(payload: EmpresaRequest): Observable<EmpresaItem> {
    return this.http.post<EmpresaItem>(`${this.baseUrl}/empresas`, payload);
  }

  actualizarEmpresa(id: number, payload: EmpresaRequest): Observable<EmpresaItem> {
    return this.http.put<EmpresaItem>(`${this.baseUrl}/empresas/${id}`, payload);
  }

  cambiarCicloVidaEmpresa(
    id: number,
    payload: CambioCicloVidaRequest
  ): Observable<EmpresaItem> {
    return this.http.patch<EmpresaItem>(
      `${this.baseUrl}/empresas/${id}/ciclo-vida`,
      payload
    );
  }

  archivarEmpresa(id: number): Observable<EmpresaItem> {
    return this.http.post<EmpresaItem>(`${this.baseUrl}/empresas/${id}/archivar`, {});
  }

  restaurarEmpresa(id: number): Observable<EmpresaItem> {
    return this.http.post<EmpresaItem>(`${this.baseUrl}/empresas/${id}/restaurar`, {});
  }

  fusionarEmpresa(id: number, payload: FusionRegistroRequest): Observable<EmpresaItem> {
    return this.http.post<EmpresaItem>(`${this.baseUrl}/empresas/${id}/fusionar`, payload);
  }

  listarLineaTiempoEmpresa(
    id: number,
    page = 0,
    size = 20
  ): Observable<PageResponse<ActividadTimelineItem>> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    return this.http.get<PageResponse<ActividadTimelineItem>>(
      `${this.baseUrl}/empresas/${id}/linea-tiempo`,
      { params }
    );
  }

  agregarNotaEmpresa(
    id: number,
    payload: NotaTimelineRequest
  ): Observable<ActividadTimelineItem> {
    return this.http.post<ActividadTimelineItem>(
      `${this.baseUrl}/empresas/${id}/notas`,
      payload
    );
  }

  // =========================================================================
  // 3. Etiquetas y Propiedades Personalizadas
  // =========================================================================
  listarEtiquetas(): Observable<readonly EtiquetaItem[]> {
    return this.http.get<readonly EtiquetaItem[]>(`${this.baseUrl}/etiquetas`);
  }

  crearEtiqueta(payload: EtiquetaRequest): Observable<EtiquetaItem> {
    return this.http.post<EtiquetaItem>(`${this.baseUrl}/etiquetas`, payload);
  }

  actualizarEtiqueta(id: number, payload: EtiquetaRequest): Observable<EtiquetaItem> {
    return this.http.put<EtiquetaItem>(`${this.baseUrl}/etiquetas/${id}`, payload);
  }

  eliminarEtiqueta(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/etiquetas/${id}`);
  }

  listarPropiedades(
    entidadTipo: EntidadPersonalizable,
    soloActivas = true
  ): Observable<readonly PropiedadDefItem[]> {
    const params = new HttpParams()
      .set('entidadTipo', entidadTipo)
      .set('soloActivas', String(soloActivas));
    return this.http.get<readonly PropiedadDefItem[]>(`${this.baseUrl}/propiedades`, {
      params,
    });
  }

  crearPropiedad(payload: PropiedadDefRequest): Observable<PropiedadDefItem> {
    return this.http.post<PropiedadDefItem>(`${this.baseUrl}/propiedades`, payload);
  }

  actualizarPropiedad(id: number, payload: PropiedadDefRequest): Observable<PropiedadDefItem> {
    return this.http.put<PropiedadDefItem>(`${this.baseUrl}/propiedades/${id}`, payload);
  }

  // =========================================================================
  // 4. Vistas Guardadas y Segmentos Dinamicos
  // =========================================================================
  listarVistasGuardadas(entidad: EntidadPersonalizable): Observable<readonly VistaGuardadaItem[]> {
    const params = new HttpParams().set('entidad', entidad);
    return this.http.get<readonly VistaGuardadaItem[]>(`${this.baseUrl}/vistas-guardadas`, {
      params,
    });
  }

  crearVistaGuardada(payload: VistaGuardadaRequest): Observable<VistaGuardadaItem> {
    return this.http.post<VistaGuardadaItem>(`${this.baseUrl}/vistas-guardadas`, payload);
  }

  actualizarVistaGuardada(
    id: number,
    payload: VistaGuardadaRequest
  ): Observable<VistaGuardadaItem> {
    return this.http.put<VistaGuardadaItem>(
      `${this.baseUrl}/vistas-guardadas/${id}`,
      payload
    );
  }

  eliminarVistaGuardada(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/vistas-guardadas/${id}`);
  }

  listarSegmentos(entidad?: EntidadPersonalizable): Observable<readonly SegmentoItem[]> {
    let params = new HttpParams();
    if (entidad) {
      params = params.set('entidad', entidad);
    }
    return this.http.get<readonly SegmentoItem[]>(`${this.baseUrl}/segmentos`, { params });
  }

  crearSegmento(payload: SegmentoRequest): Observable<SegmentoItem> {
    return this.http.post<SegmentoItem>(`${this.baseUrl}/segmentos`, payload);
  }

  actualizarSegmento(id: number, payload: SegmentoRequest): Observable<SegmentoItem> {
    return this.http.put<SegmentoItem>(`${this.baseUrl}/segmentos/${id}`, payload);
  }

  recalcularSegmento(id: number): Observable<SegmentoItem> {
    return this.http.post<SegmentoItem>(`${this.baseUrl}/segmentos/${id}/recalcular`, {});
  }

  listarContactosDeSegmento(
    id: number,
    page = 0,
    size = 20,
    sort?: string
  ): Observable<PageResponse<ContactoItem>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (sort?.trim()) {
      params = params.set('sort', sort.trim());
    }
    return this.http.get<PageResponse<ContactoItem>>(
      `${this.baseUrl}/segmentos/${id}/contactos`,
      { params }
    );
  }

  listarEmpresasDeSegmento(
    id: number,
    page = 0,
    size = 20,
    sort?: string
  ): Observable<PageResponse<EmpresaItem>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (sort?.trim()) {
      params = params.set('sort', sort.trim());
    }
    return this.http.get<PageResponse<EmpresaItem>>(
      `${this.baseUrl}/segmentos/${id}/empresas`,
      { params }
    );
  }

  eliminarSegmento(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/segmentos/${id}`);
  }
}
