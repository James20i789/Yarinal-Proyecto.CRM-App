import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const INVENTARIO_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./inventario-shell.component').then((m) => m.InventarioShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Existencias y Movimientos · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['INVENTARIO:LEER'] },
        loadComponent: () =>
          import('./existencias/existencias-movimientos.component').then(
            (m) => m.ExistenciasMovimientosComponent
          ),
      },
      {
        path: 'kardex',
        title: 'Kardex y Alertas · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['INVENTARIO:LEER'] },
        loadComponent: () =>
          import('./kardex/kardex-alertas.component').then(
            (m) => m.KardexAlertasComponent
          ),
      },
      {
        path: 'conteos',
        title: 'Conteos Físicos · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['INVENTARIO:LEER'] },
        loadComponent: () =>
          import('./conteos/conteos-fisicos.component').then(
            (m) => m.ConteosFisicosComponent
          ),
      },
      {
        path: 'catalogo',
        title: 'Catálogo y Variantes · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CATALOGO:LEER'] },
        loadComponent: () =>
          import('./catalogo/catalogo-productos.component').then(
            (m) => m.CatalogoProductosComponent
          ),
      },
      {
        path: 'precios',
        title: 'Listas de Precios · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CATALOGO:LEER'] },
        loadComponent: () =>
          import('./precios/listas-precios.component').then(
            (m) => m.ListasPreciosComponent
          ),
      },
    ],
  },
];
