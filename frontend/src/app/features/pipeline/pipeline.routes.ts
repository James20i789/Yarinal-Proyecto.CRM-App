import { Routes } from '@angular/router';
import { roleGuard } from '../../core/auth/auth.guards';

export const PIPELINE_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./pipeline-shell.component').then((m) => m.PipelineShellComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Tablero Kanban · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['PIPELINE:LEER'] },
        loadComponent: () =>
          import('./kanban/kanban-pipeline.component').then(
            (m) => m.KanbanPipelineComponent
          ),
      },
      {
        path: 'forecast',
        title: 'Lista y Pronóstico Ponderado · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['PIPELINE:LEER'] },
        loadComponent: () =>
          import('./forecast/oportunidades-forecast.component').then(
            (m) => m.OportunidadesForecastComponent
          ),
      },
      {
        path: 'tareas',
        title: 'Mis Tareas de Hoy y Agenda · Yarinal CRM App',
        canActivate: [roleGuard],
        data: { permisos: ['ACTIVIDAD:LEER'] },
        loadComponent: () =>
          import('./tareas/tareas-agenda.component').then(
            (m) => m.TareasAgendaComponent
          ),
      },
    ],
  },
];
