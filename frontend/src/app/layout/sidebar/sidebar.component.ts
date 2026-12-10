import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ItemMenu, MENU_NAVEGACION, filtrarMenuPorPermisos } from '../menu.config';

@Component({
  selector: 'app-sidebar',
  imports: [RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <aside
      id="sidebar-principal"
      class="sidebar"
      [class.colapsado]="colapsado()"
    >
      <nav aria-label="Navegación principal por módulos">
        <ul class="menu-lista">
          @for (item of itemsVisibles(); track item.ruta) {
            <li>
              @if (item.habilitadoEnFaseActual) {
                <a
                  class="menu-enlace"
                  [routerLink]="item.ruta"
                  routerLinkActive="activo"
                  ariaCurrentWhenActive="page"
                  [attr.title]="colapsado() ? item.etiqueta : null"
                >
                  <span class="menu-sigla" aria-hidden="true">{{ item.sigla }}</span>
                  @if (!colapsado()) {
                    <span class="menu-texto">
                      <span class="menu-etiqueta">{{ item.etiqueta }}</span>
                      <span class="menu-subtitulo">{{ item.modulo }}</span>
                    </span>
                  }
                </a>
              } @else {
                <div
                  class="menu-enlace deshabilitado"
                  [attr.title]="item.etiqueta + ' (próxima fase)'"
                  aria-disabled="true"
                >
                  <span class="menu-sigla" aria-hidden="true">{{ item.sigla }}</span>
                  @if (!colapsado()) {
                    <span class="menu-texto">
                      <span class="menu-etiqueta">{{ item.etiqueta }}</span>
                      <span class="menu-subtitulo">{{ item.modulo }}</span>
                    </span>
                  }
                </div>
              }
            </li>
          }
        </ul>
      </nav>
    </aside>
  `,
  styles: `
    .sidebar {
      inline-size: var(--ancho-sidebar);
      block-size: calc(100dvh - var(--altura-navbar));
      position: sticky;
      inset-block-start: var(--altura-navbar);
      padding-block: var(--esp-4);
      padding-inline: var(--esp-3);
      background-color: var(--color-superficie);
      border-inline-end: 1px solid var(--color-borde);
      overflow-y: auto;
      scrollbar-gutter: stable;
      overscroll-behavior: contain;
      transition: inline-size 160ms ease;
    }

    .sidebar.colapsado {
      inline-size: var(--ancho-sidebar-colapsado);
      padding-inline: var(--esp-2);
    }

    .menu-lista {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: var(--esp-1);
    }

    .menu-enlace {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
      padding-block: var(--esp-2);
      padding-inline: var(--esp-2);
      border-radius: var(--radio-md);
      border-inline-start: 3px solid transparent;
      color: var(--color-texto-2);
      text-decoration: none;
      min-inline-size: 0;
    }

    a.menu-enlace:hover {
      background-color: var(--color-superficie-alt);
      color: var(--color-texto);
      text-decoration: none;
    }

    a.menu-enlace[aria-current="page"],
    a.menu-enlace.activo {
      background-color: var(--color-primario-suave);
      border-inline-start-color: var(--color-primario);
      color: var(--color-primario-700);
      font-weight: 600;
    }

    .menu-enlace.deshabilitado {
      opacity: 0.58;
      cursor: default;
    }

    .menu-sigla {
      display: inline-grid;
      place-content: center;
      inline-size: 2rem;
      block-size: 2rem;
      border-radius: var(--radio-sm);
      background-color: var(--color-superficie-alt);
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      font-weight: 700;
      flex-shrink: 0;
    }

    a.menu-enlace[aria-current="page"] .menu-sigla {
      background-color: var(--color-primario);
      color: #FFFFFF;
    }

    .menu-texto {
      display: flex;
      flex-direction: column;
      min-inline-size: 0;
    }

    .menu-etiqueta {
      font-size: var(--fs-sm);
      line-height: 1.25;
      white-space: nowrap;
      overflow: clip;
      text-overflow: ellipsis;
    }

    .menu-subtitulo {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
      white-space: nowrap;
      overflow: clip;
      text-overflow: ellipsis;
    }
  `,
})
export class SidebarComponent {
  private readonly authService = inject(AuthService);
  readonly colapsado = input<boolean>(false);
  readonly itemsVisibles = computed<readonly ItemMenu[]>(() =>
    filtrarMenuPorPermisos(MENU_NAVEGACION, this.authService.permisos())
  );
}
