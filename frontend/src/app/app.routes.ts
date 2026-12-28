import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/auth/auth.guards';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Iniciar Sesión · Yarinal CRM App',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./features/auth/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'captacion-publica',
    title: 'Solicitar Información · Yarinal CRM App',
    loadComponent: () =>
      import('./features/leads/formulario-publico/formulario-publico-lead.component').then(
        (m) => m.FormularioPublicoLeadComponent
      ),
  },
  {
    path: 'privacidad',
    title: 'Política de Privacidad y Cookies · Yarinal CRM App',
    loadComponent: () =>
      import('./features/publico/privacidad.component').then((m) => m.PrivacidadComponent),
  },
  {
    path: 'terminos',
    title: 'Términos y Condiciones · Yarinal CRM App',
    loadComponent: () =>
      import('./features/publico/terminos.component').then((m) => m.TerminosComponent),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./layout/shell/shell.component').then((m) => m.ShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'dashboard',
      },
      {
        path: 'dashboard',
        title: 'Panel Operativo · Yarinal CRM App',
        loadComponent: () =>
          import('./features/dashboard/dashboard.component').then(
            (m) => m.DashboardComponent
          ),
      },
      {
        path: 'acceso-denegado',
        title: 'Acceso Denegado (403) · Yarinal CRM App',
        loadComponent: () =>
          import('./features/auth/acceso-denegado/acceso-denegado.component').then(
            (m) => m.AccesoDenegadoComponent
          ),
      },
      {
        path: 'contactos',
        canActivate: [roleGuard],
        data: { permisos: ['CRM:LEER'] },
        loadChildren: () =>
          import('./features/crm/crm.routes').then((m) => m.CRM_ROUTES),
      },
      {
        path: 'empresas',
        pathMatch: 'full',
        redirectTo: 'contactos/empresas',
      },
      {
        path: 'leads',
        canActivate: [roleGuard],
        data: { permisos: ['LEAD:LEER'] },
        loadChildren: () =>
          import('./features/leads/leads.routes').then((m) => m.LEADS_ROUTES),
      },
      {
        path: 'pipeline',
        canActivate: [roleGuard],
        data: { permisos: ['PIPELINE:LEER', 'ACTIVIDAD:LEER'] },
        loadChildren: () =>
          import('./features/pipeline/pipeline.routes').then((m) => m.PIPELINE_ROUTES),
      },
      {
        path: 'inventario',
        canActivate: [roleGuard],
        data: { permisos: ['CATALOGO:LEER', 'INVENTARIO:LEER'] },
        loadChildren: () =>
          import('./features/inventario/inventario.routes').then((m) => m.INVENTARIO_ROUTES),
      },
      {
        path: 'ventas',
        canActivate: [roleGuard],
        data: { permisos: ['COMPRA:LEER', 'VENTA:LEER'] },
        loadChildren: () =>
          import('./features/ventas/ventas.routes').then((m) => m.VENTAS_ROUTES),
      },
      {
        path: 'facturacion',
        canActivate: [roleGuard],
        data: { permisos: ['FACTURACION:LEER', 'POSTVENTA:LEER', 'TICKET:LEER'] },
        loadChildren: () =>
          import('./features/facturacion/facturacion.routes').then(
            (m) => m.FACTURACION_ROUTES
          ),
      },
      {
        path: 'tickets',
        pathMatch: 'full',
        redirectTo: 'facturacion/tickets',
      },
      {
        path: 'reportes',
        canActivate: [roleGuard],
        data: { permisos: ['REPORTE:LEER', 'AUTOMATIZACION:LEER'] },
        loadChildren: () =>
          import('./features/reportes/reportes.routes').then((m) => m.REPORTES_ROUTES),
      },
      {
        path: 'automatizacion',
        pathMatch: 'full',
        redirectTo: 'reportes/automatizacion',
      },
      {
        path: 'admin',
        canActivate: [roleGuard],
        data: { permisos: ['ADMIN:LEER', 'AUDITORIA:LEER'] },
        loadChildren: () =>
          import('./features/admin/admin.routes').then((m) => m.ADMIN_ROUTES),
      },
    ],
  },
  {
    path: '**',
    title: 'Página no encontrada (404) · Yarinal CRM App',
    loadComponent: () =>
      import('./features/publico/no-encontrado.component').then((m) => m.NoEncontradoComponent),
  },
];
