import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const FACTURACION_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./facturacion-shell.component').then((m) => m.FacturacionShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Comprobantes y Pagos · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['FACTURACION:LEER', 'POSTVENTA:LEER', 'TICKET:LEER'] },
        loadComponent: () =>
          import('./comprobantes/comprobantes-pagos.component').then(
            (m) => m.ComprobantesPagosComponent
          ),
      },
      {
        path: 'cuentas-por-cobrar',
        title: 'Cuentas por Cobrar y Antigüedad · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['FACTURACION:LEER'] },
        loadComponent: () =>
          import('./antiguedad/cuentas-por-cobrar.component').then(
            (m) => m.CuentasPorCobrarComponent
          ),
      },
      {
        path: 'tickets',
        title: 'Postventa y Tickets SLA · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['POSTVENTA:LEER', 'TICKET:LEER'] },
        loadComponent: () =>
          import('./tickets/tickets-postventa.component').then(
            (m) => m.TicketsPostventaComponent
          ),
      },
    ],
  },
];
