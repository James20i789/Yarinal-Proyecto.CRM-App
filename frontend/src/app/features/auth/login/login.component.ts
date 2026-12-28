import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { APP_BRANDING } from '../../../core/config/app-branding.config';
import { extraerMensajeError, extraerProblemDetail } from '../../../core/models/api.models';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, DatePipe, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="login-escenario">
      <section class="login-tarjeta panel-superficie" aria-labelledby="titulo-login">
        <header class="login-encabezado">
          <div class="login-marca">
            <span class="login-logo" aria-hidden="true">Y</span>
            <div>
              <p class="login-submarca">CRM · Inventario · Ventas · Cobranza</p>
              <h1 id="titulo-login" class="login-titulo">{{ branding.nombreComercial }}</h1>
            </div>
          </div>
          <p class="login-instruccion">
            Ingrese con su cuenta corporativa para acceder a sus módulos autorizados.
          </p>
        </header>

        @if (mensajeError()) {
          <div class="alerta-banner alerta-error" role="alert">
            <strong>{{ cuentaBloqueadaHasta() ? 'Cuenta bloqueada temporalmente:' : 'No se pudo iniciar sesión:' }}</strong>
            <span> {{ mensajeError() }}</span>
            @if (cuentaBloqueadaHasta(); as hasta) {
              <div class="bloqueo-detalle">
                Desbloqueo automático estimado: <strong>{{ hasta | date:'yyyy-MM-dd HH:mm:ss' }}</strong>
              </div>
            }
          </div>
        }

        <form [formGroup]="formulario" (ngSubmit)="enviar()" class="login-form" novalidate>
          <div class="campo-form">
            <label for="login-username">Usuario</label>
            <input
              id="login-username"
              name="username"
              type="text"
              class="control-input"
              formControlName="username"
              autocomplete="username"
              spellcheck="false"
              autocapitalize="none"
              enterkeyhint="next"
              required
              [attr.aria-invalid]="campoInvalido('username')"
            />
            @if (campoInvalido('username')) {
              <p class="error-campo">Ingrese su nombre de usuario.</p>
            }
          </div>

          <div class="campo-form">
            <label for="login-password">Contraseña</label>
            <div class="grupo-password">
              <input
                id="login-password"
                name="password"
                [type]="mostrarPassword() ? 'text' : 'password'"
                class="control-input"
                formControlName="password"
                autocomplete="current-password"
                enterkeyhint="done"
                required
                [attr.aria-invalid]="campoInvalido('password')"
              />
              <button
                type="button"
                class="btn btn-secundario btn-toggle-clave"
                [attr.aria-pressed]="mostrarPassword()"
                [attr.aria-label]="mostrarPassword() ? 'Ocultar contraseña' : 'Mostrar contraseña'"
                (click)="alternarVisibilidadPassword()"
              >
                {{ mostrarPassword() ? 'Ocultar' : 'Mostrar' }}
              </button>
            </div>
            @if (campoInvalido('password')) {
              <p class="error-campo">Ingrese su contraseña.</p>
            }
          </div>

          <button type="submit" class="btn btn-primario btn-ingresar" [disabled]="autenticando()">
            {{ autenticando() ? 'Autenticando...' : 'Iniciar sesión' }}
          </button>
        </form>

        <footer class="login-pie">
          <span>Seguridad JWT HS256 + cookie técnica HttpOnly · Bloqueo automático tras 5 intentos fallidos.</span>
          <nav class="login-enlaces-legales" aria-label="Información legal">
            <a routerLink="/privacidad">Privacidad y Cookies</a>
            <span aria-hidden="true">·</span>
            <a routerLink="/terminos">Términos y Condiciones</a>
          </nav>
        </footer>
      </section>
    </main>
  `,
  styles: `
    .login-escenario {
      min-block-size: 100dvh;
      display: grid;
      place-items: center;
      padding: var(--esp-5);
      background:
        radial-gradient(circle at 15% 15%, var(--color-primario-suave), transparent 40%),
        var(--color-fondo);
    }

    .login-tarjeta {
      inline-size: min(440px, 100%);
      padding: var(--esp-6);
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
      box-shadow: var(--sombra-md);
    }

    .login-encabezado {
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .login-marca {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
    }

    .login-logo {
      display: inline-grid;
      place-content: center;
      inline-size: 2.75rem;
      block-size: 2.75rem;
      border-radius: var(--radio-md);
      background-color: var(--color-primario);
      color: #FFFFFF;
      font-size: var(--fs-xl);
      font-weight: 800;
      flex-shrink: 0;
    }

    .login-submarca {
      margin: 0;
      font-size: var(--fs-xs);
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: var(--color-primario);
    }

    .login-titulo {
      margin: 0;
      font-size: var(--fs-xl);
      line-height: 1.2;
    }

    .login-instruccion {
      margin: 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
    }

    .login-form {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .grupo-password {
      display: flex;
      gap: var(--esp-2);
    }

    .btn-toggle-clave {
      flex-shrink: 0;
    }

    .btn-ingresar {
      inline-size: 100%;
      padding-block: 0.65rem;
    }

    .bloqueo-detalle {
      margin-block-start: var(--esp-1);
      font-size: var(--fs-xs);
    }

    .login-pie {
      padding-block-start: var(--esp-3);
      border-block-start: 1px solid var(--color-borde);
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
      text-align: center;
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .login-enlaces-legales {
      display: flex;
      justify-content: center;
      align-items: center;
      gap: var(--esp-2);
    }
  `,
})
export class LoginComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly branding = inject(APP_BRANDING);
  readonly returnUrl = input<string | undefined>(undefined);

  readonly mostrarPassword = signal<boolean>(false);
  readonly autenticando = signal<boolean>(false);
  readonly mensajeError = signal<string>('');
  readonly cuentaBloqueadaHasta = signal<string | null>(null);

  readonly formulario = this.fb.group({
    username: ['', [Validators.required, Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.maxLength(100)]],
  });

  alternarVisibilidadPassword(): void {
    this.mostrarPassword.update((v) => !v);
  }

  campoInvalido(nombre: 'username' | 'password'): boolean {
    const control = this.formulario.controls[nombre];
    return control.invalid && (control.touched || control.dirty);
  }

  enviar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    this.autenticando.set(true);
    this.mensajeError.set('');
    this.cuentaBloqueadaHasta.set(null);

    const { username, password } = this.formulario.getRawValue();

    this.authService
      .login({ username: username.trim(), password })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.autenticando.set(false);
          const destino = this.returnUrl();
          const urlSegura = this.authService.esRutaInternaSegura(destino) ? destino : '/dashboard';
          void this.router.navigateByUrl(urlSegura);
        },
        error: (err: unknown) => {
          this.autenticando.set(false);
          const problem = extraerProblemDetail(err);
          this.cuentaBloqueadaHasta.set(problem?.bloqueadoHasta ?? null);
          this.mensajeError.set(
            extraerMensajeError(
              err,
              'No se pudo conectar con el servidor de autenticación. Verifique que el backend esté activo.'
            )
          );
        },
      });
  }
}
