import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const CRM_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./crm-shell.component').then((m) => m.CrmShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Contactos CRM · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CRM:LEER'] },
        loadComponent: () =>
          import('./contactos/contactos-crm.component').then(
            (m) => m.ContactosCrmComponent
          ),
      },
      {
        path: 'empresas',
        title: 'Empresas y Jerarquía · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CRM:LEER'] },
        loadComponent: () =>
          import('./empresas/empresas-crm.component').then(
            (m) => m.EmpresasCrmComponent
          ),
      },
      {
        path: 'actividades',
        title: 'Actividades y Timeline · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CRM:LEER'] },
        loadComponent: () =>
          import('./actividades/actividades-crm.component').then(
            (m) => m.ActividadesCrmComponent
          ),
      },
      {
        path: 'segmentos',
        title: 'Segmentos Dinámicos · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CRM:LEER'] },
        loadComponent: () =>
          import('./segmentos/segmentos-crm.component').then(
            (m) => m.SegmentosCrmComponent
          ),
      },
      {
        path: 'propiedades',
        title: 'Etiquetas y Propiedades CRM · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['CRM:LEER'] },
        loadComponent: () =>
          import('./catalogo/catalogo-crm.component').then(
            (m) => m.CatalogoCrmComponent
          ),
      },
    ],
  },
];
