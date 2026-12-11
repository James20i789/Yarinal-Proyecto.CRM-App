import {
  HttpContextToken,
  HttpErrorResponse,
  HttpEvent,
  HttpHandlerFn,
  HttpInterceptorFn,
  HttpRequest,
} from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, switchMap, throwError } from 'rxjs';
import { extraerProblemDetail } from '../models/api.models';
import { AuthService } from './auth.service';

const REINTENTO_REFRESH = new HttpContextToken<boolean>(() => false);

const RUTAS_PUBLICAS_SIN_BEARER = [
  '/api/v1/health',
  '/api/v1/public/leads',
  '/api/v1/auth/login',
  '/api/v1/auth/refresh',
  '/api/v1/auth/logout',
];

function esRutaPublicaAuth(url: string): boolean {
  return RUTAS_PUBLICAS_SIN_BEARER.some((ruta) => url.includes(ruta));
}

function esEndpointAutenticacionCredenciales(url: string): boolean {
  return (
    url.includes('/api/v1/auth/login') ||
    url.includes('/api/v1/auth/refresh') ||
    url.includes('/api/v1/auth/logout')
  );
}

export const authInterceptor: HttpInterceptorFn = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn
): Observable<HttpEvent<unknown>> => {
  const authService = inject(AuthService);
  const router = inject(Router);

  const accessToken = authService.obtenerAccessToken();
  const peticionSaliente =
    accessToken && req.url.includes('/api/v1/') && !esRutaPublicaAuth(req.url)
      ? req.clone({ setHeaders: { Authorization: `Bearer ${accessToken}` } })
      : req;

  return next(peticionSaliente).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse)) {
        return throwError(() => error);
      }

      if (
        error.status === 401 &&
        !esEndpointAutenticacionCredenciales(req.url) &&
        !req.context.get(REINTENTO_REFRESH)
      ) {
        if (!authService.obtenerRefreshToken()) {
          authService.logout(true, router.url);
          return throwError(() => error);
        }

        return authService.refresh().pipe(
          switchMap((nuevoToken) => {
            const reintento = req.clone({
              context: req.context.set(REINTENTO_REFRESH, true),
              setHeaders: { Authorization: `Bearer ${nuevoToken.accessToken}` },
            });
            return next(reintento);
          }),
          catchError((errRefresh: unknown) => {
            authService.logout(true, router.url);
            return throwError(() => errRefresh);
          })
        );
      }

      if (error.status === 403 && !esEndpointAutenticacionCredenciales(req.url)) {
        const problem = extraerProblemDetail(error);
        const detalle =
          problem?.detail ?? 'No cuenta con permisos suficientes para ejecutar esta operación.';
        authService.registrarAccesoDenegado(req.url, detalle);
        void router.navigate(['/acceso-denegado']);
      }

      return throwError(() => error);
    })
  );
};
