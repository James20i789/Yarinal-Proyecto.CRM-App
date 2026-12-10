import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, map, of, shareReplay, tap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  LoginRequest,
  MotivoAccesoDenegado,
  RefreshTokenRequest,
  TokenResponse,
  UsuarioActual,
} from '../models/auth.models';

interface SesionPersistida {
  readonly accessToken: string;
  readonly refreshToken: string;
  readonly expiresAt: string;
  readonly usuario: UsuarioActual;
}

const CLAVE_SESION_STORAGE = 'yarinal_crm_sesion_v1';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly baseUrl = `${environment.apiBaseUrl}/auth`;

  private readonly accessTokenSig = signal<string | null>(null);
  private readonly refreshTokenSig = signal<string | null>(null);
  private readonly expiresAtSig = signal<string | null>(null);
  private readonly usuarioSig = signal<UsuarioActual | null>(null);
  private readonly accesoDenegadoSig = signal<MotivoAccesoDenegado | null>(null);

  private refreshEnVuelo$: Observable<TokenResponse> | null = null;

  readonly usuarioActual = this.usuarioSig.asReadonly();
  readonly ultimoAccesoDenegado = this.accesoDenegadoSig.asReadonly();
  readonly estaAutenticado = computed<boolean>(
    () => this.accessTokenSig() !== null && this.usuarioSig() !== null
  );
  readonly roles = computed<readonly string[]>(() => this.usuarioSig()?.roles ?? []);
  readonly permisos = computed<readonly string[]>(() => this.usuarioSig()?.permisos ?? []);

  constructor() {
    this.restaurarSesionDesdeStorage();
  }

  obtenerAccessToken(): string | null {
    return this.accessTokenSig();
  }

  obtenerRefreshToken(): string | null {
    return this.refreshTokenSig();
  }

  tokenPorExpirar(): boolean {
    const expiresAt = this.expiresAtSig();
    if (!expiresAt) {
      return true;
    }
    const milisRestantes = Date.parse(expiresAt) - Date.now();
    return Number.isNaN(milisRestantes) || milisRestantes <= 10_000;
  }

  login(credenciales: LoginRequest): Observable<UsuarioActual> {
    return this.http
      .post<TokenResponse>(`${this.baseUrl}/login`, credenciales, { withCredentials: true })
      .pipe(
        tap((respuesta) => {
          this.accesoDenegadoSig.set(null);
          this.aplicarSesion(respuesta);
        }),
        map((respuesta) => respuesta.usuario)
      );
  }

  refresh(): Observable<TokenResponse> {
    if (this.refreshEnVuelo$) {
      return this.refreshEnVuelo$;
    }

    const tokenActual = this.refreshTokenSig();
    const cuerpo: RefreshTokenRequest = tokenActual ? { refreshToken: tokenActual } : {};

    this.refreshEnVuelo$ = this.http
      .post<TokenResponse>(`${this.baseUrl}/refresh`, cuerpo, { withCredentials: true })
      .pipe(
        tap((respuesta) => this.aplicarSesion(respuesta)),
        catchError((err: unknown) => {
          this.limpiarSesionLocal();
          return throwError(() => err);
        }),
        finalize(() => {
          this.refreshEnVuelo$ = null;
        }),
        shareReplay(1)
      );

    return this.refreshEnVuelo$;
  }

  cargarPerfilActual(): Observable<UsuarioActual> {
    return this.http.get<UsuarioActual>(`${this.baseUrl}/me`).pipe(
      tap((perfil) => {
        this.usuarioSig.set(perfil);
        this.guardarEnStorage();
      })
    );
  }

  asegurarSesionActiva(): Observable<boolean> {
    if (this.estaAutenticado() && !this.tokenPorExpirar()) {
      return of(true);
    }
    if (this.refreshTokenSig()) {
      return this.refresh().pipe(
        map(() => true),
        catchError(() => of(false))
      );
    }
    return of(false);
  }

  logout(redirigirLogin = true, returnUrl?: string): void {
    const refreshActual = this.refreshTokenSig();
    this.limpiarSesionLocal();

    if (refreshActual) {
      const cuerpo: RefreshTokenRequest = { refreshToken: refreshActual };
      this.http
        .post<void>(`${this.baseUrl}/logout`, cuerpo, { withCredentials: true })
        .pipe(catchError(() => of(undefined)))
        .subscribe();
    }

    if (redirigirLogin) {
      const extras =
        returnUrl && this.esRutaInternaSegura(returnUrl) ? { queryParams: { returnUrl } } : {};
      void this.router.navigate(['/login'], extras);
    }
  }

  limpiarSesionLocal(): void {
    this.accessTokenSig.set(null);
    this.refreshTokenSig.set(null);
    this.expiresAtSig.set(null);
    this.usuarioSig.set(null);
    this.eliminarDeStorage();
  }

  tieneRol(codigoRol: string): boolean {
    return this.roles().includes(codigoRol);
  }

  tieneAlgunRol(codigosRol: readonly string[]): boolean {
    if (codigosRol.length === 0) {
      return true;
    }
    const actuales = this.roles();
    return codigosRol.some((rol) => actuales.includes(rol));
  }

  tienePermiso(codigoPermiso: string): boolean {
    return this.permisos().includes(codigoPermiso);
  }

  tieneAlgunPermiso(codigosPermiso: readonly string[]): boolean {
    if (codigosPermiso.length === 0) {
      return true;
    }
    const actuales = this.permisos();
    return codigosPermiso.some((permiso) => actuales.includes(permiso));
  }

  tieneTodosLosPermisos(codigosPermiso: readonly string[]): boolean {
    if (codigosPermiso.length === 0) {
      return true;
    }
    const actuales = this.permisos();
    return codigosPermiso.every((permiso) => actuales.includes(permiso));
  }

  registrarAccesoDenegado(ruta: string, detalle: string): void {
    this.accesoDenegadoSig.set({
      ruta,
      detalle,
      timestampIso: new Date().toISOString(),
    });
  }

  esRutaInternaSegura(url: string | null | undefined): url is string {
    return (
      typeof url === 'string' &&
      url.startsWith('/') &&
      !url.startsWith('//') &&
      !url.startsWith('/login')
    );
  }

  private aplicarSesion(respuesta: TokenResponse): void {
    this.accessTokenSig.set(respuesta.accessToken);
    this.refreshTokenSig.set(respuesta.refreshToken);
    this.expiresAtSig.set(respuesta.expiresAt);
    this.usuarioSig.set(respuesta.usuario);
    this.guardarEnStorage();
  }

  private restaurarSesionDesdeStorage(): void {
    const storage = this.obtenerSessionStorage();
    if (!storage) {
      return;
    }
    const crudo = storage.getItem(CLAVE_SESION_STORAGE);
    if (!crudo) {
      return;
    }
    try {
      const datos = JSON.parse(crudo) as Partial<SesionPersistida>;
      if (
        typeof datos.accessToken === 'string' &&
        typeof datos.refreshToken === 'string' &&
        typeof datos.expiresAt === 'string' &&
        datos.usuario &&
        typeof datos.usuario.username === 'string'
      ) {
        this.accessTokenSig.set(datos.accessToken);
        this.refreshTokenSig.set(datos.refreshToken);
        this.expiresAtSig.set(datos.expiresAt);
        this.usuarioSig.set(datos.usuario);
      } else {
        storage.removeItem(CLAVE_SESION_STORAGE);
      }
    } catch {
      storage.removeItem(CLAVE_SESION_STORAGE);
    }
  }

  private guardarEnStorage(): void {
    const storage = this.obtenerSessionStorage();
    const accessToken = this.accessTokenSig();
    const refreshToken = this.refreshTokenSig();
    const expiresAt = this.expiresAtSig();
    const usuario = this.usuarioSig();

    if (!storage || !accessToken || !refreshToken || !expiresAt || !usuario) {
      return;
    }
    const payload: SesionPersistida = { accessToken, refreshToken, expiresAt, usuario };
    storage.setItem(CLAVE_SESION_STORAGE, JSON.stringify(payload));
  }

  private eliminarDeStorage(): void {
    this.obtenerSessionStorage()?.removeItem(CLAVE_SESION_STORAGE);
  }

  private obtenerSessionStorage(): Storage | null {
    return typeof globalThis !== 'undefined' && 'sessionStorage' in globalThis
      ? globalThis.sessionStorage
      : null;
  }
}
