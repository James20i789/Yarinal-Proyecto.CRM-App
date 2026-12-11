import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse } from '../models/api.models';
import {
  CategoriaItem,
  CategoriaRequest,
  FiltroProductoRequest,
  ListaPrecioItem,
  ListaPrecioItemEntry,
  ListaPrecioItemRequest,
  ListaPrecioRequest,
  PrecioResueltoResponse,
  ProductoItem,
  ProductoRequest,
  VarianteItem,
  VarianteRequest,
} from '../models/catalogo-inventario.models';

@Injectable({ providedIn: 'root' })
export class CatalogoApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiBaseUrl}/catalogo`;

  listarCategorias(): Observable<readonly CategoriaItem[]> {
    return this.http.get<readonly CategoriaItem[]>(`${this.baseUrl}/categorias`);
  }

  crearCategoria(payload: CategoriaRequest): Observable<CategoriaItem> {
    return this.http.post<CategoriaItem>(`${this.baseUrl}/categorias`, payload);
  }

  buscarProductos(filtro: FiltroProductoRequest): Observable<PageResponse<ProductoItem>> {
    return this.http.post<PageResponse<ProductoItem>>(`${this.baseUrl}/productos/buscar`, filtro);
  }

  crearProducto(payload: ProductoRequest): Observable<ProductoItem> {
    return this.http.post<ProductoItem>(`${this.baseUrl}/productos`, payload);
  }

  agregarVariante(productoId: number, payload: VarianteRequest): Observable<VarianteItem> {
    return this.http.post<VarianteItem>(`${this.baseUrl}/productos/${productoId}/variantes`, payload);
  }

  listarListasPrecios(): Observable<readonly ListaPrecioItem[]> {
    return this.http.get<readonly ListaPrecioItem[]>(`${this.baseUrl}/listas-precios`);
  }

  crearListaPrecio(payload: ListaPrecioRequest): Observable<ListaPrecioItem> {
    return this.http.post<ListaPrecioItem>(`${this.baseUrl}/listas-precios`, payload);
  }

  agregarItemLista(
    listaPrecioId: number,
    payload: ListaPrecioItemRequest
  ): Observable<ListaPrecioItemEntry> {
    return this.http.post<ListaPrecioItemEntry>(
      `${this.baseUrl}/listas-precios/${listaPrecioId}/items`,
      payload
    );
  }

  resolverPrecio(
    varianteId: number,
    listaPrecioId: number | null,
    cantidad: number
  ): Observable<PrecioResueltoResponse> {
    let params = new HttpParams()
      .set('varianteId', String(varianteId))
      .set('cantidad', String(cantidad));
    if (listaPrecioId !== null) {
      params = params.set('listaPrecioId', String(listaPrecioId));
    }
    return this.http.get<PrecioResueltoResponse>(`${this.baseUrl}/precio-resuelto`, { params });
  }
}
