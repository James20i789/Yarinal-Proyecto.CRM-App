import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { APP_BRANDING } from '../../../core/config/app-branding.config';
import { extraerMensajeError } from '../../../core/models/api.models';
import { LeadPublicoRequest, LeadPublicoResponse } from '../../../core/models/lead.models';
import { LeadApiService } from '../../../core/services/lead-api.service';

@Component({
  selector: 'app-formulario-publico-lead',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="publico-pagina">
      <section class="panel-superficie publico-tarjeta" aria-labelledby="titulo-captacion">
        <header class="publico-cabecera">
          <p class="marca-tag">{{ branding.nombreComercial }}</p>
          <h1 id="titulo-captacion" class="publico-titulo">Solicite información comercial</h1>
          <p class="publico-subtitulo">
            Complete sus datos y un asesor especializado se pondrá en contacto con usted.
          </p>
        </header>

        @if (respuestaExitosa(); as ok) {
          <div class="alerta-banner alerta-exito" role="status">
            <strong>{{ ok.mensaje }}</strong>
            <div>Referencia de solicitud: <code>#{{ ok.referenciaId }}</code></div>
          </div>
          <button type="button" class="btn btn-secundario" (click)="reiniciarFormulario()">
            Enviar otra consulta
          </button>
        } @else {
          @if (mensajeError()) {
            <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
          }

          <form [formGroup]="formPublico" (ngSubmit)="enviarSolicitud()" class="publico-form">
            <!-- Campo honeypot antispam oculto visualmente -->
            <div class="campo-honeypot" aria-hidden="true">
              <label for="pub-website">No completar este campo</label>
              <input id="pub-website" type="text" tabindex="-1" autocomplete="off" formControlName="sitioWebOculto" />
            </div>

            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="pub-nombres">Nombres *</label>
                <input id="pub-nombres" class="control-input" formControlName="nombres" autocomplete="given-name" />
              </div>
              <div class="campo-formulario">
                <label for="pub-apellidos">Apellidos *</label>
                <input id="pub-apellidos" class="control-input" formControlName="apellidos" autocomplete="family-name" />
              </div>
              <div class="campo-formulario">
                <label for="pub-email">Correo electrónico</label>
                <input id="pub-email" type="email" class="control-input" formControlName="email" autocomplete="email" />
              </div>
              <div class="campo-formulario">
                <label for="pub-telefono">Teléfono / WhatsApp</label>
                <input id="pub-telefono" class="control-input" formControlName="telefono" autocomplete="tel" />
              </div>
              <div class="campo-formulario">
                <label for="pub-empresa">Empresa</label>
                <input id="pub-empresa" class="control-input" formControlName="empresaNombre" autocomplete="organization" />
              </div>
              <div class="campo-formulario">
                <label for="pub-cargo">Cargo</label>
                <input id="pub-cargo" class="control-input" formControlName="cargo" autocomplete="organization-title" />
              </div>
            </div>

            <div class="campo-formulario">
              <label for="pub-notas">¿En qué podemos ayudarle?</label>
              <textarea id="pub-notas" rows="3" class="control-input" formControlName="notas"></textarea>
            </div>

            @if (utmSource() || utmMedium() || utmCampaign()) {
              <p class="ayuda-campo">
                Atribución detectada:
                <code>{{ utmSource() || 'direct' }} / {{ utmMedium() || 'web' }} / {{ utmCampaign() || 'organico' }}</code>
              </p>
            }

            <div class="campo-consentimiento">
              <label class="check-consentimiento">
                <input id="pub-privacidad" type="checkbox" formControlName="aceptaPrivacidad" />
                <span>
                  Autorizo el tratamiento de mis datos personales para atender esta consulta comercial conforme a la
                  <a routerLink="/privacidad" target="_blank" rel="noopener">Política de Privacidad y Cookies (Ley N.º 29733)</a>
                  y acepto los
                  <a routerLink="/terminos" target="_blank" rel="noopener">Términos y Condiciones</a>. *
                </span>
              </label>
            </div>

            <button type="submit" class="btn btn-primario" [disabled]="enviando() || formPublico.invalid">
              {{ enviando() ? 'Enviando solicitud...' : 'Enviar solicitud' }}
            </button>
          </form>
        }

        <details class="bloque-embed">
          <summary>Código HTML para embeber este formulario (<code>&lt;iframe&gt;</code>)</summary>
          <pre class="codigo-embed"><code>{{ codigoIframe() }}</code></pre>
        </details>
      </section>
    </main>
  `,
  styles: `
    .publico-pagina {
      min-block-size: 100dvh;
      padding: var(--esp-6) var(--esp-4);
      background-color: var(--color-fondo);
      display: grid;
      place-items: center;
    }

    .publico-tarjeta {
      inline-size: min(640px, 100%);
      padding: var(--esp-6);
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .marca-tag {
      margin: 0 0 var(--esp-1);
      font-size: var(--fs-xs);
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.06em;
      color: var(--color-primario);
    }

    .publico-titulo {
      margin: 0;
      font-size: var(--fs-2xl);
    }

    .publico-subtitulo {
      margin: var(--esp-1) 0 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .publico-form {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .grilla-dos {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: var(--esp-3);
    }

    .campo-honeypot {
      position: absolute;
      inset-inline-start: -9999px;
      inline-size: 1px;
      block-size: 1px;
      overflow: hidden;
    }

    .campo-consentimiento {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-superficie-alt);
      font-size: var(--fs-xs);
      line-height: 1.5;
      color: var(--color-texto-2);
    }

    .check-consentimiento {
      display: flex;
      align-items: flex-start;
      gap: var(--esp-2);
      cursor: pointer;
    }

    .check-consentimiento input {
      margin-block-start: 0.2rem;
    }

    .bloque-embed {
      margin-block-start: var(--esp-2);
      padding-block-start: var(--esp-3);
      border-block-start: 1px solid var(--color-borde);
      font-size: var(--fs-xs);
    }

    .codigo-embed {
      margin: var(--esp-2) 0 0;
      padding: var(--esp-3);
      border-radius: var(--radio-md);
      background-color: var(--color-superficie-alt);
      overflow-x: auto;
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
    }
  `,
})
export class FormularioPublicoLeadComponent implements OnInit {
  private readonly leadApi = inject(LeadApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly branding = inject(APP_BRANDING);

  readonly utmSource = signal<string | null>(null);
  readonly utmMedium = signal<string | null>(null);
  readonly utmCampaign = signal<string | null>(null);
  readonly equipoId = signal<number | null>(null);

  readonly enviando = signal(false);
  readonly mensajeError = signal('');
  readonly respuestaExitosa = signal<LeadPublicoResponse | null>(null);

  readonly codigoIframe = computed(() => {
    const origen = typeof window !== 'undefined' ? window.location.origin : 'https://crm.yarinal.pe';
    const params = new URLSearchParams();
    if (this.utmSource()) params.set('utm_source', this.utmSource() ?? '');
    if (this.utmMedium()) params.set('utm_medium', this.utmMedium() ?? '');
    if (this.utmCampaign()) params.set('utm_campaign', this.utmCampaign() ?? '');
    if (this.equipoId() !== null) params.set('equipoId', String(this.equipoId()));
    const query = params.toString() ? `?${params.toString()}` : '';
    return `<iframe src="${origen}/captacion-publica${query}" width="100%" height="680" style="border:0;" title="Formulario de contacto ${this.branding.nombreComercial}"></iframe>`;
  });

  readonly formPublico = this.fb.group({
    nombres: ['', [Validators.required, Validators.maxLength(120)]],
    apellidos: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.email, Validators.maxLength(160)]],
    telefono: ['', [Validators.maxLength(30)]],
    empresaNombre: ['', [Validators.maxLength(180)]],
    cargo: ['', [Validators.maxLength(120)]],
    notas: ['', [Validators.maxLength(2000)]],
    sitioWebOculto: [''],
    aceptaPrivacidad: [false, [Validators.requiredTrue]],
  });

  ngOnInit(): void {
    const qp = this.route.snapshot.queryParamMap;
    this.utmSource.set(qp.get('utm_source')?.trim() || null);
    this.utmMedium.set(qp.get('utm_medium')?.trim() || null);
    this.utmCampaign.set(qp.get('utm_campaign')?.trim() || null);
    const eq = qp.get('equipoId');
    this.equipoId.set(eq && !Number.isNaN(Number(eq)) ? Number(eq) : null);
  }

  enviarSolicitud(): void {
    if (this.formPublico.invalid) {
      this.formPublico.markAllAsTouched();
      return;
    }
    const v = this.formPublico.getRawValue();
    const payload: LeadPublicoRequest = {
      nombres: v.nombres.trim(),
      apellidos: v.apellidos.trim(),
      email: v.email.trim() || null,
      telefono: v.telefono.trim() || null,
      empresaNombre: v.empresaNombre.trim() || null,
      cargo: v.cargo.trim() || null,
      utmSource: this.utmSource(),
      utmMedium: this.utmMedium(),
      utmCampaign: this.utmCampaign(),
      notas: v.notas.trim() || null,
      equipoId: this.equipoId(),
      sitioWebOculto: v.sitioWebOculto || null,
    };

    this.enviando.set(true);
    this.mensajeError.set('');
    this.leadApi
      .enviarFormularioPublico(payload)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.enviando.set(false);
          this.respuestaExitosa.set(res);
        },
        error: (err) => {
          this.enviando.set(false);
          if (err instanceof HttpErrorResponse && err.status === 429) {
            const segs =
              typeof err.error === 'object' && err.error !== null && 'reintentarEnSegundos' in err.error
                ? Number((err.error as { reintentarEnSegundos?: number }).reintentarEnSegundos ?? 60)
                : 60;
            this.mensajeError.set(
              `Has superado el límite de envíos permitidos. Intenta nuevamente en ${segs} segundos.`
            );
            return;
          }
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo enviar tu solicitud.'));
        },
      });
  }

  reiniciarFormulario(): void {
    this.respuestaExitosa.set(null);
    this.mensajeError.set('');
    this.formPublico.reset({
      nombres: '',
      apellidos: '',
      email: '',
      telefono: '',
      empresaNombre: '',
      cargo: '',
      notas: '',
      sitioWebOculto: '',
      aceptaPrivacidad: false,
    });
  }
}
