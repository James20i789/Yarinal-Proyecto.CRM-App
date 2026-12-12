import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const VENTAS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./ventas-shell.component').then((m) => m.VentasShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Pedidos y Entregas · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['VENTA:LEER'] },
        loadComponent: () =>
          import('./pedidos/pedidos-entregas.component').then(
            (m) => m.PedidosEntregasComponent
          ),
      },
      {
        path: 'cotizaciones',
        title: 'Cotizaciones Versionadas · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['VENTA:LEER'] },
        loadComponent: () =>
          import('./cotizaciones/cotizaciones-venta.component').then(
            (m) => m.CotizacionesVentaComponent
          ),
      },
      {
        path: 'compras',
        title: 'Órdenes de Compra y Recepciones · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['COMPRA:LEER'] },
        loadComponent: () =>
          import('./compras/ordenes-compra.component').then(
            (m) => m.OrdenesCompraComponent
          ),
      },
      {
        path: 'proveedores',
        title: 'Proveedores · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['COMPRA:LEER'] },
        loadComponent: () =>
          import('./proveedores/proveedores-compra.component').then(
            (m) => m.ProveedoresCompraComponent
          ),
      },
    ],
  },
];
