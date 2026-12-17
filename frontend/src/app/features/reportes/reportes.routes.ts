import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const REPORTES_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./reportes-shell.component').then((m) => m.ReportesShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Dashboard Comercial SQL · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['REPORTE:LEER', 'AUTOMATIZACION:LEER'] },
        loadComponent: () =>
          import('./comercial/reporte-comercial.component').then(
            (m) => m.ReporteComercialComponent
          ),
      },
      {
        path: 'inventario',
        title: 'Reporte de Inventario y Rotación · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['REPORTE:LEER'] },
        loadComponent: () =>
          import('./inventario/reporte-inventario.component').then(
            (m) => m.ReporteInventarioComponent
          ),
      },
      {
        path: 'cobranza',
        title: 'Reporte de Cobranza y Actividad · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['REPORTE:LEER'] },
        loadComponent: () =>
          import('./cobranza/reporte-cobranza.component').then(
            (m) => m.ReporteCobranzaComponent
          ),
      },
      {
        path: 'automatizacion',
        title: 'Motor de Automatización y Plantillas · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['AUTOMATIZACION:LEER'] },
        loadComponent: () =>
          import('./automatizacion/automatizacion-reglas.component').then(
            (m) => m.AutomatizacionReglasComponent
          ),
      },
    ],
  },
];
