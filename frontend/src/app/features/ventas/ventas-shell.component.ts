import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionOperacionNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly exacto: boolean;
  readonly permiso: string;
}

const SECCIONES_OPERACIONES: readonly SeccionOperacionNav[] = [
  { etiqueta: 'Pedidos y Entregas', ruta: '/ventas', exacto: true, permiso: 'VENTA:LEER' },
  { etiqueta: 'Cotizaciones', ruta: '/ventas/cotizaciones', exacto: false, permiso: 'VENTA:LEER' },
  { etiqueta: 'Órdenes de Compra', ruta: '/ventas/compras', exacto: false, permiso: 'COMPRA:LEER' },
  { etiqueta: 'Proveedores', ruta: '/ventas/proveedores', exacto: false, permiso: 'COMPRA:LEER' },
];

@Component({
  selector: 'app-ventas-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="ops-contenedor" aria-labelledby="titulo-m8-m9">
      <header class="ops-cabecera">
        <div>
          <p class="migas">Inicio / Módulos M8 y M9</p>
          <h1 id="titulo-m8-m9" class="titulo-vista">Compras y Ventas · Cotizaciones, Pedidos y Recepciones</h1>
          <p class="subtitulo-vista">
            Flujo completo de compras a proveedores con recálculo de costo promedio, cotizaciones versionadas, pedidos con reserva atómica y entregas.
          </p>
        </div>
        <app-badge-estado
          [texto]="puedeOperar() ? 'Modo Operativo (Lectura/Escritura)' : 'Modo Consulta (Solo lectura)'"
          [variante]="puedeOperar() ? 'exito' : 'info'"
        />
      </header>

      <nav class="subnav-ops panel-superficie" aria-label="Secciones de Compras y Ventas">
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

      <div class="ops-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .ops-contenedor { display: flex; flex-direction: column; gap: var(--esp-5); max-inline-size: 1380px; margin-inline: auto; }
    .ops-cabecera { display: flex; align-items: flex-start; justify-content: space-between; flex-wrap: wrap; gap: var(--esp-4); }
    .migas { margin: 0 0 var(--esp-1); font-size: var(--fs-xs); font-weight: 600; text-transform: uppercase; letter-spacing: 0.05em; color: var(--color-primario); }
    .titulo-vista { margin: 0; font-size: var(--fs-2xl); line-height: 1.2; }
    .subtitulo-vista { margin: var(--esp-1) 0 0; font-size: var(--fs-sm); color: var(--color-texto-2); }
    .subnav-ops { display: flex; overflow-x: auto; gap: var(--esp-1); padding: var(--esp-2); }
    .subnav-enlace { position: relative; flex: none; padding-block: var(--esp-2); padding-inline: var(--esp-4); border-radius: var(--radio-md); font-size: var(--fs-sm); font-weight: 600; color: var(--color-texto-2); white-space: nowrap; }
    .subnav-enlace:hover { background-color: var(--color-superficie-alt); color: var(--color-texto); text-decoration: none; }
    .subnav-enlace.activo, .subnav-enlace[aria-current="page"] { background-color: var(--color-primario-suave); color: var(--color-primario-700); }
    .subnav-enlace.activo::after, .subnav-enlace[aria-current="page"]::after { content: ""; position: absolute; inset: auto var(--esp-3) 0; border-block-end: 3px solid var(--color-primario); }
  `,
})
export class VentasShellComponent {
  private readonly authService = inject(AuthService);

  readonly seccionesVisibles = computed(() =>
    SECCIONES_OPERACIONES.filter((s) => this.authService.tienePermiso(s.permiso))
  );

  readonly puedeOperar = computed(
    () =>
      this.authService.tienePermiso('VENTA:CREAR') ||
      this.authService.tienePermiso('COMPRA:CREAR')
  );
}
