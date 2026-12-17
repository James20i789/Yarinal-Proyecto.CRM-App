import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  EnvioCorreoLogItem,
  PlantillaCorreoItem,
  PlantillaCorreoRequest,
  ReglaAutomatizacionItem,
  ReglaAutomatizacionRequest,
  ReglaEjecucionItem,
  ResumenCicloAutomatizacion,
} from '../models/automatizacion-reporte.models';

@Injectable({ providedIn: 'root' })
export class AutomatizacionApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/automatizacion`;

  listarPlantillas(): Observable<readonly PlantillaCorreoItem[]> {
    return this.http.get<readonly PlantillaCorreoItem[]>(`${this.baseUrl}/plantillas`);
  }

  crearPlantilla(payload: PlantillaCorreoRequest): Observable<PlantillaCorreoItem> {
    return this.http.post<PlantillaCorreoItem>(`${this.baseUrl}/plantillas`, payload);
  }

  actualizarPlantilla(id: number, payload: PlantillaCorreoRequest): Observable<PlantillaCorreoItem> {
    return this.http.put<PlantillaCorreoItem>(`${this.baseUrl}/plantillas/${id}`, payload);
  }

  listarReglas(): Observable<readonly ReglaAutomatizacionItem[]> {
    return this.http.get<readonly ReglaAutomatizacionItem[]>(`${this.baseUrl}/reglas`);
  }

  crearRegla(payload: ReglaAutomatizacionRequest): Observable<ReglaAutomatizacionItem> {
    return this.http.post<ReglaAutomatizacionItem>(`${this.baseUrl}/reglas`, payload);
  }

  actualizarRegla(
    id: number,
    payload: ReglaAutomatizacionRequest
  ): Observable<ReglaAutomatizacionItem> {
    return this.http.put<ReglaAutomatizacionItem>(`${this.baseUrl}/reglas/${id}`, payload);
  }

  cambiarEstadoRegla(id: number, activo: boolean): Observable<ReglaAutomatizacionItem> {
    const params = new HttpParams().set('activo', String(activo));
    return this.http.patch<ReglaAutomatizacionItem>(
      `${this.baseUrl}/reglas/${id}/estado`,
      {},
      { params }
    );
  }

  eliminarRegla(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/reglas/${id}`);
  }

  ejecutarCicloManual(): Observable<ResumenCicloAutomatizacion> {
    return this.http.post<ResumenCicloAutomatizacion>(`${this.baseUrl}/ejecutar-ciclo`, {});
  }

  listarEjecuciones(reglaId?: number | null): Observable<readonly ReglaEjecucionItem[]> {
    let params = new HttpParams();
    if (reglaId !== undefined && reglaId !== null && reglaId > 0) {
      params = params.set('reglaId', String(reglaId));
    }
    return this.http.get<readonly ReglaEjecucionItem[]>(`${this.baseUrl}/ejecuciones`, { params });
  }

  listarCorreosLog(): Observable<readonly EnvioCorreoLogItem[]> {
    return this.http.get<readonly EnvioCorreoLogItem[]>(`${this.baseUrl}/correos-log`);
  }
}
