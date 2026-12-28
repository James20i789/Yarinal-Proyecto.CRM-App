import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { APP_BRANDING } from '../../core/config/app-branding.config';

@Component({
  selector: 'app-no-encontrado',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="error-escenario">
      <section class="panel-superficie error-tarjeta" aria-labelledby="titulo-404">
        <p class="error-codigo">Error 404</p>
        <h1 id="titulo-404" class="error-titulo">Página no encontrada</h1>
        <p class="error-detalle">
          La ruta solicitada no existe o ha sido movida dentro de {{ branding.nombreComercial }}.
        </p>

        <div class="error-acciones">
          @if (authService.estaAutenticado()) {
            <a routerLink="/dashboard" class="btn btn-primario">Volver al Panel Operativo</a>
          } @else {
            <a routerLink="/login" class="btn btn-primario">Ir a Iniciar Sesión</a>
            <a routerLink="/captacion-publica" class="btn btn-secundario">Solicitar Información</a>
          }
        </div>
      </section>
    </main>
  `,
  styles: `
    .error-escenario {
      min-block-size: 100dvh;
      display: grid;
      place-items: center;
      padding: var(--esp-5);
      background-color: var(--color-fondo);
    }

    .error-tarjeta {
      inline-size: min(460px, 100%);
      padding: var(--esp-6);
      text-align: center;
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .error-codigo {
      margin: 0;
      font-family: var(--fuente-mono);
      font-size: var(--fs-sm);
      font-weight: 700;
      color: var(--color-primario);
      text-transform: uppercase;
    }

    .error-titulo {
      margin: 0;
      font-size: var(--fs-2xl);
    }

    .error-detalle {
      margin: 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .error-acciones {
      margin-block-start: var(--esp-3);
      display: flex;
      justify-content: center;
      flex-wrap: wrap;
      gap: var(--esp-3);
    }
  `,
})
export class NoEncontradoComponent {
  readonly authService = inject(AuthService);
  readonly branding = inject(APP_BRANDING);
}
