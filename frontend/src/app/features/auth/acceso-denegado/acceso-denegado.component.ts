import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-acceso-denegado',
  imports: [RouterLink, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="denegado-contenedor panel-superficie" aria-labelledby="titulo-403">
      <div class="denegado-cabecera">
        <span class="codigo-403" aria-hidden="true">403</span>
        <app-badge-estado texto="Acceso restringido por RBAC" variante="error" />
      </div>

      <h1 id="titulo-403" class="denegado-titulo">Acceso denegado a este recurso</h1>

      <p class="denegado-descripcion">
        @if (authService.ultimoAccesoDenegado(); as motivo) {
          {{ motivo.detalle }}
        } @else {
          Su cuenta autenticada no cuenta con el rol o permiso granular requerido para visualizar o modificar esta sección.
        }
      </p>

      @if (authService.usuarioActual(); as usuario) {
        <dl class="denegado-contexto">
          <div>
            <dt>Sesión activa</dt>
            <dd>{{ usuario.nombreCompleto }} (<code>{{ usuario.username }}</code>)</dd>
          </div>
          <div>
            <dt>Roles asignados</dt>
            <dd><code>{{ usuario.roles.join(', ') || 'Sin rol' }}</code></dd>
          </div>
          @if (authService.ultimoAccesoDenegado(); as motivo) {
            <div>
              <dt>Recurso solicitado</dt>
              <dd><code>{{ motivo.ruta }}</code></dd>
            </div>
          }
        </dl>
      }

      <div class="denegado-acciones">
        <a routerLink="/dashboard" class="btn btn-primario">Volver al Panel Operativo</a>
        <button type="button" class="btn btn-secundario" (click)="cambiarCuenta()">
          Cerrar sesión y cambiar de cuenta
        </button>
      </div>
    </section>
  `,
  styles: `
    .denegado-contenedor {
      max-inline-size: 640px;
      margin-block: var(--esp-8);
      margin-inline: auto;
      padding: var(--esp-6);
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .denegado-cabecera {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-3);
      flex-wrap: wrap;
    }

    .codigo-403 {
      font-family: var(--fuente-mono);
      font-size: var(--fs-2xl);
      font-weight: 800;
      color: var(--color-error);
      background-color: var(--color-error-suave);
      padding: 0.25rem 0.75rem;
      border-radius: var(--radio-md);
    }

    .denegado-titulo {
      margin: 0;
      font-size: var(--fs-xl);
    }

    .denegado-descripcion {
      margin: 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .denegado-contexto {
      margin: 0;
      padding: var(--esp-4);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      border: 1px solid var(--color-borde);
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
      gap: var(--esp-3);
    }

    .denegado-contexto dt {
      font-size: var(--fs-xs);
      font-weight: 600;
      color: var(--color-texto-3);
      margin-block-end: 0.15rem;
    }

    .denegado-contexto dd {
      margin: 0;
      font-size: var(--fs-sm);
      font-weight: 600;
      overflow-wrap: anywhere;
    }

    .denegado-acciones {
      display: flex;
      flex-wrap: wrap;
      gap: var(--esp-3);
      margin-block-start: var(--esp-2);
    }
  `,
})
export class AccesoDenegadoComponent {
  readonly authService = inject(AuthService);

  cambiarCuenta(): void {
    this.authService.logout(true);
  }
}
