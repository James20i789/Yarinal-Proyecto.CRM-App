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
import { forkJoin } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { ModuloPermiso, PermisoItem, RolItem } from '../../../core/models/admin.models';
import { extraerMensajeError } from '../../../core/models/api.models';
import { AdminApiService } from '../../../core/services/admin-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

interface GrupoModuloPermisos {
  readonly modulo: ModuloPermiso;
  readonly permisos: readonly PermisoItem[];
}

const PERMISOS_NUCLEARES_ADMIN = new Set<string>([
  'ADMIN:LEER',
  'ADMIN:CREAR',
  'ADMIN:EDITAR',
  'ADMIN:ELIMINAR',
  'AUDITORIA:LEER',
]);

@Component({
  selector: 'app-roles-admin',
  imports: [BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="roles-escenario">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">
          Cargando catálogo de roles y matriz de permisos...
        </div>
      } @else {
        <div class="roles-grilla">
          <aside class="panel-superficie lista-roles" aria-label="Roles del sistema">
            @for (rol of roles(); track rol.id) {
              <button
                type="button"
                class="item-rol"
                [class.seleccionado]="rolSeleccionado()?.id === rol.id"
                (click)="seleccionarRol(rol)"
              >
                <div class="rol-fila">
                  <span class="rol-codigo">{{ rol.codigo }}</span>
                  <app-badge-estado
                    [texto]="rol.permisos.length + ' permisos'"
                    variante="info"
                  />
                </div>
                <span class="rol-nombre">{{ rol.nombre }}</span>
                @if (rol.descripcion) {
                  <span class="rol-desc">{{ rol.descripcion }}</span>
                }
              </button>
            }
          </aside>

          @if (rolSeleccionado(); as actual) {
            <section class="panel-superficie matriz-panel" aria-labelledby="titulo-rol-sel">
              <header class="matriz-cabecera">
                <div>
                  <h2 id="titulo-rol-sel" class="matriz-titulo">
                    {{ actual.nombre }} (<code>{{ actual.codigo }}</code>)
                  </h2>
                  <p class="ayuda-campo">
                    {{ permisosMarcados().length }} de {{ catalogoPermisos().length }} permisos habilitados.
                  </p>
                </div>

                @if (puedeEditar()) {
                  <button
                    type="button"
                    class="btn btn-primario"
                    [disabled]="guardando()"
                    (click)="guardarPermisos()"
                  >
                    {{ guardando() ? 'Guardando...' : 'Guardar permisos' }}
                  </button>
                } @else {
                  <app-badge-estado texto="Solo lectura" variante="neutro" />
                }
              </header>

              <div class="grupos-modulos">
                @for (grupo of permisosPorModulo(); track grupo.modulo) {
                  <article class="tarjeta-modulo-perm">
                    <h3 class="modulo-nombre">{{ grupo.modulo }}</h3>
                    <div class="acciones-modulo">
                      @for (p of grupo.permisos; track p.codigo) {
                        <label class="check-linea" [title]="p.descripcion ?? p.codigo">
                          <input
                            type="checkbox"
                            [checked]="permisosMarcados().includes(p.codigo)"
                            [disabled]="!puedeEditar() || esPermisoProtegido(actual.codigo, p.codigo)"
                            (change)="alternarPermiso(p.codigo)"
                          />
                          <span>
                            <strong>{{ p.accion }}</strong>
                            @if (p.descripcion) {
                              <small class="perm-desc"> · {{ p.descripcion }}</small>
                            }
                          </span>
                        </label>
                      }
                    </div>
                  </article>
                }
              </div>
            </section>
          }
        </div>
      }
    </div>
  `,
  styles: `
    .roles-escenario {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .roles-grilla {
      display: grid;
      grid-template-columns: minmax(260px, 320px) minmax(0, 1fr);
      gap: var(--esp-4);
      align-items: start;
    }

    @media (max-width: 900px) {
      .roles-grilla {
        grid-template-columns: 1fr;
      }
    }

    .lista-roles {
      padding: var(--esp-3);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .item-rol {
      text-align: start;
      padding: var(--esp-3);
      border-radius: var(--radio-md);
      border: 1px solid var(--color-borde);
      background-color: var(--color-superficie);
      cursor: pointer;
      display: flex;
      flex-direction: column;
      gap: 0.2rem;
    }

    .item-rol:hover {
      background-color: var(--color-fondo);
    }

    .item-rol.seleccionado {
      border-color: var(--color-primario);
      background-color: var(--color-primario-suave);
    }

    .rol-fila {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .rol-codigo {
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      font-weight: 700;
      color: var(--color-primario-700);
    }

    .rol-nombre {
      font-size: var(--fs-sm);
      font-weight: 700;
    }

    .rol-desc {
      font-size: var(--fs-xs);
      color: var(--color-texto-2);
    }

    .matriz-panel {
      padding: var(--esp-5);
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .matriz-cabecera {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-3);
      padding-block-end: var(--esp-3);
      border-block-end: 1px solid var(--color-borde);
    }

    .matriz-titulo {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .grupos-modulos {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
      gap: var(--esp-3);
    }

    .tarjeta-modulo-perm {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .modulo-nombre {
      margin: 0;
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      font-weight: 700;
      color: var(--color-primario-700);
    }

    .acciones-modulo {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
    }

    .perm-desc {
      color: var(--color-texto-3);
    }
  `,
})
export class RolesAdminComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly puedeEditar = computed(() => this.authService.tienePermiso('ADMIN:EDITAR'));
  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly mensajeError = signal<string>('');
  readonly mensajeExito = signal<string>('');

  readonly roles = signal<readonly RolItem[]>([]);
  readonly catalogoPermisos = signal<readonly PermisoItem[]>([]);
  readonly rolSeleccionado = signal<RolItem | null>(null);
  readonly permisosMarcados = signal<readonly string[]>([]);

  readonly permisosPorModulo = computed<readonly GrupoModuloPermisos[]>(() => {
    const mapa = new Map<ModuloPermiso, PermisoItem[]>();
    for (const permiso of this.catalogoPermisos()) {
      const lista = mapa.get(permiso.modulo) ?? [];
      lista.push(permiso);
      mapa.set(permiso.modulo, lista);
    }
    return Array.from(mapa.entries()).map(([modulo, permisos]) => ({ modulo, permisos }));
  });

  ngOnInit(): void {
    this.cargarDatos();
  }

  seleccionarRol(rol: RolItem): void {
    this.rolSeleccionado.set(rol);
    this.permisosMarcados.set([...rol.permisos]);
    this.mensajeExito.set('');
    this.mensajeError.set('');
  }

  esPermisoProtegido(codigoRol: string, codigoPermiso: string): boolean {
    return codigoRol === 'ADMIN' && PERMISOS_NUCLEARES_ADMIN.has(codigoPermiso);
  }

  alternarPermiso(codigoPermiso: string): void {
    const rol = this.rolSeleccionado();
    if (!rol || this.esPermisoProtegido(rol.codigo, codigoPermiso)) {
      return;
    }
    const conjunto = new Set(this.permisosMarcados());
    if (conjunto.has(codigoPermiso)) {
      conjunto.delete(codigoPermiso);
    } else {
      conjunto.add(codigoPermiso);
    }
    this.permisosMarcados.set([...conjunto]);
  }

  guardarPermisos(): void {
    const rol = this.rolSeleccionado();
    if (!rol) {
      return;
    }
    this.guardando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');

    this.adminApi
      .actualizarPermisosRol(rol.id, { permisos: this.permisosMarcados() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (actualizado) => {
          this.guardando.set(false);
          this.roles.update((lista) =>
            lista.map((r) => (r.id === actualizado.id ? actualizado : r))
          );
          this.rolSeleccionado.set(actualizado);
          this.permisosMarcados.set([...actualizado.permisos]);
          this.mensajeExito.set(`Permisos del rol '${actualizado.codigo}' actualizados.`);
        },
        error: (err: unknown) => {
          this.guardando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudieron actualizar los permisos del rol.')
          );
        },
      });
  }

  private cargarDatos(): void {
    this.cargando.set(true);
    forkJoin({
      roles: this.adminApi.listarRoles(),
      permisos: this.adminApi.listarPermisos(),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ roles, permisos }) => {
          this.roles.set(roles);
          this.catalogoPermisos.set(permisos);
          const inicial = roles[0] ?? null;
          this.rolSeleccionado.set(inicial);
          this.permisosMarcados.set(inicial ? [...inicial.permisos] : []);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo cargar la matriz de roles y permisos.')
          );
        },
      });
  }
}
