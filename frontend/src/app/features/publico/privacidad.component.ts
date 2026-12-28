import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { APP_BRANDING } from '../../core/config/app-branding.config';

@Component({
  selector: 'app-privacidad',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="legal-pagina">
      <article class="panel-superficie legal-tarjeta" aria-labelledby="titulo-privacidad">
        <header class="legal-cabecera">
          <p class="legal-etiqueta">{{ branding.nombreComercial }} · Cumplimiento Legal</p>
          <h1 id="titulo-privacidad" class="legal-titulo">Política de Privacidad y Aviso de Cookies</h1>
          <p class="legal-subtitulo">
            Tratamiento de datos personales conforme a la Ley N.º 29733 (Ley de Protección de Datos Personales del Perú).
          </p>
        </header>

        <section class="legal-seccion">
          <h2>1. Finalidad del tratamiento de datos</h2>
          <p>
            Los datos personales proporcionados en los formularios de captación comercial (nombres, apellidos,
            correo electrónico, teléfono, empresa, cargo y consulta) se utilizan exclusivamente para atender solicitudes
            de información, elaborar cotizaciones, gestionar la relación comercial y prestar soporte postventa dentro
            de la instancia dedicada de {{ branding.nombreComercial }}.
          </p>
        </section>

        <section class="legal-seccion">
          <h2>2. Consentimiento y conservación</h2>
          <p>
            El envío del formulario de captación requiere la aceptación previa, libre, expresa e informada del titular.
            Cada consentimiento queda registrado con fecha y trazabilidad. Los datos se conservan únicamente durante
            la vigencia de la relación comercial o el plazo legal aplicable; cuando existan documentos históricos que
            impidan el borrado físico, se aplica anonimización irreversible.
          </p>
        </section>

        <section class="legal-seccion">
          <h2>3. Derechos ARCO (Acceso, Rectificación, Cancelación y Oposición)</h2>
          <p>
            El titular puede solicitar en cualquier momento el acceso, rectificación, actualización, cancelación u
            oposición respecto a sus datos personales comunicándose con el administrador responsable de la empresa
            operadora de esta instancia.
          </p>
        </section>

        <section class="legal-seccion" id="cookies">
          <h2>4. Aviso de Cookies</h2>
          <p>
            Esta aplicación utiliza únicamente una <strong>cookie técnica estrictamente necesaria</strong> de sesión
            (<code>yarinal_refresh_token</code>, configurada con atributos <code>HttpOnly</code>, <code>SameSite=Strict</code>
            y <code>Secure</code> en HTTPS) para renovar sesiones autenticadas de forma segura. No se utilizan cookies
            publicitarias ni de rastreo de terceros.
          </p>
        </section>

        <footer class="legal-pie">
          <a routerLink="/terminos" class="btn btn-secundario">Ver Términos y Condiciones</a>
          <a routerLink="/login" class="btn btn-primario">Ir a Iniciar Sesión</a>
        </footer>
      </article>
    </main>
  `,
  styles: `
    .legal-pagina {
      min-block-size: 100dvh;
      padding: var(--esp-6) var(--esp-4);
      background-color: var(--color-fondo);
      display: grid;
      place-items: start center;
    }

    .legal-tarjeta {
      inline-size: min(760px, 100%);
      padding: var(--esp-6);
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
    }

    .legal-etiqueta {
      margin: 0 0 var(--esp-1);
      font-size: var(--fs-xs);
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: var(--color-primario);
    }

    .legal-titulo {
      margin: 0;
      font-size: var(--fs-2xl);
    }

    .legal-subtitulo {
      margin: var(--esp-2) 0 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .legal-seccion h2 {
      margin: 0 0 var(--esp-2);
      font-size: var(--fs-base);
    }

    .legal-seccion p {
      margin: 0;
      font-size: var(--fs-sm);
      line-height: 1.6;
      color: var(--color-texto-2);
    }

    .legal-pie {
      display: flex;
      flex-wrap: wrap;
      justify-content: flex-end;
      gap: var(--esp-3);
      padding-block-start: var(--esp-4);
      border-block-start: 1px solid var(--color-borde);
    }
  `,
})
export class PrivacidadComponent {
  readonly branding = inject(APP_BRANDING);
}
