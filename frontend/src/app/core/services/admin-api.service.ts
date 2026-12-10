import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  ActualizarMiembrosEquipoRequest,
  ActualizarPermisosRolRequest,
  AuditoriaItem,
  CambioPasswordAdminRequest,
  ConfiguracionEmpresa,
  ConfiguracionEmpresaRequest,
  EquipoItem,
  EquipoRequest,
  ImpuestoItem,
  ImpuestoRequest,
  ParametroSistemaItem,
  PermisoItem,
  RolItem,
  SerieDocumentoItem,
  SerieDocumentoRequest,
  TipoDocumentoSerie,
  UsuarioActualizarRequest,
  UsuarioAdmin,
  UsuarioCrearRequest,
} from '../models/admin.models';
import { PageResponse } from '../models/api.models';

export interface FiltroUsuariosParams {
  readonly q?: string;
  readonly activo?: boolean | null;
  readonly rol?: string;
  readonly page?: number;
  readonly size?: number;
  readonly sort?: string;
}

export interface FiltroEquiposParams {
  readonly q?: string;
  readonly activo?: boolean | null;
  readonly page?: number;
  readonly size?: number;
  readonly sort?: string;
}

export interface FiltroAuditoriaParams {
  readonly entidad?: string;
  readonly accion?: string;
  readonly q?: string;
  readonly page?: number;
  readonly size?: number;
}

