import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type VarianteBadge = 'exito' | 'alerta' | 'error' | 'info' | 'neutro';

@Component({
  selector: 'app-badge-estado',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="badge" [class]="'badge badge-' + variante()">
      <span class="punto" aria-hidden="true"></span>
      {{ texto() }}
    </span>
  `,
  styles: `
    .badge {
      display: inline-flex;
      align-items: safe center;
      gap: var(--esp-2);
      padding-block: 0.2rem;
      padding-inline: var(--esp-3);
      border-radius: var(--radio-pill);
      font-size: var(--fs-xs);
      font-weight: 600;
      letter-spacing: 0.01em;
      white-space: nowrap;
      border: 1px solid transparent;
    }

    .punto {
      inline-size: 0.45rem;
      block-size: 0.45rem;
      border-radius: 50%;
      background-color: currentColor;
    }

    .badge-exito {
      background-color: var(--color-exito-suave);
      color: #15803D;
      border-color: #86EFAC;
    }

    .badge-alerta {
      background-color: var(--color-alerta-suave);
      color: #B45309;
      border-color: #FCD34D;
    }

    .badge-error {
      background-color: var(--color-error-suave);
      color: #B91C1C;
      border-color: #FCA5A5;
    }

    .badge-info {
      background-color: var(--color-info-suave);
      color: #1D4ED8;
      border-color: #93C5FD;
    }

    .badge-neutro {
      background-color: var(--color-superficie-alt);
      color: var(--color-texto-2);
      border-color: var(--color-borde-fuerte);
    }
  `,
})
export class BadgeEstadoComponent {
  readonly texto = input.required<string>();
  readonly variante = input<VarianteBadge>('neutro');
}
