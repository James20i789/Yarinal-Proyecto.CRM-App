import { DatePipe, DecimalPipe } from '@angular/common';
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
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import {
  CAMPOS_BASE_FILTRO_CONTACTO,
  CAMPOS_BASE_FILTRO_EMPRESA,
  CAMPOS_ORDEN_CONTACTO,
  CAMPOS_ORDEN_EMPRESA,
  ContactoItem,
  EmpresaItem,
  EntidadPersonalizable,
  EtiquetaItem,
  PropiedadDefItem,
  SegmentoItem,
  varianteCicloVida,
  varianteRfm,
} from '../../../core/models/crm.models';
import { CrmApiService } from '../../../core/services/crm-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { FilterBarComponent } from '../../../shared/components/filter-bar/filter-bar.component';

@Component({
  selector: 'app-segmentos-crm',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    DatePipe,
    DecimalPipe,
    BadgeEstadoComponent,
    DataTableComponent,
    FilterBarComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-segmentos">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <section class="panel-superficie seccion-segmentos" aria-labelledby="titulo-seg">
        <div class="cabecera-seg">
          <div>
            <h2 id="titulo-seg" class="titulo-sec">Segmentos Dinámicos (Listas Inteligentes)</h2>
            <p class="ayuda-campo">
              Reglas recalculables en servidor construidas con el Motor de Filtros Universal de 3 niveles.
            </p>
          </div>
          <div class="acciones-celda">
            <button
              type="button"
              class="btn btn-sm"
              [class.btn-primario]="filtroEntidad() === null"
              [class.btn-secundario]="filtroEntidad() !== null"
              (click)="filtrarPorEntidad(null)"
            >
              Todos
            </button>
            <button
              type="button"
              class="btn btn-sm"
              [class.btn-primario]="filtroEntidad() === 'CONTACTO'"
              [class.btn-secundario]="filtroEntidad() !== 'CONTACTO'"
              (click)="filtrarPorEntidad('CONTACTO')"
            >
              Contactos
            </button>
            <button
              type="button"
              class="btn btn-sm"
              [class.btn-primario]="filtroEntidad() === 'EMPRESA'"
              [class.btn-secundario]="filtroEntidad() !== 'EMPRESA'"
              (click)="filtrarPorEntidad('EMPRESA')"
            >
              Empresas
            </button>
            @if (puedeCrear()) {
              <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalSegmento()">
                + Nuevo segmento
              </button>
            }
          </div>
        </div>

        <div class="tabla-contenedor" tabindex="0" role="region" aria-label="Listado de segmentos">
          @if (cargando()) {
            <p class="estado-vacio" role="status">Cargando segmentos dinámicos...</p>
          } @else if (segmentos().length === 0) {
            <p class="estado-vacio">
              No hay segmentos dinámicos registrados para el filtro seleccionado.
            </p>
          } @else {
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th scope="col">Segmento</th>
                  <th scope="col">Entidad</th>
                  <th scope="col">Integrantes</th>
                  <th scope="col">Último cálculo</th>
                  <th scope="col">Estado</th>
                  <th scope="col">Acciones</th>
                </tr>
              </thead>
              <tbody>
                @for (seg of segmentos(); track seg.id) {
                  <tr>
                    <td>
                      <div class="celda-principal">{{ seg.nombre }}</div>
                      @if (seg.descripcion) {
                        <div class="celda-sub">{{ seg.descripcion }}</div>
                      }
                    </td>
                    <td><app-badge-estado [texto]="seg.entidad" variante="info" /></td>
                    <td><strong>{{ seg.totalMiembros }}</strong> miembro(s)</td>
                    <td>
                      {{ seg.ultimoCalculo ? (seg.ultimoCalculo | date:'yyyy-MM-dd HH:mm') : 'Pendiente' }}
                    </td>
                    <td>
                      <app-badge-estado
                        [texto]="seg.activo ? 'Activo' : 'Inactivo'"
                        [variante]="seg.activo ? 'exito' : 'neutro'"
                      />
                    </td>
                    <td>
                      <div class="acciones-celda">
                        <button
                          type="button"
                          class="btn btn-secundario btn-sm"
                          (click)="verIntegrantes(seg, 0)"
                        >
                          Ver integrantes
                        </button>
                        <button
                          type="button"
                          class="btn btn-secundario btn-sm"
                          (click)="recalcular(seg)"
                        >
                          Recalcular
                        </button>
                        @if (puedeEditar()) {
                          <button
                            type="button"
                            class="btn btn-secundario btn-sm"
                            (click)="abrirModalSegmento(seg)"
                          >
                            Editar
                          </button>
                        }
                        @if (puedeEliminar()) {
                          <button
                            type="button"
                            class="btn btn-peligro btn-sm"
                            (click)="eliminar(seg)"
                          >
                            Eliminar
                          </button>
                        }
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          }
        </div>
      </section>

      <!-- Explorador de integrantes del segmento seleccionado -->
      @if (segmentoInspeccionado(); as segActual) {
        <section class="seccion-miembros" aria-labelledby="titulo-miembros-seg">
          <div class="cabecera-miembros">
            <h3 id="titulo-miembros-seg" class="titulo-sec">
              Integrantes de «{{ segActual.nombre }}» ({{ segActual.entidad }})
            </h3>
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              (click)="cerrarInspeccion()"
            >
              Cerrar vista de integrantes
            </button>
          </div>

          @if (segActual.entidad === 'CONTACTO') {
            <app-data-table
              ariaLabel="Contactos integrantes del segmento"
              [cargando]="cargandoMiembros()"
              [vacio]="(paginaContactos()?.content.length ?? 0) === 0"
              [pagina]="paginaContactos()"
              etiquetaEntidad="contactos"
              (cambioPagina)="verIntegrantes(segActual, $event)"
              (cambioTamano)="cambiarTamanoMiembros(segActual, $event)"
            >
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th scope="col">Contacto</th>
                    <th scope="col">Ciclo de vida</th>
                    <th scope="col">RFM</th>
                    <th scope="col">Compras (PEN)</th>
                    <th scope="col">Ficha 360°</th>
                  </tr>
                </thead>
                <tbody>
                  @for (c of paginaContactos()?.content ?? []; track c.id) {
                    <tr>
                      <td>
                        <div class="celda-principal">{{ c.nombreCompleto }}</div>
                        <div class="celda-sub">{{ c.emailPrincipal ?? 'Sin correo' }}</div>
                      </td>
                      <td>
                        <app-badge-estado
                          [texto]="c.cicloVida"
                          [variante]="varianteCiclo(c.cicloVida)"
                        />
                      </td>
                      <td>
                        <app-badge-estado
                          [texto]="c.segmentoRfm"
                          [variante]="varianteRfmFn(c.segmentoRfm)"
                        />
                      </td>
                      <td>S/ {{ c.totalComprasMonto | number:'1.2-2' }}</td>
                      <td>
                        <a
                          class="btn btn-secundario btn-sm"
                          [routerLink]="['/contactos']"
                          [queryParams]="{ fichaId: c.id }"
                        >
                          Abrir Ficha 360°
                        </a>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </app-data-table>
          } @else {
            <app-data-table
              ariaLabel="Empresas integrantes del segmento"
              [cargando]="cargandoMiembros()"
              [vacio]="(paginaEmpresas()?.content.length ?? 0) === 0"
              [pagina]="paginaEmpresas()"
              etiquetaEntidad="empresas"
              (cambioPagina)="verIntegrantes(segActual, $event)"
              (cambioTamano)="cambiarTamanoMiembros(segActual, $event)"
            >
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th scope="col">Razón social</th>
                    <th scope="col">RUC</th>
                    <th scope="col">Ciclo de vida</th>
                    <th scope="col">Tamaño</th>
                    <th scope="col">Ficha 360°</th>
                  </tr>
                </thead>
                <tbody>
                  @for (e of paginaEmpresas()?.content ?? []; track e.id) {
                    <tr>
                      <td>
                        <div class="celda-principal">{{ e.razonSocial }}</div>
                        @if (e.matrizRazonSocial) {
                          <div class="celda-sub">Filial de: {{ e.matrizRazonSocial }}</div>
                        }
                      </td>
                      <td><code>{{ e.ruc ?? '—' }}</code></td>
                      <td>
                        <app-badge-estado
                          [texto]="e.cicloVida"
                          [variante]="varianteCiclo(e.cicloVida)"
                        />
                      </td>
                      <td>{{ e.tamano ?? '—' }}</td>
                      <td>
                        <a
                          class="btn btn-secundario btn-sm"
                          [routerLink]="['/contactos/empresas']"
                          [queryParams]="{ fichaId: e.id }"
                        >
                          Abrir Ficha 360°
                        </a>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </app-data-table>
          }
        </section>
      }

      <!-- Modal Crear / Editar Segmento con Motor de Filtros Universal -->
      <dialog #dialogoSegmento class="modal-nativo modal-ancho" aria-labelledby="titulo-modal-seg">
        <div class="modal-cabecera">
          <h2 id="titulo-modal-seg" class="modal-titulo">
            {{ segmentoEnEdicion() ? 'Editar segmento dinámico' : 'Crear segmento dinámico' }}
          </h2>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalSegmento()">
            Cerrar
          </button>
        </div>

        <div class="modal-cuerpo">
          @if (errorModal()) {
            <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
          }

          <form [formGroup]="segmentoForm" class="grilla-form">
            <div class="campo-form">
              <label for="seg-entidad">Entidad objetivo</label>
              <select
                id="seg-entidad"
                class="control-input"
                formControlName="entidad"
                (change)="alCambiarEntidadModal()"
              >
                <option value="CONTACTO">CONTACTO</option>
                <option value="EMPRESA">EMPRESA</option>
              </select>
            </div>
            <div class="campo-form">
              <label for="seg-nombre">Nombre del segmento</label>
              <input
                id="seg-nombre"
                type="text"
                class="control-input"
                formControlName="nombre"
                maxlength="80"
                placeholder="Ej. Clientes VIP sin compra reciente"
                required
              />
            </div>
            <div class="campo-form">
              <label for="seg-desc">Descripción (opcional)</label>
              <input
                id="seg-desc"
                type="text"
                class="control-input"
                formControlName="descripcion"
                maxlength="255"
              />
            </div>
          </form>

          <label class="check-linea">
            <input
              type="checkbox"
              [checked]="segmentoForm.controls.activo.value"
              (change)="segmentoForm.controls.activo.setValue(!segmentoForm.controls.activo.value)"
            />
            <span>Segmento activo</span>
          </label>

          <div class="constructor-filtro-seg">
            <p class="etiqueta-campo">Regla de selección (Motor de Filtros Universal):</p>
            <app-filter-bar
              #constructorFiltro
              [entidad]="entidadModalActual()"
              [camposBase]="camposBaseModal()"
              [camposOrden]="camposOrdenModal()"
              [campoOrdenDefecto]="entidadModalActual() === 'CONTACTO' ? 'apellidos' : 'razonSocial'"
              [propiedadesPersonalizadas]="propiedadesModal()"
              [etiquetasDisponibles]="etiquetasDisponibles()"
              [mostrarAccionesVista]="false"
            />
          </div>
        </div>

        <div class="modal-pie">
          <button type="button" class="btn btn-secundario" (click)="cerrarModalSegmento()">
            Cancelar
          </button>
          <button
            type="button"
            class="btn btn-primario"
            [disabled]="guardando()"
            (click)="guardarSegmento()"
          >
            {{ guardando() ? 'Calculando y guardando...' : 'Guardar y calcular segmento' }}
          </button>
        </div>
      </dialog>
    </div>
  `,
  styles: `
    .vista-segmentos {
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
    }

    .seccion-segmentos {
      overflow: hidden;
    }

    .cabecera-seg {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-start;
      justify-content: space-between;
      gap: var(--esp-3);
      padding: var(--esp-4) var(--esp-5);
      border-block-end: 1px solid var(--color-borde);
    }

    .titulo-sec {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .seccion-miembros {
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .cabecera-miembros {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .celda-principal {
      font-weight: 600;
    }

    .celda-sub {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    dialog.modal-ancho {
      inline-size: min(980px, calc(100vw - 2rem));
    }

    .constructor-filtro-seg {
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }
  `,
})
export class SegmentosCrmComponent implements OnInit {
  private readonly crmApi = inject(CrmApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoSegmentoRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoSegmento');
  private readonly constructorFiltroRef = viewChild<FilterBarComponent>('constructorFiltro');

  readonly varianteCiclo = varianteCicloVida;
  readonly varianteRfmFn = varianteRfm;

  readonly puedeCrear = computed(() => this.authService.tienePermiso('CRM:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('CRM:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('CRM:ELIMINAR'));

  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly mensajeExito = signal<string>('');
  readonly mensajeError = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly filtroEntidad = signal<EntidadPersonalizable | null>(null);
  readonly segmentos = signal<readonly SegmentoItem[]>([]);
  readonly etiquetasDisponibles = signal<readonly EtiquetaItem[]>([]);
  readonly propsContacto = signal<readonly PropiedadDefItem[]>([]);
  readonly propsEmpresa = signal<readonly PropiedadDefItem[]>([]);

  readonly segmentoEnEdicion = signal<SegmentoItem | null>(null);
  readonly entidadModalActual = signal<EntidadPersonalizable>('CONTACTO');

  readonly segmentoInspeccionado = signal<SegmentoItem | null>(null);
  readonly cargandoMiembros = signal<boolean>(false);
  readonly tamanoMiembros = signal<number>(10);
  readonly paginaContactos = signal<PageResponse<ContactoItem> | null>(null);
  readonly paginaEmpresas = signal<PageResponse<EmpresaItem> | null>(null);

  readonly camposBaseModal = computed(() =>
    this.entidadModalActual() === 'CONTACTO'
      ? CAMPOS_BASE_FILTRO_CONTACTO
      : CAMPOS_BASE_FILTRO_EMPRESA
  );
  readonly camposOrdenModal = computed(() =>
    this.entidadModalActual() === 'CONTACTO' ? CAMPOS_ORDEN_CONTACTO : CAMPOS_ORDEN_EMPRESA
  );
  readonly propiedadesModal = computed(() =>
    this.entidadModalActual() === 'CONTACTO' ? this.propsContacto() : this.propsEmpresa()
  );

  readonly segmentoForm = this.fb.group({
    entidad: ['CONTACTO' as EntidadPersonalizable],
    nombre: ['', [Validators.required, Validators.maxLength(80)]],
    descripcion: [''],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargarAuxiliares();
    this.cargarSegmentos();
  }

  filtrarPorEntidad(entidad: EntidadPersonalizable | null): void {
    this.filtroEntidad.set(entidad);
    this.cargarSegmentos();
  }

  alCambiarEntidadModal(): void {
    const nueva = this.segmentoForm.controls.entidad.value;
    this.entidadModalActual.set(nueva);
    this.constructorFiltroRef()?.cargarFiltroExterno({}, false);
  }

  abrirModalSegmento(seg?: SegmentoItem): void {
    this.errorModal.set('');
    this.segmentoEnEdicion.set(seg ?? null);
    const entidad = seg?.entidad ?? 'CONTACTO';
    this.entidadModalActual.set(entidad);

    this.segmentoForm.reset({
      entidad,
      nombre: seg?.nombre ?? '',
      descripcion: seg?.descripcion ?? '',
      activo: seg?.activo ?? true,
    });

    const barra = this.constructorFiltroRef();
    if (barra) {
      barra.cargarFiltroExterno(seg?.filtro ?? {}, false);
      barra.nivel2Abierto.set(true);
    }

    this.mostrarDialogo(this.dialogoSegmentoRef()?.nativeElement);
  }

  cerrarModalSegmento(): void {
    this.ocultarDialogo(this.dialogoSegmentoRef()?.nativeElement);
  }

  guardarSegmento(): void {
    if (this.segmentoForm.invalid) {
      this.errorModal.set('El nombre del segmento es obligatorio.');
      return;
    }
    const barra = this.constructorFiltroRef();
    const filtro = barra ? barra.construirFiltroActual(0, 20) : {};
    if (!filtro) {
      this.errorModal.set('Corrija las condiciones avanzadas de Nivel 3 antes de guardar.');
      return;
    }

    const raw = this.segmentoForm.getRawValue();
    const payload = {
      entidad: raw.entidad,
      nombre: raw.nombre.trim(),
      descripcion: raw.descripcion.trim() ? raw.descripcion.trim() : null,
      filtro,
      activo: raw.activo,
    };

    const edicion = this.segmentoEnEdicion();
    this.guardando.set(true);
    this.errorModal.set('');

    const obs$ = edicion
      ? this.crmApi.actualizarSegmento(edicion.id, payload)
      : this.crmApi.crearSegmento(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (res) => {
        this.guardando.set(false);
        this.cerrarModalSegmento();
        this.mensajeExito.set(
          `Segmento '${res.nombre}' guardado (${res.totalMiembros} miembro(s)).`
        );
        this.cargarSegmentos();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar el segmento.'));
      },
    });
  }

  recalcular(seg: SegmentoItem): void {
    this.mensajeError.set('');
    this.crmApi
      .recalcularSegmento(seg.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(
            `Segmento '${res.nombre}' recalculado: ${res.totalMiembros} miembro(s).`
          );
          this.cargarSegmentos();
          if (this.segmentoInspeccionado()?.id === seg.id) {
            this.verIntegrantes(res, 0);
          }
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo recalcular el segmento.'));
        },
      });
  }

  eliminar(seg: SegmentoItem): void {
    this.mensajeError.set('');
    this.crmApi
      .eliminarSegmento(seg.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          if (this.segmentoInspeccionado()?.id === seg.id) {
            this.cerrarInspeccion();
          }
          this.mensajeExito.set(`Segmento '${seg.nombre}' eliminado.`);
          this.cargarSegmentos();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo eliminar el segmento.'));
        },
      });
  }

  verIntegrantes(seg: SegmentoItem, page: number): void {
    this.segmentoInspeccionado.set(seg);
    this.cargandoMiembros.set(true);

    if (seg.entidad === 'CONTACTO') {
      this.paginaEmpresas.set(null);
      this.crmApi
        .listarContactosDeSegmento(seg.id, page, this.tamanoMiembros())
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (pag) => {
            this.paginaContactos.set(pag);
            this.cargandoMiembros.set(false);
          },
          error: (err: unknown) => {
            this.cargandoMiembros.set(false);
            this.mensajeError.set(
              extraerMensajeError(err, 'No se pudieron cargar los contactos del segmento.')
            );
          },
        });
    } else {
      this.paginaContactos.set(null);
      this.crmApi
        .listarEmpresasDeSegmento(seg.id, page, this.tamanoMiembros())
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (pag) => {
            this.paginaEmpresas.set(pag);
            this.cargandoMiembros.set(false);
          },
          error: (err: unknown) => {
            this.cargandoMiembros.set(false);
            this.mensajeError.set(
              extraerMensajeError(err, 'No se pudieron cargar las empresas del segmento.')
            );
          },
        });
    }
  }

  cambiarTamanoMiembros(seg: SegmentoItem, size: number): void {
    this.tamanoMiembros.set(size);
    this.verIntegrantes(seg, 0);
  }

  cerrarInspeccion(): void {
    this.segmentoInspeccionado.set(null);
    this.paginaContactos.set(null);
    this.paginaEmpresas.set(null);
  }

  private cargarSegmentos(): void {
    this.cargando.set(true);
    this.crmApi
      .listarSegmentos(this.filtroEntidad() ?? undefined)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.segmentos.set(lista);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los segmentos.'));
        },
      });
  }

  private cargarAuxiliares(): void {
    this.crmApi
      .listarEtiquetas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.etiquetasDisponibles.set(l), error: () => {} });
    this.crmApi
      .listarPropiedades('CONTACTO', true)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.propsContacto.set(l), error: () => {} });
    this.crmApi
      .listarPropiedades('EMPRESA', true)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.propsEmpresa.set(l), error: () => {} });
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
