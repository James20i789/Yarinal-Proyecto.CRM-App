import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from '../navbar/navbar.component';
import { SidebarComponent } from '../sidebar/sidebar.component';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, NavbarComponent, SidebarComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="shell-grid">
      <div class="area-navbar">
        <app-navbar
          [sidebarColapsado]="sidebarColapsado()"
          (alternarSidebar)="alternarSidebar()"
        />
      </div>

      <div class="area-sidebar">
        <app-sidebar [colapsado]="sidebarColapsado()" />
      </div>

      <main class="area-contenido">
        <router-outlet />
      </main>
    </div>
  `,
  styles: `
    .shell-grid {
      display: grid;
      min-block-size: 100dvh;
      grid-template-rows: var(--altura-navbar) 1fr;
      grid-template-columns: auto minmax(0, 1fr);
      grid-template-areas:
        "navbar  navbar"
        "sidebar contenido";
    }

    .area-navbar {
      grid-area: navbar;
      position: sticky;
      inset-block-start: 0;
      z-index: var(--z-dropdown);
    }

    .area-sidebar {
      grid-area: sidebar;
    }

    .area-contenido {
      grid-area: contenido;
      container: area-trabajo / inline-size;
      padding: var(--esp-6);
      min-inline-size: 0;
    }

    @media (max-width: 768px) {
      .area-contenido {
        padding: var(--esp-4);
      }
    }
  `,
})
export class ShellComponent {
  readonly sidebarColapsado = signal<boolean>(false);

  alternarSidebar(): void {
    this.sidebarColapsado.update((actual) => !actual);
  }
}
