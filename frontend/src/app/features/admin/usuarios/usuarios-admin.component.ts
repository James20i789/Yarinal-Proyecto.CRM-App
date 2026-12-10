import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { RolItem, UsuarioAdmin } from '../../../core/models/admin.models';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import { AdminApiService } from '../../../core/services/admin-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-usuarios-admin',
  imports: [ReactiveFormsModule, DatePipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-usuarios">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="panel-superficie">
        <form [formGroup]="filtroForm" (ngSubmit)="buscarDesdeInicio()" class="barra-filtros">
          <div class="campo-form campo-crece">
            <label for="filtro-usr-q">Buscar usuario</label>
            <input
              id="filtro-usr-q"
              type="search"
              class="control-input"
              formControlName="q"
              placeholder="Nombre, username o correo..."
            />
          </div>

          <div class="campo-form">
            <label for="filtro-usr-rol">Rol</label>
            <select id="filtro-usr-rol" class="control-input" formControlName="rol">
              <option value="">Todos los roles</option>
              @for (r of rolesDisponibles(); track r.codigo) {
                <option [value]="r.codigo">{{ r.codigo }}</option>
              }
            </select>
          </div>

          <div class="campo-form">
            <label for="filtro-usr-activo">Estado</label>
            <select id="filtro-usr-activo" class="control-input" formControlName="activo">
              <option value="">Todos</option>
              <option value="true">Activos</option>
              <option value="false">Inactivos</option>
            </select>
          </div>

          <div class="acciones-celda">
            <button type="submit" class="btn btn-secundario">Filtrar</button>
            <button type="button" class="btn btn-secundario" (click)="limpiarFiltros()">Limpiar</button>
            @if (puedeCrear()) {
              <button type="button" class="btn btn-primario" (click)="abrirModalCrear()">
                + Nuevo usuario
              </button>
            }
          </div>
        </form>

        <div
          tabindex="0"
          role="region"
          aria-label="Listado paginado de usuarios"
          class="tabla-contenedor"
        >
          @if (cargando()) {
            <p class="estado-vacio" role="status">Cargando usuarios...</p>
          } @else if (usuarios().length === 0) {
            <p class="estado-vacio">No se encontraron usuarios con los criterios aplicados.</p>
          } @else {
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th scope="col">Usuario</th>
                  <th scope="col">Correo</th>
                  <th scope="col">Roles</th>
                  <th scope="col">Estado</th>
                  <th scope="col">Último acceso</th>
                  @if (puedeEditar()) {
                    <th scope="col">Acciones</th>
                  }
                </tr>
              </thead>
              <tbody>
                @for (u of usuarios(); track u.id) {
                  <tr>
                    <td>
                      <div class="celda-principal">{{ u.nombreCompleto }}</div>
                      <div class="celda-sub"><code>{{ u.username }}</code></div>
                    </td>
                    <td>{{ u.email }}</td>
                    <td>
                      <div class="acciones-celda">
                        @for (rol of u.roles; track rol) {
                          <app-badge-estado [texto]="rol" variante="info" />
                        }
                      </div>
                    </td>
                    <td>
                      @if (estaBloqueado(u)) {
                        <app-badge-estado texto="Bloqueado" variante="error" />
                      } @else if (u.activo) {
                        <app-badge-estado texto="Activo" variante="exito" />
                      } @else {
                        <app-badge-estado texto="Inactivo" variante="neutro" />
                      }
                    </td>
                    <td>
                      {{ u.ultimoAcceso ? (u.ultimoAcceso | date:'yyyy-MM-dd HH:mm') : 'Sin ingresos' }}
                    </td>
                    @if (puedeEditar()) {
                      <td>
                        <div class="acciones-celda">
                          <button
                            type="button"
                            class="btn btn-secundario btn-sm"
                            (click)="abrirModalEditar(u)"
                          >
                            Editar
                          </button>
                          <button
                            type="button"
                            class="btn btn-secundario btn-sm"
                            (click)="abrirModalPassword(u)"
                          >
                            Clave
                          </button>
                          @if (u.intentosFallidos > 0 || estaBloqueado(u)) {
                            <button
                              type="button"
                              class="btn btn-primario btn-sm"
                              (click)="desbloquear(u)"
                            >
                              Desbloquear
                            </button>
                          }
                        </div>
                      </td>
                    }
                  </tr>
                }
              </tbody>
            </table>
          }
        </div>

        @if (paginaActual(); as pag) {
          <div class="paginador">
            <span>
              Página {{ pag.page + 1 }} de {{ pag.totalPages || 1 }} · Total: {{ pag.totalElements }} usuarios
            </span>
            <div class="paginador-controles">
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                [disabled]="pag.first || cargando()"
                (click)="irAPagina(pag.page - 1)"
              >
                Anterior
              </button>
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                [disabled]="pag.last || cargando()"
                (click)="irAPagina(pag.page + 1)"
              >
                Siguiente
              </button>
            </div>
          </div>
        }
      </div>

      <!-- Dialogo nativo Crear / Editar Usuario -->
      <dialog #dialogoUsuario class="modal-nativo" aria-labelledby="titulo-modal-usuario">
        <div class="modal-cabecera">
          <h1 id="titulo-modal-usuario" class="modal-titulo">
            {{ usuarioEnEdicion() ? 'Editar usuario' : 'Registrar nuevo usuario' }}
          </h1>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDialogoUsuario()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="usuarioForm" (ngSubmit)="guardarUsuario()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }

            <div class="grilla-form">
              <div class="campo-form">
                <label for="usr-username">Username</label>
                <input
                  id="usr-username"
                  type="text"
                  class="control-input"
                  formControlName="username"
                  [readonly]="usuarioEnEdicion() !== null"
                  spellcheck="false"
                  autocapitalize="none"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="usr-email">Correo electrónico</label>
                <input
                  id="usr-email"
                  type="email"
                  class="control-input"
                  formControlName="email"
                  autocomplete="email"
                  spellcheck="false"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="usr-nombre">Nombre completo</label>
                <input
                  id="usr-nombre"
                  type="text"
                  class="control-input"
                  formControlName="nombreCompleto"
                  autocomplete="name"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="usr-telefono">Teléfono (opcional)</label>
                <input
                  id="usr-telefono"
                  type="tel"
                  class="control-input"
                  formControlName="telefono"
                  autocomplete="tel"
                />
              </div>

              @if (!usuarioEnEdicion()) {
                <div class="campo-form">
                  <label for="usr-password">Contraseña inicial (mín. 8 caracteres)</label>
                  <input
                    id="usr-password"
                    type="password"
                    class="control-input"
                    formControlName="password"
                    autocomplete="new-password"
                    required
                  />
                </div>
              }
            </div>

            <label class="check-linea">
              <input type="checkbox" formControlName="activo" />
              <span>Cuenta activa para iniciar sesión</span>
            </label>

            <fieldset class="grupo-roles">
              <legend class="etiqueta-campo">Roles asignados (seleccione al menos uno)</legend>
              <div class="lista-checks">
                @for (rol of rolesDisponibles(); track rol.codigo) {
                  <label class="check-linea">
                    <input
                      type="checkbox"
                      [checked]="rolesSeleccionados().includes(rol.codigo)"
                      (change)="alternarRol(rol.codigo)"
                    />
                    <span><strong>{{ rol.codigo }}</strong> · {{ rol.nombre }}</span>
                  </label>
                }
              </div>
            </fieldset>
          </div>

          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarDialogoUsuario()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar usuario' }}
            </button>
          </div>
        </form>
      </dialog>

      <!-- Dialogo nativo Restablecer Contrasena -->
      <dialog #dialogoPassword class="modal-nativo" aria-labelledby="titulo-modal-clave">
        <div class="modal-cabecera">
          <h1 id="titulo-modal-clave" class="modal-titulo">
            Restablecer contraseña · {{ usuarioParaPassword()?.username }}
          </h1>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDialogoPassword()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="passwordForm" (ngSubmit)="guardarNuevoPassword()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="campo-form">
              <label for="usr-nueva-clave">Nueva contraseña (mínimo 8 caracteres)</label>
              <input
                id="usr-nueva-clave"
                type="password"
                class="control-input"
                formControlName="nuevoPassword"
                autocomplete="new-password"
                required
              />
              <p class="ayuda-campo">
                Al guardar se revocarán todas las sesiones activas y se desbloqueará la cuenta.
              </p>
            </div>
          </div>

          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarDialogoPassword()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Actualizando...' : 'Actualizar contraseña' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-usuarios {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .campo-crece {
      flex: 1 1 240px;
    }

    .celda-principal {
      font-weight: 600;
      color: var(--color-texto);
    }

    .celda-sub {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .grupo-roles {
      margin: 0;
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
    }

    .lista-checks {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: var(--esp-2);
      margin-block-start: var(--esp-2);
    }
  `,
})
export class UsuariosAdminComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoUsuarioRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoUsuario');
  private readonly dialogoPasswordRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoPassword');

  readonly puedeCrear = computed(() => this.authService.tienePermiso('ADMIN:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('ADMIN:EDITAR'));

  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly mensajeError = signal<string>('');
  readonly mensajeExito = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly rolesDisponibles = signal<readonly RolItem[]>([]);
  readonly paginaActual = signal<PageResponse<UsuarioAdmin> | null>(null);
  readonly usuarios = computed(() => this.paginaActual()?.content ?? []);

  readonly usuarioEnEdicion = signal<UsuarioAdmin | null>(null);
  readonly usuarioParaPassword = signal<UsuarioAdmin | null>(null);
  readonly rolesSeleccionados = signal<readonly string[]>(['VENDEDOR']);

  readonly filtroForm = this.fb.group({
    q: [''],
    rol: [''],
    activo: [''],
  });

  readonly usuarioForm = this.fb.group({
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    nombreCompleto: ['', [Validators.required, Validators.maxLength(150)]],
    telefono: [''],
    password: [''],
    activo: [true],
  });

  readonly passwordForm = this.fb.group({
    nuevoPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.cargarRoles();
    this.cargarUsuarios(0);
  }

  estaBloqueado(usuario: UsuarioAdmin): boolean {
    if (!usuario.bloqueadoHasta) {
      return false;
    }
    return Date.parse(usuario.bloqueadoHasta) > Date.now();
  }

  buscarDesdeInicio(): void {
    this.cargarUsuarios(0);
  }

  limpiarFiltros(): void {
    this.filtroForm.reset({ q: '', rol: '', activo: '' });
    this.cargarUsuarios(0);
  }

  irAPagina(pagina: number): void {
    this.cargarUsuarios(pagina);
  }

  abrirModalCrear(): void {
    this.usuarioEnEdicion.set(null);
    this.errorModal.set('');
    this.rolesSeleccionados.set(['VENDEDOR']);
    this.usuarioForm.reset({
      username: '',
      email: '',
      nombreCompleto: '',
      telefono: '',
      password: '',
      activo: true,
    });
    this.mostrarDialogo(this.dialogoUsuarioRef()?.nativeElement);
  }

  abrirModalEditar(usuario: UsuarioAdmin): void {
    this.usuarioEnEdicion.set(usuario);
    this.errorModal.set('');
    this.rolesSeleccionados.set([...usuario.roles]);
    this.usuarioForm.reset({
      username: usuario.username,
      email: usuario.email,
      nombreCompleto: usuario.nombreCompleto,
      telefono: usuario.telefono ?? '',
      password: '',
      activo: usuario.activo,
    });
    this.mostrarDialogo(this.dialogoUsuarioRef()?.nativeElement);
  }

  cerrarDialogoUsuario(): void {
    this.ocultarDialogo(this.dialogoUsuarioRef()?.nativeElement);
  }

  alternarRol(codigo: string): void {
    const actuales = new Set(this.rolesSeleccionados());
    if (actuales.has(codigo)) {
      actuales.delete(codigo);
    } else {
      actuales.add(codigo);
    }
    this.rolesSeleccionados.set([...actuales]);
  }

  guardarUsuario(): void {
    const edicion = this.usuarioEnEdicion();
    const valores = this.usuarioForm.getRawValue();

    if (this.usuarioForm.invalid) {
      this.errorModal.set('Complete correctamente los campos obligatorios.');
      return;
    }
    if (!edicion && valores.password.trim().length < 8) {
      this.errorModal.set('La contraseña inicial debe tener al menos 8 caracteres.');
      return;
    }
    if (this.rolesSeleccionados().length === 0) {
      this.errorModal.set('Debe asignar al menos un rol al usuario.');
      return;
    }

    this.guardando.set(true);
    this.errorModal.set('');
    const telefonoLimpio = valores.telefono.trim() ? valores.telefono.trim() : null;

    const peticion$ = edicion
      ? this.adminApi.actualizarUsuario(edicion.id, {
          email: valores.email.trim(),
          nombreCompleto: valores.nombreCompleto.trim(),
          telefono: telefonoLimpio,
          activo: valores.activo,
          roles: this.rolesSeleccionados(),
        })
      : this.adminApi.crearUsuario({
          username: valores.username.trim(),
          email: valores.email.trim(),
          password: valores.password,
          nombreCompleto: valores.nombreCompleto.trim(),
          telefono: telefonoLimpio,
          activo: valores.activo,
          roles: this.rolesSeleccionados(),
        });

    peticion$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (guardado) => {
        this.guardando.set(false);
        this.cerrarDialogoUsuario();
        this.mensajeExito.set(
          edicion
            ? `Usuario '${guardado.username}' actualizado correctamente.`
            : `Usuario '${guardado.username}' creado correctamente.`
        );
        this.cargarUsuarios(this.paginaActual()?.page ?? 0);
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar el usuario.'));
      },
    });
  }

  abrirModalPassword(usuario: UsuarioAdmin): void {
    this.usuarioParaPassword.set(usuario);
    this.errorModal.set('');
    this.passwordForm.reset({ nuevoPassword: '' });
    this.mostrarDialogo(this.dialogoPasswordRef()?.nativeElement);
  }

  cerrarDialogoPassword(): void {
    this.ocultarDialogo(this.dialogoPasswordRef()?.nativeElement);
  }

  guardarNuevoPassword(): void {
    const objetivo = this.usuarioParaPassword();
    if (!objetivo || this.passwordForm.invalid) {
      this.errorModal.set('La nueva contraseña debe tener entre 8 y 100 caracteres.');
      return;
    }

    this.guardando.set(true);
    this.errorModal.set('');
    this.adminApi
      .cambiarPasswordUsuario(objetivo.id, {
        nuevoPassword: this.passwordForm.getRawValue().nuevoPassword,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarDialogoPassword();
          this.mensajeExito.set(
            `Contraseña restablecida y sesiones revocadas para '${objetivo.username}'.`
          );
          this.cargarUsuarios(this.paginaActual()?.page ?? 0);
        },
        error: (err: unknown) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo actualizar la contraseña.'));
        },
      });
  }

  desbloquear(usuario: UsuarioAdmin): void {
    this.mensajeError.set('');
    this.adminApi
      .desbloquearUsuario(usuario.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(`Cuenta '${usuario.username}' desbloqueada correctamente.`);
          this.cargarUsuarios(this.paginaActual()?.page ?? 0);
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo desbloquear la cuenta.'));
        },
      });
  }

  private cargarRoles(): void {
    this.adminApi
      .listarRoles()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.rolesDisponibles.set(lista),
        error: () => this.rolesDisponibles.set([]),
      });
  }

  private cargarUsuarios(page: number): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    const filtros = this.filtroForm.getRawValue();
    const activoBool =
      filtros.activo === 'true' ? true : filtros.activo === 'false' ? false : null;

    this.adminApi
      .listarUsuarios({
        q: filtros.q,
        rol: filtros.rol,
        activo: activoBool,
        page,
        size: 10,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pagina) => {
          this.paginaActual.set(pagina);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo cargar el listado de usuarios.')
          );
        },
      });
  }

  private mostrarDialogo(dialogo?: HTMLDialogElement): void {
    if (!dialogo) {
      return;
    }
    if (typeof dialogo.showModal === 'function') {
      dialogo.showModal();
    } else {
      dialogo.setAttribute('open', '');
    }
  }

  private ocultarDialogo(dialogo?: HTMLDialogElement): void {
    if (!dialogo) {
      return;
    }
    if (typeof dialogo.close === 'function') {
      dialogo.close();
    } else {
      dialogo.removeAttribute('open');
    }
  }
}
