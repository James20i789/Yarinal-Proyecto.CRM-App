import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CambioEstadoTicketRequest,
  EstadoTicket,
  TicketItem,
  TicketRequest,
} from '../models/facturacion-postventa.models';

@Injectable({ providedIn: 'root' })
export class PostventaApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/tickets`;

  listarTickets(estado?: EstadoTicket | null): Observable<readonly TicketItem[]> {
    let params = new HttpParams();
    if (estado) {
      params = params.set('estado', estado);
    }
    return this.http.get<readonly TicketItem[]>(this.baseUrl, { params });
  }

  obtenerTicket(id: number): Observable<TicketItem> {
    return this.http.get<TicketItem>(`${this.baseUrl}/${id}`);
  }

  crearTicket(payload: TicketRequest): Observable<TicketItem> {
    return this.http.post<TicketItem>(this.baseUrl, payload);
  }

  actualizarTicket(id: number, payload: TicketRequest): Observable<TicketItem> {
    return this.http.put<TicketItem>(`${this.baseUrl}/${id}`, payload);
  }

  cambiarEstado(id: number, payload: CambioEstadoTicketRequest): Observable<TicketItem> {
    return this.http.patch<TicketItem>(`${this.baseUrl}/${id}/estado`, payload);
  }
}
