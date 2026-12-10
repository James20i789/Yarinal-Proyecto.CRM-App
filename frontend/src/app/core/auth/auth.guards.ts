import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router, RouterStateSnapshot } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './auth.service';

export interface RequisitoRutaSeguridad {
  readonly roles?: readonly string[];
  readonly permisos?: readonly string[];
  readonly requerirTodosLosPermisos?: boolean;
}

export const authGuard: CanActivateFn = (_route, state) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return authService.asegurarSesionActiva().pipe(
    map((activa) => {
      if (activa) {
        return true;
      }
      const queryParams = authService.esRutaInternaSegura(state.url)
        ? { returnUrl: state.url }
        : undefined;
      return router.createUrlTree(['/login'], { queryParams });
    })
  );
};

export const guestGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return authService.asegurarSesionActiva().pipe(
    map((activa) => (activa ? router.createUrlTree(['/dashboard']) : true))
  );
};

export const roleGuard: CanActivateFn = (
  route: ActivatedRouteSnapshot,
  state: RouterStateSnapshot
) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return authService.asegurarSesionActiva().pipe(
    map((activa) => {
      if (!activa) {
        return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
      }

      const requisitos = route.data as RequisitoRutaSeguridad;
      const rolesReq = requisitos.roles ?? [];
      const permisosReq = requisitos.permisos ?? [];

      const cumpleRol = authService.tieneAlgunRol(rolesReq);
      const cumplePermiso = requisitos.requerirTodosLosPermisos
        ? authService.tieneTodosLosPermisos(permisosReq)
        : authService.tieneAlgunPermiso(permisosReq);

      if (cumpleRol && cumplePermiso) {
        return true;
      }

      const etiquetaRequisitos = [...rolesReq, ...permisosReq].join(', ');
      authService.registrarAccesoDenegado(
        state.url,
        etiquetaRequisitos
          ? `Se requiere autorización (${etiquetaRequisitos}) para acceder a esta sección.`
          : 'Su perfil actual no posee permisos para acceder a esta sección.'
      );
      return router.createUrlTree(['/acceso-denegado']);
    })
  );
};
