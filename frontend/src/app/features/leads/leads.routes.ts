import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const LEADS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./leads-shell.component').then((m) => m.LeadsShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Bandeja de Leads · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['LEAD:LEER'] },
        loadComponent: () =>
          import('./bandeja/bandeja-leads.component').then(
            (m) => m.BandejaLeadsComponent
          ),
      },
      {
        path: 'importar',
        title: 'Importación CSV de Leads · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['LEAD:LEER'] },
        loadComponent: () =>
          import('./importar/importar-csv-leads.component').then(
            (m) => m.ImportarCsvLeadsComponent
          ),
      },
      {
        path: 'scoring',
        title: 'Reglas de Lead Scoring · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['LEAD:LEER'] },
        loadComponent: () =>
          import('./scoring/scoring-leads.component').then(
            (m) => m.ScoringLeadsComponent
          ),
      },
    ],
  },
];