@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/admin`;

  listarUsuarios(filtros: FiltroUsuariosParams = {}): Observable<PageResponse<UsuarioAdmin>> {
    let params = new HttpParams()
      .set('page', String(filtros.page ?? 0))
      .set('size', String(filtros.size ?? 10));
    if (filtros.q?.trim()) {
      params = params.set('q', filtros.q.trim());
    }
    if (filtros.activo !== undefined && filtros.activo !== null) {
      params = params.set('activo', String(filtros.activo));
    }
    if (filtros.rol?.trim()) {
      params = params.set('rol', filtros.rol.trim());
    }
    if (filtros.sort?.trim()) {
      params = params.set('sort', filtros.sort.trim());
    }
    return this.http.get<PageResponse<UsuarioAdmin>>(`${this.baseUrl}/usuarios`, { params });
  }

  obtenerUsuario(id: number): Observable<UsuarioAdmin> {
    return this.http.get<UsuarioAdmin>(`${this.baseUrl}/usuarios/${id}`);
  }

  crearUsuario(payload: UsuarioCrearRequest): Observable<UsuarioAdmin> {
    return this.http.post<UsuarioAdmin>(`${this.baseUrl}/usuarios`, payload);
  }

  actualizarUsuario(id: number, payload: UsuarioActualizarRequest): Observable<UsuarioAdmin> {
    return this.http.put<UsuarioAdmin>(`${this.baseUrl}/usuarios/${id}`, payload);
  }

  cambiarPasswordUsuario(id: number, payload: CambioPasswordAdminRequest): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/usuarios/${id}/password`, payload);
  }

  desbloquearUsuario(id: number): Observable<UsuarioAdmin> {
    return this.http.post<UsuarioAdmin>(`${this.baseUrl}/usuarios/${id}/desbloquear`, {});
  }

  listarRoles(): Observable<readonly RolItem[]> {
    return this.http.get<readonly RolItem[]>(`${this.baseUrl}/roles`);
  }

  actualizarPermisosRol(id: number, payload: ActualizarPermisosRolRequest): Observable<RolItem> {
    return this.http.put<RolItem>(`${this.baseUrl}/roles/${id}/permisos`, payload);
  }

  listarPermisos(): Observable<readonly PermisoItem[]> {
    return this.http.get<readonly PermisoItem[]>(`${this.baseUrl}/permisos`);
  }

  listarEquipos(filtros: FiltroEquiposParams = {}): Observable<PageResponse<EquipoItem>> {
    let params = new HttpParams()
      .set('page', String(filtros.page ?? 0))
      .set('size', String(filtros.size ?? 10));
    if (filtros.q?.trim()) {
      params = params.set('q', filtros.q.trim());
    }
    if (filtros.activo !== undefined && filtros.activo !== null) {
      params = params.set('activo', String(filtros.activo));
    }
    if (filtros.sort?.trim()) {
      params = params.set('sort', filtros.sort.trim());
    }
    return this.http.get<PageResponse<EquipoItem>>(`${this.baseUrl}/equipos`, { params });
  }

  crearEquipo(payload: EquipoRequest): Observable<EquipoItem> {
    return this.http.post<EquipoItem>(`${this.baseUrl}/equipos`, payload);
  }

  actualizarEquipo(id: number, payload: EquipoRequest): Observable<EquipoItem> {
    return this.http.put<EquipoItem>(`${this.baseUrl}/equipos/${id}`, payload);
  }

  actualizarMiembrosEquipo(
    id: number,
    payload: ActualizarMiembrosEquipoRequest
  ): Observable<EquipoItem> {
    return this.http.put<EquipoItem>(`${this.baseUrl}/equipos/${id}/miembros`, payload);
  }

  obtenerConfiguracionEmpresa(): Observable<ConfiguracionEmpresa> {
    return this.http.get<ConfiguracionEmpresa>(`${this.baseUrl}/configuracion-empresa`);
  }

  actualizarConfiguracionEmpresa(
    payload: ConfiguracionEmpresaRequest
  ): Observable<ConfiguracionEmpresa> {
    return this.http.put<ConfiguracionEmpresa>(`${this.baseUrl}/configuracion-empresa`, payload);
  }

  listarImpuestos(activo?: boolean, page = 0, size = 50): Observable<PageResponse<ImpuestoItem>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (activo !== undefined) {
      params = params.set('activo', String(activo));
    }
    return this.http.get<PageResponse<ImpuestoItem>>(`${this.baseUrl}/impuestos`, { params });
  }

  crearImpuesto(payload: ImpuestoRequest): Observable<ImpuestoItem> {
    return this.http.post<ImpuestoItem>(`${this.baseUrl}/impuestos`, payload);
  }

  actualizarImpuesto(id: number, payload: ImpuestoRequest): Observable<ImpuestoItem> {
    return this.http.put<ImpuestoItem>(`${this.baseUrl}/impuestos/${id}`, payload);
  }

  listarSeries(
    tipoDocumento?: TipoDocumentoSerie,
    page = 0,
    size = 50
  ): Observable<PageResponse<SerieDocumentoItem>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (tipoDocumento) {
      params = params.set('tipoDocumento', tipoDocumento);
    }
    return this.http.get<PageResponse<SerieDocumentoItem>>(`${this.baseUrl}/series`, { params });
  }

  crearSerie(payload: SerieDocumentoRequest): Observable<SerieDocumentoItem> {
    return this.http.post<SerieDocumentoItem>(`${this.baseUrl}/series`, payload);
  }

  actualizarSerie(id: number, payload: SerieDocumentoRequest): Observable<SerieDocumentoItem> {
    return this.http.put<SerieDocumentoItem>(`${this.baseUrl}/series/${id}`, payload);
  }

  listarParametros(page = 0, size = 50): Observable<PageResponse<ParametroSistemaItem>> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    return this.http.get<PageResponse<ParametroSistemaItem>>(`${this.baseUrl}/parametros`, {
      params,
    });
  }

  buscarAuditoria(filtros: FiltroAuditoriaParams = {}): Observable<PageResponse<AuditoriaItem>> {
    let params = new HttpParams()
      .set('page', String(filtros.page ?? 0))
      .set('size', String(filtros.size ?? 15));
    if (filtros.entidad?.trim()) {
      params = params.set('entidad', filtros.entidad.trim());
    }
    if (filtros.accion?.trim()) {
      params = params.set('accion', filtros.accion.trim());
    }
    if (filtros.q?.trim()) {
      params = params.set('q', filtros.q.trim());
    }
    return this.http.get<PageResponse<AuditoriaItem>>(`${this.baseUrl}/auditoria`, { params });
  }
}
