import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-kpi-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <article class="kpi-card panel-superficie">
      <header class="kpi-encabezado">
        <span class="kpi-etiqueta">{{ etiqueta() }}</span>
      </header>
      <div class="kpi-valor">{{ valor() }}</div>
      @if (detalle()) {
        <p class="kpi-detalle">{{ detalle() }}</p>
      }
    </article>
  `,
  styles: `
    .kpi-card {
      display: grid;
      grid-template-rows: auto auto 1fr;
      gap: var(--esp-2);
      padding: var(--esp-5);
      block-size: 100%;
    }

    .kpi-encabezado {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .kpi-etiqueta {
      font-size: var(--fs-xs);
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: var(--color-texto-2);
    }

    .kpi-valor {
      font-size: var(--fs-2xl);
      font-weight: 700;
      color: var(--color-texto);
      line-height: 1.2;
      min-inline-size: 0;
      overflow-wrap: anywhere;
    }

    .kpi-detalle {
      margin: 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-3);
      align-self: end;
    }
  `,
})
export class KpiCardComponent {
  readonly etiqueta = input.required<string>();
  readonly valor = input.required<string>();
  readonly detalle = input<string>('');
}
