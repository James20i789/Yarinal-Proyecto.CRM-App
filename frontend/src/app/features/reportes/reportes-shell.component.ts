import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionReporteNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly exacto: boolean;
  readonly permisos: readonly string[];
}

const SECCIONES_REPORTES: readonly SeccionReporteNav[] = [
  {
    etiqueta: 'Dashboard Comercial',
    ruta: '/reportes',
    exacto: true,
    permisos: ['REPORTE:LEER'],
  },
  {
    etiqueta: 'Inventario y Rotación',
    ruta: '/reportes/inventario',
    exacto: false,
    permisos: ['REPORTE:LEER'],
  },
  {
    etiqueta: 'Cobranza y Actividad',
    ruta: '/reportes/cobranza',
    exacto: false,
    permisos: ['REPORTE:LEER'],
  },
  {
    etiqueta: 'Automatización y Plantillas (M5)',
    ruta: '/reportes/automatizacion',
    exacto: false,
    permisos: ['AUTOMATIZACION:LEER'],
  },
];

@Component({
  selector: 'app-reportes-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="rep-contenedor" aria-labelledby="titulo-m5-m12">
      <header class="rep-cabecera">
        <div>
          <p class="migas">Inicio / Módulos M5 y M12</p>
          <h1 id="titulo-m5-m12" class="titulo-vista">
            Reportes Ejecutivos SQL y Motor de Automatización
          </h1>
          <p class="subtitulo-vista">
            KPIs agregados directamente en MySQL 8.4 con exportación CSV protegida por RBAC y reglas de automatización con clave única de deduplicación.
          </p>
        </div>
        <app-badge-estado
          [texto]="puedeExportarOEditar() ? 'Analítica + Gestión Activa' : 'Modo Consulta Analítica'"
          [variante]="puedeExportarOEditar() ? 'exito' : 'info'"
        />
      </header>

      <nav class="subnav-rep panel-superficie" aria-label="Secciones de Reportes y Automatización">
        @for (sec of seccionesVisibles(); track sec.ruta) {
          <a
            class="subnav-enlace"
            [routerLink]="sec.ruta"
            routerLinkActive="activo"
            [routerLinkActiveOptions]="{ exact: sec.exacto }"
            ariaCurrentWhenActive="page"
          >
            {{ sec.etiqueta }}
          </a>
        }
      </nav>

      <div class="rep-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .rep-contenedor { display: flex; flex-direction: column; gap: var(--esp-5); max-inline-size: 1380px; margin-inline: auto; }
    .rep-cabecera { display: flex; align-items: flex-start; justify-content: space-between; flex-wrap: wrap; gap: var(--esp-4); }
    .migas { margin: 0 0 var(--esp-1); font-size: var(--fs-xs); font-weight: 600; text-transform: uppercase; letter-spacing: 0.05em; color: var(--color-primario); }
    .titulo-vista { margin: 0; font-size: var(--fs-2xl); line-height: 1.2; }
    .subtitulo-vista { margin: var(--esp-1) 0 0; font-size: var(--fs-sm); color: var(--color-texto-2); }
    .subnav-rep { display: flex; overflow-x: auto; gap: var(--esp-1); padding: var(--esp-2); }
    .subnav-enlace { position: relative; flex: none; padding-block: var(--esp-2); padding-inline: var(--esp-4); border-radius: var(--radio-md); font-size: var(--fs-sm); font-weight: 600; color: var(--color-texto-2); white-space: nowrap; }
    .subnav-enlace:hover { background-color: var(--color-superficie-alt); color: var(--color-texto); text-decoration: none; }
    .subnav-enlace.activo, .subnav-enlace[aria-current="page"] { background-color: var(--color-primario-suave); color: var(--color-primario-700); }
    .subnav-enlace.activo::after, .subnav-enlace[aria-current="page"]::after { content: ""; position: absolute; inset: auto var(--esp-3) 0; border-block-end: 3px solid var(--color-primario); }
  `,
})
export class ReportesShellComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly seccionesVisibles = computed(() =>
    SECCIONES_REPORTES.filter((s) => this.authService.tieneAlgunPermiso(s.permisos))
  );

  readonly puedeExportarOEditar = computed(() =>
    this.authService.tieneAlgunPermiso([
      'REPORTE:EXPORTAR',
      'AUTOMATIZACION:CREAR',
      'AUTOMATIZACION:EDITAR',
    ])
  );

  ngOnInit(): void {
    if (
      !this.authService.tienePermiso('REPORTE:LEER') &&
      this.authService.tienePermiso('AUTOMATIZACION:LEER') &&
      this.router.url === '/reportes'
    ) {
      void this.router.navigate(['/reportes/automatizacion']);
    }
  }
}
