import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

interface SeccionAdminNav {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly permiso: string;
}

const SECCIONES_ADMIN: readonly SeccionAdminNav[] = [
  { etiqueta: 'Usuarios', ruta: '/admin/usuarios', permiso: 'ADMIN:LEER' },
  { etiqueta: 'Roles y Permisos', ruta: '/admin/roles', permiso: 'ADMIN:LEER' },
  { etiqueta: 'Equipos', ruta: '/admin/equipos', permiso: 'ADMIN:LEER' },
  { etiqueta: 'Empresa, Impuestos y Series', ruta: '/admin/configuracion', permiso: 'ADMIN:LEER' },
  { etiqueta: 'Auditoría', ruta: '/admin/auditoria', permiso: 'AUDITORIA:LEER' },
];

@Component({
  selector: 'app-admin-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="admin-contenedor" aria-labelledby="titulo-m13">
      <header class="admin-cabecera">
        <div>
          <p class="migas">Inicio / Módulo M13</p>
          <h1 id="titulo-m13" class="titulo-vista">Seguridad y Administración</h1>
          <p class="subtitulo-vista">
            Gestión centralizada de usuarios, matriz RBAC granular, equipos comerciales, configuración fiscal y auditoría.
          </p>
        </div>
        <app-badge-estado
          [texto]="puedeEditar() ? 'Modo Administrador (Lectura/Escritura)' : 'Modo Consulta (Solo lectura)'"
          [variante]="puedeEditar() ? 'exito' : 'info'"
        />
      </header>

      <nav class="subnav-admin panel-superficie" aria-label="Secciones de administración">
        @for (sec of seccionesVisibles(); track sec.ruta) {
          <a
            class="subnav-enlace"
            [routerLink]="sec.ruta"
            routerLinkActive="activo"
            ariaCurrentWhenActive="page"
          >
            {{ sec.etiqueta }}
          </a>
        }
      </nav>

      <div class="admin-contenido">
        <router-outlet />
      </div>
    </section>
  `,
  styles: `
    .admin-contenedor {
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
      max-inline-size: 1280px;
      margin-inline: auto;
    }

    .admin-cabecera {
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

    .subnav-admin {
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
export class AdminShellComponent {
  private readonly authService = inject(AuthService);

  readonly puedeEditar = computed(() => this.authService.tienePermiso('ADMIN:EDITAR'));
  readonly seccionesVisibles = computed(() =>
    SECCIONES_ADMIN.filter((s) => this.authService.tienePermiso(s.permiso))
  );
}
