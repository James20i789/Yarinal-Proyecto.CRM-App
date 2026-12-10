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
import { FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import {
  EquipoItem,
  EquipoMiembroItemRequest,
  UsuarioAdmin,
} from '../../../core/models/admin.models';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import { AdminApiService } from '../../../core/services/admin-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

interface MiembroEditable extends EquipoMiembroItemRequest {
  readonly username: string;
  readonly nombreCompleto: string;
}

@Component({
  selector: 'app-equipos-admin',
  imports: [ReactiveFormsModule, FormsModule, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-equipos">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="panel-superficie">
        <form [formGroup]="filtroForm" (ngSubmit)="cargarEquipos(0)" class="barra-filtros">
          <div class="campo-form campo-crece">
            <label for="eq-filtro-q">Buscar equipo</label>
            <input
              id="eq-filtro-q"
              type="search"
              class="control-input"
              formControlName="q"
              placeholder="Nombre o descripción..."
            />
          </div>

          <div class="campo-form">
            <label for="eq-filtro-act">Estado</label>
            <select id="eq-filtro-act" class="control-input" formControlName="activo">
              <option value="">Todos</option>
              <option value="true">Activos</option>
              <option value="false">Inactivos</option>
            </select>
          </div>

          <div class="acciones-celda">
            <button type="submit" class="btn btn-secundario">Filtrar</button>
            @if (puedeCrear()) {
              <button type="button" class="btn btn-primario" (click)="abrirModalCrear()">
                + Nuevo equipo
              </button>
            }
          </div>
        </form>

        <div tabindex="0" role="region" aria-label="Equipos de trabajo" class="tabla-contenedor">
          @if (cargando()) {
            <p class="estado-vacio" role="status">Cargando equipos...</p>
          } @else if (equipos().length === 0) {
            <p class="estado-vacio">No hay equipos registrados.</p>
          } @else {
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th scope="col">Equipo</th>
                  <th scope="col">Integrantes (orden round-robin)</th>
                  <th scope="col">Estado</th>
                  @if (puedeEditar()) {
                    <th scope="col">Acciones</th>
                  }
                </tr>
              </thead>
              <tbody>
                @for (eq of equipos(); track eq.id) {
                  <tr>
                    <td>
                      <div class="eq-nombre">{{ eq.nombre }}</div>
                      @if (eq.descripcion) {
                        <div class="eq-desc">{{ eq.descripcion }}</div>
                      }
                    </td>
                    <td>
                      @if (eq.miembros.length === 0) {
                        <span class="ayuda-campo">Sin miembros asignados</span>
                      } @else {
                        <div class="acciones-celda">
                          @for (m of eq.miembros; track m.usuarioId) {
                            <app-badge-estado
                              [texto]="'#' + m.orden + ' ' + m.username + (m.esLider ? ' (Líder)' : '')"
                              [variante]="m.esLider ? 'exito' : 'neutro'"
                            />
                          }
                        </div>
                      }
                    </td>
                    <td>
                      <app-badge-estado
                        [texto]="eq.activo ? 'Activo' : 'Inactivo'"
                        [variante]="eq.activo ? 'exito' : 'neutro'"
                      />
                    </td>
                    @if (puedeEditar()) {
                      <td>
                        <div class="acciones-celda">
                          <button
                            type="button"
                            class="btn btn-secundario btn-sm"
                            (click)="abrirModalEditar(eq)"
                          >
                            Editar
                          </button>
                          <button
                            type="button"
                            class="btn btn-secundario btn-sm"
                            (click)="abrirModalMiembros(eq)"
                          >
                            Miembros ({{ eq.miembros.length }})
                          </button>
                        </div>
                      </td>
                    }
                  </tr>
                }
              </tbody>
            </table>
          }
        </div>
      </div>

      <!-- Dialogo Crear / Editar Equipo -->
      <dialog #dialogoEquipo class="modal-nativo" aria-labelledby="titulo-modal-equipo">
        <div class="modal-cabecera">
          <h1 id="titulo-modal-equipo" class="modal-titulo">
            {{ equipoEnEdicion() ? 'Editar equipo' : 'Nuevo equipo de trabajo' }}
          </h1>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDialogoEquipo()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="equipoForm" (ngSubmit)="guardarEquipo()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="campo-form">
              <label for="eq-nombre">Nombre del equipo</label>
              <input id="eq-nombre" type="text" class="control-input" formControlName="nombre" required />
            </div>
            <div class="campo-form">
              <label for="eq-desc">Descripción</label>
              <input id="eq-desc" type="text" class="control-input" formControlName="descripcion" />
            </div>
            <label class="check-linea">
              <input type="checkbox" formControlName="activo" />
              <span>Equipo activo para asignación comercial y soporte</span>
            </label>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarDialogoEquipo()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar equipo' }}
            </button>
          </div>
        </form>
      </dialog>

      <!-- Dialogo Miembros del Equipo -->
      <dialog #dialogoMiembros class="modal-nativo" aria-labelledby="titulo-modal-miembros">
        <div class="modal-cabecera">
          <h1 id="titulo-modal-miembros" class="modal-titulo">
            Miembros · {{ equipoParaMiembros()?.nombre }}
          </h1>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDialogoMiembros()">
            Cerrar
          </button>
        </div>

        <div class="modal-cuerpo">
          @if (errorModal()) {
            <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
          }

          <div class="agregar-fila">
            <select
              class="control-input"
              aria-label="Seleccionar usuario para agregar al equipo"
              [ngModel]="usuarioCandidatoId()"
              (ngModelChange)="usuarioCandidatoId.set(+$event)"
            >
              <option [ngValue]="0">Seleccione un usuario activo...</option>
              @for (u of usuariosCandidatos(); track u.id) {
                <option [ngValue]="u.id">{{ u.nombreCompleto }} ({{ u.username }})</option>
              }
            </select>
            <button type="button" class="btn btn-secundario" (click)="agregarMiembro()">
              Agregar
            </button>
          </div>

          @if (miembrosEditables().length === 0) {
            <p class="ayuda-campo">El equipo no tiene integrantes asignados.</p>
          } @else {
            <div class="lista-miembros">
              @for (m of miembrosEditables(); track m.usuarioId; let idx = $index) {
                <div class="fila-miembro">
                  <div class="miembro-info">
                    <strong>{{ m.nombreCompleto }}</strong>
                    <small><code>{{ m.username }}</code></small>
                  </div>
                  <label class="check-linea">
                    <input
                      type="checkbox"
                      [checked]="m.esLider"
                      (change)="alternarLider(idx)"
                    />
                    <span>Líder</span>
                  </label>
                  <label class="orden-caja">
                    <span>Orden</span>
                    <input
                      #inputOrden
                      type="number"
                      min="1"
                      class="control-input input-orden"
                      [value]="m.orden"
                      (change)="cambiarOrden(idx, inputOrden.value)"
                    />
                  </label>
                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    (click)="quitarMiembro(m.usuarioId)"
                  >
                    Quitar
                  </button>
                </div>
              }
            </div>
          }
        </div>

        <div class="modal-pie">
          <button type="button" class="btn btn-secundario" (click)="cerrarDialogoMiembros()">
            Cancelar
          </button>
          <button
            type="button"
            class="btn btn-primario"
            [disabled]="guardando()"
            (click)="guardarMiembros()"
          >
            {{ guardando() ? 'Guardando...' : 'Guardar miembros' }}
          </button>
        </div>
      </dialog>
    </div>
  `,
  styles: `
    .vista-equipos {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .campo-crece {
      flex: 1 1 240px;
    }

    .eq-nombre {
      font-weight: 700;
    }

    .eq-desc {
      font-size: var(--fs-xs);
      color: var(--color-texto-2);
    }

    .agregar-fila {
      display: flex;
      gap: var(--esp-2);
    }

    .lista-miembros {
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .fila-miembro {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-3);
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
    }

    .miembro-info {
      display: flex;
      flex-direction: column;
      min-inline-size: 160px;
    }

    .orden-caja {
      display: inline-flex;
      align-items: safe center;
      gap: var(--esp-2);
      font-size: var(--fs-xs);
      font-weight: 600;
    }

    .input-orden {
      inline-size: 4.5rem;
    }
  `,
})
export class EquiposAdminComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoEquipoRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoEquipo');
  private readonly dialogoMiembrosRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoMiembros');

  readonly puedeCrear = computed(() => this.authService.tienePermiso('ADMIN:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('ADMIN:EDITAR'));

  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly mensajeError = signal<string>('');
  readonly mensajeExito = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly paginaEquipos = signal<PageResponse<EquipoItem> | null>(null);
  readonly equipos = computed(() => this.paginaEquipos()?.content ?? []);
  readonly usuariosActivos = signal<readonly UsuarioAdmin[]>([]);

  readonly equipoEnEdicion = signal<EquipoItem | null>(null);
  readonly equipoParaMiembros = signal<EquipoItem | null>(null);
  readonly miembrosEditables = signal<readonly MiembroEditable[]>([]);
  readonly usuarioCandidatoId = signal<number>(0);

  readonly usuariosCandidatos = computed(() => {
    const actuales = new Set(this.miembrosEditables().map((m) => m.usuarioId));
    return this.usuariosActivos().filter((u) => !actuales.has(u.id));
  });

  readonly filtroForm = this.fb.group({
    q: [''],
    activo: [''],
  });

  readonly equipoForm = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(80)]],
    descripcion: ['', [Validators.maxLength(255)]],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargarEquipos(0);
    this.cargarUsuariosActivos();
  }

  cargarEquipos(page: number): void {
    this.cargando.set(true);
    const { q, activo } = this.filtroForm.getRawValue();
    const activoBool = activo === 'true' ? true : activo === 'false' ? false : null;

    this.adminApi
      .listarEquipos({ q, activo: activoBool, page, size: 20 })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pagina) => {
          this.paginaEquipos.set(pagina);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los equipos.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.equipoEnEdicion.set(null);
    this.errorModal.set('');
    this.equipoForm.reset({ nombre: '', descripcion: '', activo: true });
    this.mostrarDialogo(this.dialogoEquipoRef()?.nativeElement);
  }

  abrirModalEditar(equipo: EquipoItem): void {
    this.equipoEnEdicion.set(equipo);
    this.errorModal.set('');
    this.equipoForm.reset({
      nombre: equipo.nombre,
      descripcion: equipo.descripcion ?? '',
      activo: equipo.activo,
    });
    this.mostrarDialogo(this.dialogoEquipoRef()?.nativeElement);
  }

  cerrarDialogoEquipo(): void {
    this.ocultarDialogo(this.dialogoEquipoRef()?.nativeElement);
  }

  guardarEquipo(): void {
    if (this.equipoForm.invalid) {
      this.errorModal.set('El nombre del equipo es obligatorio.');
      return;
    }

    const { nombre, descripcion, activo } = this.equipoForm.getRawValue();
    const payload = {
      nombre: nombre.trim(),
      descripcion: descripcion.trim() ? descripcion.trim() : null,
      activo,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    const edicion = this.equipoEnEdicion();
    const obs$ = edicion
      ? this.adminApi.actualizarEquipo(edicion.id, payload)
      : this.adminApi.crearEquipo(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (guardado) => {
        this.guardando.set(false);
        this.cerrarDialogoEquipo();
        this.mensajeExito.set(`Equipo '${guardado.nombre}' guardado correctamente.`);
        this.cargarEquipos(this.paginaEquipos()?.page ?? 0);
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar el equipo.'));
      },
    });
  }

  abrirModalMiembros(equipo: EquipoItem): void {
    this.equipoParaMiembros.set(equipo);
    this.errorModal.set('');
    this.usuarioCandidatoId.set(0);
    this.miembrosEditables.set(
      equipo.miembros.map((m) => ({
        usuarioId: m.usuarioId,
        username: m.username,
        nombreCompleto: m.nombreCompleto,
        esLider: m.esLider,
        orden: m.orden,
      }))
    );
    this.mostrarDialogo(this.dialogoMiembrosRef()?.nativeElement);
  }

  cerrarDialogoMiembros(): void {
    this.ocultarDialogo(this.dialogoMiembrosRef()?.nativeElement);
  }

  agregarMiembro(): void {
    const id = this.usuarioCandidatoId();
    const usuario = this.usuariosActivos().find((u) => u.id === id);
    if (!usuario) {
      return;
    }
    const siguienteOrden = this.miembrosEditables().length + 1;
    this.miembrosEditables.update((lista) => [
      ...lista,
      {
        usuarioId: usuario.id,
        username: usuario.username,
        nombreCompleto: usuario.nombreCompleto,
        esLider: false,
        orden: siguienteOrden,
      },
    ]);
    this.usuarioCandidatoId.set(0);
  }

  quitarMiembro(usuarioId: number): void {
    this.miembrosEditables.update((lista) => lista.filter((m) => m.usuarioId !== usuarioId));
  }

  alternarLider(indice: number): void {
    this.miembrosEditables.update((lista) =>
      lista.map((item, idx) => (idx === indice ? { ...item, esLider: !item.esLider } : item))
    );
  }

  cambiarOrden(indice: number, valorTexto: string): void {
    const numero = Math.max(1, Number.parseInt(valorTexto, 10) || 1);
    this.miembrosEditables.update((lista) =>
      lista.map((item, idx) => (idx === indice ? { ...item, orden: numero } : item))
    );
  }

  guardarMiembros(): void {
    const equipo = this.equipoParaMiembros();
    if (!equipo) {
      return;
    }
    this.guardando.set(true);
    this.errorModal.set('');

    this.adminApi
      .actualizarMiembrosEquipo(equipo.id, {
        miembros: this.miembrosEditables().map((m) => ({
          usuarioId: m.usuarioId,
          esLider: m.esLider,
          orden: m.orden,
        })),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (actualizado) => {
          this.guardando.set(false);
          this.cerrarDialogoMiembros();
          this.mensajeExito.set(`Integrantes de '${actualizado.nombre}' actualizados.`);
          this.cargarEquipos(this.paginaEquipos()?.page ?? 0);
        },
        error: (err: unknown) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudieron actualizar los miembros.'));
        },
      });
  }

  private cargarUsuariosActivos(): void {
    this.adminApi
      .listarUsuarios({ activo: true, page: 0, size: 100 })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pagina) => this.usuariosActivos.set(pagina.content),
        error: () => this.usuariosActivos.set([]),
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
