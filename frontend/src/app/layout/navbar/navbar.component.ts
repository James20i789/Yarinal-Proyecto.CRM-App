import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { environment } from '../../../environments/environment';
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
        <app-badge-estado texto="Fase 1 · Infraestructura" variante="info" />
        <a
          class="enlace-swagger"
          [href]="swaggerUrl"
          target="_blank"
          rel="noopener noreferrer"
        >
          Swagger OpenAPI
        </a>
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
      flex-wrap: wrap;
    }

    .enlace-swagger {
      font-size: var(--fs-sm);
      font-weight: 600;
      padding-block: 0.35rem;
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

    .sr-only {
      position: absolute;
      inline-size: 1px;
      block-size: 1px;
      padding: 0;
      margin: -1px;
      overflow: clip;
      clip-path: inset(50%);
      white-space: nowrap;
      border: 0;
    }
  `,
})
export class NavbarComponent {
  readonly branding = inject(APP_BRANDING);
  readonly swaggerUrl = environment.swaggerUrl;
  readonly sidebarColapsado = input<boolean>(false);
  readonly alternarSidebar = output<void>();
}
