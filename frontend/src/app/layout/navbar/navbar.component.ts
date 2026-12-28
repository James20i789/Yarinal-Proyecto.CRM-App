import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth/auth.service';
import { APP_BRANDING } from '../../core/config/app-branding.config';
import { BadgeEstadoComponent } from '../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-navbar',
  imports: [BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="navbar">
      <div class="navbar-marca">
        <button
          type="button"
          class="btn-colapsar"
          [attr.aria-expanded]="!sidebarColapsado()"
          aria-controls="sidebar-principal"
          (click)="alternarSidebar.emit()"
        >
          <span class="icono-menu" aria-hidden="true">☰</span>
          <span class="sr-only">Alternar menú lateral</span>
        </button>

        <div class="marca-identidad">
          <span class="marca-logo" aria-hidden="true">Y</span>
          <div class="marca-textos">
            <span class="marca-titulo">{{ branding.nombreComercial }}</span>
            <span class="marca-version">v{{ branding.version }}</span>
          </div>
        </div>
      </div>

      <div class="navbar-acciones">
        <app-badge-estado texto="Suite CRM + ERP · M1–M13" variante="exito" />

        @if (!esProduccion()) {
          <a
            class="enlace-swagger"
            [href]="swaggerUrl"
            target="_blank"
            rel="noopener noreferrer"
          >
            Swagger OpenAPI
          </a>
        }

        @if (authService.usuarioActual(); as usuario) {
          <div class="usuario-pill" aria-label="Usuario autenticado">
            <div class="usuario-datos">
              <span class="usuario-nombre">{{ usuario.nombreCompleto }}</span>
              <span class="usuario-rol">{{ usuario.roles[0] ?? 'USUARIO' }}</span>
            </div>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarSesion()">
              Salir
            </button>
          </div>
        }
      </div>
    </header>
  `,
  styles: `
    .navbar {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-4);
      block-size: var(--altura-navbar);
      padding-inline: var(--esp-5);
      background-color: var(--color-superficie);
      border-block-end: 1px solid var(--color-borde);
    }

    .navbar-marca {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
      min-inline-size: 0;
    }

    .btn-colapsar {
      display: inline-grid;
      place-content: center;
      inline-size: 2.25rem;
      block-size: 2.25rem;
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-superficie);
      cursor: pointer;
    }

    .btn-colapsar:hover {
      background-color: var(--color-superficie-alt);
    }

    .icono-menu {
      font-size: var(--fs-lg);
      line-height: 1;
    }

    .marca-identidad {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
      min-inline-size: 0;
    }

    .marca-logo {
      display: inline-grid;
      place-content: center;
      inline-size: 2rem;
      block-size: 2rem;
      border-radius: var(--radio-md);
      background-color: var(--color-primario);
      color: #FFFFFF;
      font-weight: 700;
      flex-shrink: 0;
    }

    .marca-textos {
      display: flex;
      align-items: baseline;
      gap: var(--esp-2);
      min-inline-size: 0;
    }

    .marca-titulo {
      font-weight: 700;
      font-size: var(--fs-base);
      color: var(--color-texto);
      white-space: nowrap;
    }

    .marca-version {
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .navbar-acciones {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
    }

    .enlace-swagger {
      font-size: var(--fs-xs);
      font-weight: 600;
      padding-block: 0.3rem;
      padding-inline: var(--esp-3);
      border-radius: var(--radio-md);
      border: 1px solid var(--color-borde-fuerte);
      color: var(--color-primario);
      background-color: var(--color-superficie);
      white-space: nowrap;
    }

    .enlace-swagger:hover {
      background-color: var(--color-primario-suave);
      text-decoration: none;
    }

    .usuario-pill {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
      padding-inline-start: var(--esp-3);
      border-inline-start: 1px solid var(--color-borde);
    }

    .usuario-datos {
      display: flex;
      flex-direction: column;
      line-height: 1.15;
    }

    .usuario-nombre {
      font-size: var(--fs-xs);
      font-weight: 700;
      color: var(--color-texto);
      white-space: nowrap;
    }

    .usuario-rol {
      font-family: var(--fuente-mono);
      font-size: 0.68rem;
      color: var(--color-primario-700);
    }

    @media (max-width: 768px) {
      .enlace-swagger,
      .usuario-datos {
        display: none;
      }
    }
  `,
})
export class NavbarComponent {
  readonly authService = inject(AuthService);
  readonly branding = inject(APP_BRANDING);
  readonly esProduccion = input<boolean>(environment.production);
  readonly swaggerUrl = environment.swaggerUrl;
  readonly sidebarColapsado = input<boolean>(false);
  readonly alternarSidebar = output<void>();

  cerrarSesion(): void {
    this.authService.logout(true);
  }
}
