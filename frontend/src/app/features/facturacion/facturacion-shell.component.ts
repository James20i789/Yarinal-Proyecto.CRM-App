import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionFacturacionNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly exacto: boolean;
  readonly permisos: readonly string[];
}

const SECCIONES_FACTURACION: readonly SeccionFacturacionNav[] = [
  {
    etiqueta: 'Comprobantes y Pagos (B001)',
    ruta: '/facturacion',
    exacto: true,
    permisos: ['FACTURACION:LEER'],
  },
  {
    etiqueta: 'Cuentas por Cobrar · Antigüedad',
    ruta: '/facturacion/cuentas-por-cobrar',
    exacto: false,
    permisos: ['FACTURACION:LEER'],
  },
  {
    etiqueta: 'Postventa · Tickets SLA (TKT01)',
    ruta: '/facturacion/tickets',
    exacto: false,
    permisos: ['POSTVENTA:LEER', 'TICKET:LEER'],
  },
];

@Component({
  selector: 'app-facturacion-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="fac-contenedor" aria-labelledby="titulo-m10-m11">
      <header class="fac-cabecera">
        <div>
          <p class="migas">Inicio / Módulos M10 y M11</p>
          <h1 id="titulo-m10-m11" class="titulo-vista">
            Facturación Interna, Cobranza Mixta y Postventa SLA
          </h1>
          <p class="subtitulo-vista">
            Comprobantes internos sin huecos, pagos mixtos con vuelto exacto, notas de crédito, anulación atómica, antigüedad de saldos y mesa de ayuda con pausa SLA.
          </p>
        </div>
        <app-badge-estado
          [texto]="puedeOperar() ? 'Modo Operativo (Lectura/Escritura)' : 'Modo Consulta (Solo lectura)'"
          [variante]="puedeOperar() ? 'exito' : 'info'"
        />
      </header>

      <nav class="subnav-fac panel-superficie" aria-label="Secciones de Facturación y Postventa">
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

      <div class="fac-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .fac-contenedor { display: flex; flex-direction: column; gap: var(--esp-5); max-inline-size: 1380px; margin-inline: auto; }
    .fac-cabecera { display: flex; align-items: flex-start; justify-content: space-between; flex-wrap: wrap; gap: var(--esp-4); }
    .migas { margin: 0 0 var(--esp-1); font-size: var(--fs-xs); font-weight: 600; text-transform: uppercase; letter-spacing: 0.05em; color: var(--color-primario); }
    .titulo-vista { margin: 0; font-size: var(--fs-2xl); line-height: 1.2; }
    .subtitulo-vista { margin: var(--esp-1) 0 0; font-size: var(--fs-sm); color: var(--color-texto-2); }
    .subnav-fac { display: flex; overflow-x: auto; gap: var(--esp-1); padding: var(--esp-2); }
    .subnav-enlace { position: relative; flex: none; padding-block: var(--esp-2); padding-inline: var(--esp-4); border-radius: var(--radio-md); font-size: var(--fs-sm); font-weight: 600; color: var(--color-texto-2); white-space: nowrap; }
    .subnav-enlace:hover { background-color: var(--color-superficie-alt); color: var(--color-texto); text-decoration: none; }
    .subnav-enlace.activo, .subnav-enlace[aria-current="page"] { background-color: var(--color-primario-suave); color: var(--color-primario-700); }
    .subnav-enlace.activo::after, .subnav-enlace[aria-current="page"]::after { content: ""; position: absolute; inset: auto var(--esp-3) 0; border-block-end: 3px solid var(--color-primario); }
  `,
})
export class FacturacionShellComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly seccionesVisibles = computed(() =>
    SECCIONES_FACTURACION.filter((s) => this.authService.tieneAlgunPermiso(s.permisos))
  );

  readonly puedeOperar = computed(() =>
    this.authService.tieneAlgunPermiso([
      'FACTURACION:CREAR',
      'FACTURACION:ELIMINAR',
      'POSTVENTA:CREAR',
      'POSTVENTA:EDITAR',
      'TICKET:CREAR',
      'TICKET:EDITAR',
    ])
  );

  ngOnInit(): void {
    if (
      !this.authService.tienePermiso('FACTURACION:LEER') &&
      this.authService.tieneAlgunPermiso(['POSTVENTA:LEER', 'TICKET:LEER']) &&
      this.router.url === '/facturacion'
    ) {
      void this.router.navigate(['/facturacion/tickets']);
    }
  }
}
