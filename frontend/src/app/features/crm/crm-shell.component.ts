import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionCrmNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly exacto: boolean;
}

const SECCIONES_CRM: readonly SeccionCrmNav[] = [
  { etiqueta: 'Contactos', ruta: '/contactos', exacto: true },
  { etiqueta: 'Empresas y Jerarquía', ruta: '/contactos/empresas', exacto: false },
  { etiqueta: 'Actividades y Timeline', ruta: '/contactos/actividades', exacto: false },
  { etiqueta: 'Segmentos Dinámicos', ruta: '/contactos/segmentos', exacto: false },
  { etiqueta: 'Etiquetas y Propiedades', ruta: '/contactos/propiedades', exacto: false },
];

@Component({
  selector: 'app-crm-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="crm-contenedor" aria-labelledby="titulo-m2">
      <header class="crm-cabecera">
        <div>
          <p class="migas">Inicio / Módulo M2</p>
          <h1 id="titulo-m2" class="titulo-vista">CRM Core · Contactos, Empresas y Ficha 360°</h1>
          <p class="subtitulo-vista">
            Gestión de cartera comercial, jerarquía matriz/filial, segmentación RFM, Ley N.º 29733, timeline cronológico y Motor de Filtros Universal.
          </p>
        </div>
        <app-badge-estado
          [texto]="puedeOperar() ? 'Modo Operativo (Lectura/Escritura)' : 'Modo Consulta (Solo lectura)'"
          [variante]="puedeOperar() ? 'exito' : 'info'"
        />
      </header>

      <nav class="subnav-crm panel-superficie" aria-label="Secciones de CRM Core">
        @for (sec of secciones; track sec.ruta) {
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

      <div class="crm-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .crm-contenedor {
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
      max-inline-size: 1340px;
      margin-inline: auto;
    }

    .crm-cabecera {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-4);
    }

    .migas {
      margin: 0 0 var(--esp-1);
      font-size: var(--fs-xs);
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--color-primario);
    }

    .titulo-vista {
      margin: 0;
      font-size: var(--fs-2xl);
      line-height: 1.2;
    }

    .subtitulo-vista {
      margin: var(--esp-1) 0 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .subnav-crm {
      display: flex;
      overflow-x: auto;
      gap: var(--esp-1);
      padding: var(--esp-2);
    }

    .subnav-enlace {
      position: relative;
      flex: none;
      padding-block: var(--esp-2);
      padding-inline: var(--esp-4);
      border-radius: var(--radio-md);
      font-size: var(--fs-sm);
      font-weight: 600;
      color: var(--color-texto-2);
      white-space: nowrap;
    }

    .subnav-enlace:hover {
      background-color: var(--color-superficie-alt);
      color: var(--color-texto);
      text-decoration: none;
    }

    .subnav-enlace.activo,
    .subnav-enlace[aria-current="page"] {
      background-color: var(--color-primario-suave);
      color: var(--color-primario-700);
    }

    .subnav-enlace.activo::after,
    .subnav-enlace[aria-current="page"]::after {
      content: "";
      position: absolute;
      inset: auto var(--esp-3) 0;
      border-block-end: 3px solid var(--color-primario);
    }
  `,
})
export class CrmShellComponent {
  private readonly authService = inject(AuthService);
  readonly secciones = SECCIONES_CRM;
  readonly puedeOperar = computed(
    () => this.authService.tienePermiso('CRM:CREAR') || this.authService.tienePermiso('CRM:EDITAR')
  );
}
