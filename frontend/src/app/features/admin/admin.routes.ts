import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const ADMIN_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./admin-shell.component').then((m) => m.AdminShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'usuarios',
      },
      {
        path: 'usuarios',
        title: 'Usuarios · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['ADMIN:LEER'] },
        loadComponent: () =>
          import('./usuarios/usuarios-admin.component').then(
            (m) => m.UsuariosAdminComponent
          ),
      },
      {
        path: 'roles',
        title: 'Roles y Permisos · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['ADMIN:LEER'] },
        loadComponent: () =>
          import('./roles/roles-admin.component').then((m) => m.RolesAdminComponent),
      },
      {
        path: 'equipos',
        title: 'Equipos · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['ADMIN:LEER'] },
        loadComponent: () =>
          import('./equipos/equipos-admin.component').then(
            (m) => m.EquiposAdminComponent
          ),
      },
      {
        path: 'configuracion',
        title: 'Configuración de Empresa · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['ADMIN:LEER'] },
        loadComponent: () =>
          import('./configuracion/configuracion-admin.component').then(
            (m) => m.ConfiguracionAdminComponent
          ),
      },
      {
        path: 'auditoria',
        title: 'Bitácora de Auditoría · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['AUDITORIA:LEER'] },
        loadComponent: () =>
          import('./auditoria/auditoria-admin.component').then(
            (m) => m.AuditoriaAdminComponent
          ),
      },
    ],
  },
];
