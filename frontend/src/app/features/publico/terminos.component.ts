import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { APP_BRANDING } from '../../core/config/app-branding.config';

@Component({
  selector: 'app-terminos',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="legal-pagina">
      <article class="panel-superficie legal-tarjeta" aria-labelledby="titulo-terminos">
        <header class="legal-cabecera">
          <p class="legal-etiqueta">{{ branding.nombreComercial }} · Condiciones de Uso</p>
          <h1 id="titulo-terminos" class="legal-titulo">Términos y Condiciones de Uso</h1>
          <p class="legal-subtitulo">
            Condiciones generales aplicables al uso de la plataforma CRM, inventario, ventas y cobranza.
          </p>
        </header>

        <section class="legal-seccion">
          <h2>1. Alcance funcional de la plataforma</h2>
          <p>
            {{ branding.nombreComercial }} opera como una instancia dedicada (<em>single-tenant</em>) para la gestión
            comercial, inventario, compras, pedidos, cuentas por cobrar y postventa. Los comprobantes generados por el
            módulo de facturación constituyen <strong>comprobantes internos de control operativo y no sustituyen la
            emisión de comprobantes electrónicos oficiales ante SUNAT</strong>.
          </p>
        </section>

        <section class="legal-seccion">
          <h2>2. Acceso autorizado y cuentas de usuario</h2>
          <p>
            El acceso a los módulos internos es personal e intransferible, controlado mediante credenciales individuales
            y roles RBAC. El sistema registra eventos de auditoría y bloquea temporalmente las cuentas tras intentos
            fallidos reiterados para proteger la integridad de los datos.
          </p>
        </section>

        <section class="legal-seccion">
          <h2>3. Responsabilidades y respaldos</h2>
          <p>
            La empresa operadora de la instancia es responsable de la administración de sus usuarios, permisos,
            respaldos periódicos cifrados y del uso legítimo de la información comercial registrada conforme a la
            normativa vigente.
          </p>
        </section>

        <footer class="legal-pie">
          <a routerLink="/privacidad" class="btn btn-secundario">Ver Política de Privacidad y Cookies</a>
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
export class TerminosComponent {
  readonly branding = inject(APP_BRANDING);
}
