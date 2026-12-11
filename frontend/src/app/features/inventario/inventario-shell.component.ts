import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionInvNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly exacto: boolean;
  readonly permiso: string;
}

const SECCIONES_INVENTARIO: readonly SeccionInvNav[] = [
  { etiqueta: 'Existencias y Movimientos', ruta: '/inventario', exacto: true, permiso: 'INVENTARIO:LEER' },
  { etiqueta: 'Kardex y Alertas', ruta: '/inventario/kardex', exacto: false, permiso: 'INVENTARIO:LEER' },
  { etiqueta: 'Conteos Físicos', ruta: '/inventario/conteos', exacto: false, permiso: 'INVENTARIO:LEER' },
  { etiqueta: 'Catálogo y Variantes', ruta: '/inventario/catalogo', exacto: false, permiso: 'CATALOGO:LEER' },
  { etiqueta: 'Listas de Precios', ruta: '/inventario/precios', exacto: false, permiso: 'CATALOGO:LEER' },
];

@Component({
  selector: 'app-inventario-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="inv-contenedor" aria-labelledby="titulo-m6-m7">
      <header class="inv-cabecera">
        <div>
          <p class="migas">Inicio / Módulos M6 y M7</p>
          <h1 id="titulo-m6-m7" class="titulo-vista">Catálogo de Productos e Inventario</h1>
          <p class="subtitulo-vista">
            Árbol de categorías, variantes SKU, listas de precios por volumen, existencias multi-almacén, kardex inmutable con conciliación y conteos físicos.
          </p>
        </div>
        <app-badge-estado
          [texto]="puedeOperar() ? 'Modo Operativo (Lectura/Escritura)' : 'Modo Consulta (Solo lectura)'"
          [variante]="puedeOperar() ? 'exito' : 'info'"
        />
      </header>

      <nav class="subnav-inv panel-superficie" aria-label="Secciones de Catálogo e Inventario">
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

      <div class="inv-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .inv-contenedor { display: flex; flex-direction: column; gap: var(--esp-5); max-inline-size: 1380px; margin-inline: auto; }
    .inv-cabecera { display: flex; align-items: flex-start; justify-content: space-between; flex-wrap: wrap; gap: var(--esp-4); }
    .migas { margin: 0 0 var(--esp-1); font-size: var(--fs-xs); font-weight: 600; text-transform: uppercase; letter-spacing: 0.05em; color: var(--color-primario); }
    .titulo-vista { margin: 0; font-size: var(--fs-2xl); line-height: 1.2; }
    .subtitulo-vista { margin: var(--esp-1) 0 0; font-size: var(--fs-sm); color: var(--color-texto-2); }
    .subnav-inv { display: flex; overflow-x: auto; gap: var(--esp-1); padding: var(--esp-2); }
    .subnav-enlace { position: relative; flex: none; padding-block: var(--esp-2); padding-inline: var(--esp-4); border-radius: var(--radio-md); font-size: var(--fs-sm); font-weight: 600; color: var(--color-texto-2); white-space: nowrap; }
    .subnav-enlace:hover { background-color: var(--color-superficie-alt); color: var(--color-texto); text-decoration: none; }
    .subnav-enlace.activo, .subnav-enlace[aria-current="page"] { background-color: var(--color-primario-suave); color: var(--color-primario-700); }
    .subnav-enlace.activo::after, .subnav-enlace[aria-current="page"]::after { content: ""; position: absolute; inset: auto var(--esp-3) 0; border-block-end: 3px solid var(--color-primario); }
  `,
})
export class InventarioShellComponent {
  private readonly authService = inject(AuthService);

  readonly seccionesVisibles = computed(() =>
    SECCIONES_INVENTARIO.filter((s) => this.authService.tienePermiso(s.permiso))
  );

  readonly puedeOperar = computed(
    () =>
      this.authService.tienePermiso('INVENTARIO:CREAR') ||
      this.authService.tienePermiso('CATALOGO:CREAR')
  );
}
