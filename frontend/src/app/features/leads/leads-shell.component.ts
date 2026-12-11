import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionLeadsNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly exacto: boolean;
}

const SECCIONES_LEADS: readonly SeccionLeadsNav[] = [
  { etiqueta: 'Bandeja de Leads', ruta: '/leads', exacto: true },
  { etiqueta: 'Importación CSV', ruta: '/leads/importar', exacto: false },
  { etiqueta: 'Reglas de Scoring', ruta: '/leads/scoring', exacto: false },
];

@Component({
  selector: 'app-leads-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="leads-contenedor" aria-labelledby="titulo-m1">
      <header class="leads-cabecera">
        <div>
          <p class="migas">Inicio / Módulo M1</p>
          <h1 id="titulo-m1" class="titulo-vista">Captación de Leads · Calificación y Conversión</h1>
          <p class="subtitulo-vista">
            Bandeja multicanal, atribución UTM, Lead Scoring automático, asignación Round-Robin, importación CSV y conversión atómica a CRM Core.
          </p>
        </div>

        <div class="acciones-cabecera">
          <a
            class="btn btn-secundario btn-sm"
            routerLink="/captacion-publica"
            target="_blank"
            rel="noopener noreferrer"
          >
            Formulario público embebible
          </a>
          <app-badge-estado
            [texto]="puedeOperar() ? 'Modo Operativo (Lectura/Escritura)' : 'Modo Consulta (Solo lectura)'"
            [variante]="puedeOperar() ? 'exito' : 'info'"
          />
        </div>
      </header>

      <nav class="subnav-leads panel-superficie" aria-label="Secciones de Captación de Leads">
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

      <div class="leads-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .leads-contenedor {
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
      max-inline-size: 1340px;
      margin-inline: auto;
    }

    .leads-cabecera {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-4);
    }

    .acciones-cabecera {
      display: flex;
      align-items: safe center;
      flex-wrap: wrap;
      gap: var(--esp-2);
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

    .subnav-leads {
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
export class LeadsShellComponent {
  private readonly authService = inject(AuthService);
  readonly secciones = SECCIONES_LEADS;
  readonly puedeOperar = computed(
    () => this.authService.tienePermiso('LEAD:CREAR') || this.authService.tienePermiso('LEAD:EDITAR')
  );
}
