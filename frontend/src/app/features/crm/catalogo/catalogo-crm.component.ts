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
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  EntidadPersonalizable,
  EtiquetaItem,
  PropiedadDefItem,
  TIPOS_DATO_PROPIEDAD,
  TipoDatoPropiedad,
} from '../../../core/models/crm.models';
import { CrmApiService } from '../../../core/services/crm-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-catalogo-crm',
  imports: [ReactiveFormsModule, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-catalogo">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <!-- Bloque 1: Etiquetas transversales -->
      <section class="panel-superficie seccion-bloque" aria-labelledby="titulo-etiquetas">
        <div class="bloque-cabecera">
          <div>
            <h2 id="titulo-etiquetas" class="bloque-titulo">Etiquetas Transversales</h2>
            <p class="ayuda-campo">
              Clasificación multiselección disponible en contactos, empresas y filtros de Nivel 2.
            </p>
          </div>
          @if (puedeCrearEtiqueta()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalEtiqueta()">
              + Nueva etiqueta
            </button>
          }
        </div>

        @if (cargandoEtiquetas()) {
          <p class="estado-vacio" role="status">Cargando etiquetas...</p>
        } @else if (etiquetas().length === 0) {
          <p class="estado-vacio">Aún no se han registrado etiquetas en el catálogo CRM.</p>
        } @else {
          <div class="grilla-etiquetas">
            @for (et of etiquetas(); track et.id) {
              <article class="tarjeta-etiqueta">
                <div class="etiqueta-info">
                  <span
                    class="muestra-color"
                    [style.background-color]="et.color"
                    aria-hidden="true"
                  ></span>
                  <div>
                    <strong class="etiqueta-nombre">{{ et.nombre }}</strong>
                    <div class="etiqueta-hex"><code>{{ et.color }}</code></div>
                  </div>
                </div>
                <div class="acciones-celda">
                  @if (puedeEditarEtiqueta()) {
                    <button
                      type="button"
                      class="btn btn-secundario btn-sm"
                      (click)="abrirModalEtiqueta(et)"
                    >
                      Editar
                    </button>
                  }
                  @if (puedeEliminarEtiqueta()) {
                    <button
                      type="button"
                      class="btn btn-peligro btn-sm"
                      (click)="eliminarEtiqueta(et)"
                    >
                      Eliminar
                    </button>
                  }
                </div>
              </article>
            }
          </div>
        }
      </section>

      <!-- Bloque 2: Propiedades personalizadas dinamicas -->
      <section class="panel-superficie seccion-bloque" aria-labelledby="titulo-propiedades">
        <div class="bloque-cabecera">
          <div>
            <h2 id="titulo-propiedades" class="bloque-titulo">
              Propiedades Personalizadas (Disponibles en Formularios y Filtros Nivel 3)
            </h2>
            <p class="ayuda-campo">
              Campos tipados definidos por el administrador (<code>prop:&lt;codigo&gt;</code>) para Contactos y Empresas.
            </p>
          </div>
          <div class="acciones-celda">
            <div class="tabs-entidad" role="group" aria-label="Seleccionar entidad">
              <button
                type="button"
                class="btn btn-sm"
                [class.btn-primario]="entidadPropiedades() === 'CONTACTO'"
                [class.btn-secundario]="entidadPropiedades() !== 'CONTACTO'"
                (click)="cambiarEntidadPropiedades('CONTACTO')"
              >
                Contactos
              </button>
              <button
                type="button"
                class="btn btn-sm"
                [class.btn-primario]="entidadPropiedades() === 'EMPRESA'"
                [class.btn-secundario]="entidadPropiedades() !== 'EMPRESA'"
                (click)="cambiarEntidadPropiedades('EMPRESA')"
              >
                Empresas
              </button>
            </div>
            @if (puedeAdministrarPropiedades()) {
              <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalPropiedad()">
                + Nueva propiedad
              </button>
            }
          </div>
        </div>

        <div class="tabla-contenedor" tabindex="0" role="region" aria-label="Propiedades personalizadas">
          @if (cargandoPropiedades()) {
            <p class="estado-vacio" role="status">Cargando definiciones de propiedades...</p>
          } @else if (propiedades().length === 0) {
            <p class="estado-vacio">
              No hay propiedades personalizadas definidas para {{ entidadPropiedades() }}.
            </p>
          } @else {
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th scope="col">Etiqueta y código</th>
                  <th scope="col">Tipo de dato</th>
                  <th scope="col">Reglas</th>
                  <th scope="col">Opciones (LISTA)</th>
                  <th scope="col">Estado</th>
                  @if (puedeAdministrarPropiedades()) {
                    <th scope="col">Acciones</th>
                  }
                </tr>
              </thead>
              <tbody>
                @for (p of propiedades(); track p.id) {
                  <tr>
                    <td>
                      <div class="celda-principal">{{ p.etiqueta }}</div>
                      <div class="celda-sub"><code>prop:{{ p.codigo }}</code></div>
                    </td>
                    <td><app-badge-estado [texto]="p.tipoDato" variante="info" /></td>
                    <td>
                      <div class="acciones-celda">
                        @if (p.obligatorio) {
                          <app-badge-estado texto="Obligatorio" variante="alerta" />
                        }
                        @if (p.filtrable) {
                          <app-badge-estado texto="Filtrable N3" variante="exito" />
                        }
                      </div>
                    </td>
                    <td>
                      {{ p.opcionesJson && p.opcionesJson.length > 0 ? p.opcionesJson.join(', ') : '—' }}
                    </td>
                    <td>
                      <app-badge-estado
                        [texto]="p.activo ? 'Activa' : 'Inactiva'"
                        [variante]="p.activo ? 'exito' : 'neutro'"
                      />
                    </td>
                    @if (puedeAdministrarPropiedades()) {
                      <td>
                        <button
                          type="button"
                          class="btn btn-secundario btn-sm"
                          (click)="abrirModalPropiedad(p)"
                        >
                          Editar
                        </button>
                      </td>
                    }
                  </tr>
                }
              </tbody>
            </table>
          }
        </div>
      </section>

      <!-- Modal Etiqueta -->
      <dialog #dialogoEtiqueta class="modal-nativo" aria-labelledby="titulo-modal-etiqueta">
        <div class="modal-cabecera">
          <h2 id="titulo-modal-etiqueta" class="modal-titulo">
            {{ etiquetaEnEdicion() ? 'Editar etiqueta' : 'Nueva etiqueta CRM' }}
          </h2>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalEtiqueta()">
            Cerrar
          </button>
        </div>
        <form [formGroup]="etiquetaForm" (ngSubmit)="guardarEtiqueta()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="et-nombre">Nombre de etiqueta</label>
                <input
                  id="et-nombre"
                  type="text"
                  class="control-input"
                  formControlName="nombre"
                  maxlength="50"
                  required
                />
              </div>
              <div class="campo-form">
                <label for="et-color">Color hexadecimal (#RRGGBB)</label>
                <div class="fila-color">
                  <input
                    type="color"
                    class="selector-color"
                    aria-label="Selector visual de color"
                    [value]="etiquetaForm.controls.color.value"
                    (input)="sincronizarColor($event)"
                  />
                  <input
                    id="et-color"
                    type="text"
                    class="control-input"
                    formControlName="color"
                    maxlength="7"
                    required
                  />
                </div>
              </div>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalEtiqueta()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar etiqueta' }}
            </button>
          </div>
        </form>
      </dialog>

      <!-- Modal Propiedad Personalizada -->
      <dialog #dialogoPropiedad class="modal-nativo" aria-labelledby="titulo-modal-propiedad">
        <div class="modal-cabecera">
          <h2 id="titulo-modal-propiedad" class="modal-titulo">
            {{ propiedadEnEdicion() ? 'Editar propiedad personalizada' : 'Definir propiedad personalizada' }}
          </h2>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalPropiedad()">
            Cerrar
          </button>
        </div>
        <form [formGroup]="propiedadForm" (ngSubmit)="guardarPropiedad()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="prop-entidad">Entidad destino</label>
                <select
                  id="prop-entidad"
                  class="control-input"
                  formControlName="entidadTipo"
                >
                  <option value="CONTACTO">CONTACTO</option>
                  <option value="EMPRESA">EMPRESA</option>
                </select>
              </div>
              <div class="campo-form">
                <label for="prop-tipo">Tipo de dato</label>
                <select id="prop-tipo" class="control-input" formControlName="tipoDato">
                  @for (td of tiposDato; track td) {
                    <option [value]="td">{{ td }}</option>
                  }
                </select>
              </div>
              <div class="campo-form">
                <label for="prop-codigo">Código técnico (snake_case)</label>
                <input
                  id="prop-codigo"
                  type="text"
                  class="control-input"
                  formControlName="codigo"
                  maxlength="40"
                  placeholder="ej. presupuesto_anual"
                  required
                />
              </div>
              <div class="campo-form">
                <label for="prop-etiqueta">Etiqueta visible</label>
                <input
                  id="prop-etiqueta"
                  type="text"
                  class="control-input"
                  formControlName="etiqueta"
                  maxlength="80"
                  placeholder="Ej. Presupuesto Anual"
                  required
                />
              </div>
            </div>

            @if (propiedadForm.controls.tipoDato.value === 'LISTA') {
              <div class="campo-form">
                <label for="prop-opciones">Opciones permitidas (separadas por coma)</label>
                <input
                  id="prop-opciones"
                  type="text"
                  class="control-input"
                  formControlName="opcionesTexto"
                  placeholder="FERIA, LINKEDIN, SOCIO, WEB"
                />
              </div>
            }

            <div class="acciones-celda">
              <label class="check-linea">
                <input type="checkbox" formControlName="obligatorio" />
                <span>Campo obligatorio al guardar</span>
              </label>
              <label class="check-linea">
                <input type="checkbox" formControlName="filtrable" />
                <span>Disponible en Motor de Filtros Nivel 3</span>
              </label>
              <label class="check-linea">
                <input type="checkbox" formControlName="activo" />
                <span>Propiedad activa</span>
              </label>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalPropiedad()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar propiedad' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-catalogo {
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
    }

    .seccion-bloque {
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }

    .bloque-cabecera {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-start;
      justify-content: space-between;
      gap: var(--esp-3);
      padding: var(--esp-4) var(--esp-5);
      border-block-end: 1px solid var(--color-borde);
    }

    .bloque-titulo {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .grilla-etiquetas {
      padding: var(--esp-4) var(--esp-5);
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
      gap: var(--esp-3);
    }

    .tarjeta-etiqueta {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .etiqueta-info {
      display: flex;
      align-items: safe center;
      gap: var(--esp-3);
    }

    .muestra-color {
      inline-size: 1.5rem;
      block-size: 1.5rem;
      border-radius: var(--radio-sm);
      border: 1px solid rgba(15, 23, 42, 0.15);
      flex-shrink: 0;
    }

    .etiqueta-nombre {
      font-size: var(--fs-sm);
    }

    .etiqueta-hex {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .tabs-entidad {
      display: inline-flex;
      gap: var(--esp-1);
    }

    .celda-principal {
      font-weight: 600;
    }

    .celda-sub {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .fila-color {
      display: flex;
      gap: var(--esp-2);
      align-items: center;
    }

    .selector-color {
      inline-size: 42px;
      block-size: 38px;
      padding: 2px;
      border: 1px solid var(--color-borde-fuerte);
      border-radius: var(--radio-sm);
      background: var(--color-superficie);
      cursor: pointer;
    }
  `,
})
export class CatalogoCrmComponent implements OnInit {
  private readonly crmApi = inject(CrmApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoEtiquetaRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoEtiqueta');
  private readonly dialogoPropiedadRef =
    viewChild<ElementRef<HTMLDialogElement>>('dialogoPropiedad');

  readonly tiposDato = TIPOS_DATO_PROPIEDAD;

  readonly puedeCrearEtiqueta = computed(() => this.authService.tienePermiso('CRM:CREAR'));
  readonly puedeEditarEtiqueta = computed(() => this.authService.tienePermiso('CRM:EDITAR'));
  readonly puedeEliminarEtiqueta = computed(() => this.authService.tienePermiso('CRM:ELIMINAR'));
  readonly puedeAdministrarPropiedades = computed(() =>
    this.authService.tienePermiso('ADMIN:EDITAR')
  );

  readonly cargandoEtiquetas = signal<boolean>(true);
  readonly cargandoPropiedades = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly mensajeExito = signal<string>('');
  readonly mensajeError = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly etiquetas = signal<readonly EtiquetaItem[]>([]);
  readonly entidadPropiedades = signal<EntidadPersonalizable>('CONTACTO');
  readonly propiedades = signal<readonly PropiedadDefItem[]>([]);

  readonly etiquetaEnEdicion = signal<EtiquetaItem | null>(null);
  readonly propiedadEnEdicion = signal<PropiedadDefItem | null>(null);

  readonly etiquetaForm = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(50)]],
    color: ['#0F766E', [Validators.required, Validators.pattern(/^#[0-9A-Fa-f]{6}$/)]],
  });

  readonly propiedadForm = this.fb.group({
    entidadTipo: ['CONTACTO' as EntidadPersonalizable],
    codigo: ['', [Validators.required, Validators.pattern(/^[a-z][a-z0-9_]*$/)]],
    etiqueta: ['', [Validators.required, Validators.maxLength(80)]],
    tipoDato: ['TEXTO' as TipoDatoPropiedad],
    opcionesTexto: [''],
    obligatorio: [false],
    filtrable: [true],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargarEtiquetas();
    this.cargarPropiedades();
  }

  cambiarEntidadPropiedades(entidad: EntidadPersonalizable): void {
    this.entidadPropiedades.set(entidad);
    this.cargarPropiedades();
  }

  sincronizarColor(ev: Event): void {
    const val = (ev.target as HTMLInputElement).value.toUpperCase();
    this.etiquetaForm.controls.color.setValue(val);
  }

  abrirModalEtiqueta(etiqueta?: EtiquetaItem): void {
    this.errorModal.set('');
    this.etiquetaEnEdicion.set(etiqueta ?? null);
    this.etiquetaForm.reset({
      nombre: etiqueta?.nombre ?? '',
      color: etiqueta?.color ?? '#0F766E',
    });
    this.mostrarDialogo(this.dialogoEtiquetaRef()?.nativeElement);
  }

  cerrarModalEtiqueta(): void {
    this.ocultarDialogo(this.dialogoEtiquetaRef()?.nativeElement);
  }

  guardarEtiqueta(): void {
    if (this.etiquetaForm.invalid) {
      this.errorModal.set('Ingrese un nombre válido y un color hexadecimal (#RRGGBB).');
      return;
    }
    const raw = this.etiquetaForm.getRawValue();
    const payload = {
      nombre: raw.nombre.trim(),
      color: raw.color.trim().toUpperCase(),
    };
    const actual = this.etiquetaEnEdicion();
    this.guardando.set(true);
    this.errorModal.set('');

    const obs$ = actual
      ? this.crmApi.actualizarEtiqueta(actual.id, payload)
      : this.crmApi.crearEtiqueta(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (res) => {
        this.guardando.set(false);
        this.cerrarModalEtiqueta();
        this.mensajeExito.set(`Etiqueta '${res.nombre}' guardada correctamente.`);
        this.cargarEtiquetas();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la etiqueta.'));
      },
    });
  }

  eliminarEtiqueta(etiqueta: EtiquetaItem): void {
    this.mensajeError.set('');
    this.crmApi
      .eliminarEtiqueta(etiqueta.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(`Etiqueta '${etiqueta.nombre}' eliminada.`);
          this.cargarEtiquetas();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo eliminar la etiqueta.'));
        },
      });
  }

  abrirModalPropiedad(prop?: PropiedadDefItem): void {
    this.errorModal.set('');
    this.propiedadEnEdicion.set(prop ?? null);
    this.propiedadForm.reset({
      entidadTipo: prop?.entidadTipo ?? this.entidadPropiedades(),
      codigo: prop?.codigo ?? '',
      etiqueta: prop?.etiqueta ?? '',
      tipoDato: prop?.tipoDato ?? 'TEXTO',
      opcionesTexto: prop?.opcionesJson ? prop.opcionesJson.join(', ') : '',
      obligatorio: prop?.obligatorio ?? false,
      filtrable: prop?.filtrable ?? true,
      activo: prop?.activo ?? true,
    });
    if (prop) {
      this.propiedadForm.controls.entidadTipo.disable();
      this.propiedadForm.controls.tipoDato.disable();
    } else {
      this.propiedadForm.controls.entidadTipo.enable();
      this.propiedadForm.controls.tipoDato.enable();
    }
    this.mostrarDialogo(this.dialogoPropiedadRef()?.nativeElement);
  }

  cerrarModalPropiedad(): void {
    this.ocultarDialogo(this.dialogoPropiedadRef()?.nativeElement);
  }

  guardarPropiedad(): void {
    if (this.propiedadForm.invalid) {
      this.errorModal.set(
        'Revise el código técnico (snake_case en minúscula iniciando con letra) y la etiqueta.'
      );
      return;
    }
    const raw = this.propiedadForm.getRawValue();
    let opcionesJson: readonly string[] | null = null;
    if (raw.tipoDato === 'LISTA') {
      const lista = raw.opcionesTexto
        .split(',')
        .map((s) => s.trim())
        .filter((s) => s.length > 0);
      if (lista.length === 0) {
        this.errorModal.set('Las propiedades de tipo LISTA requieren al menos una opción.');
        return;
      }
      opcionesJson = lista;
    }

    const payload = {
      entidadTipo: raw.entidadTipo,
      codigo: raw.codigo.trim().toLowerCase(),
      etiqueta: raw.etiqueta.trim(),
      tipoDato: raw.tipoDato,
      obligatorio: raw.obligatorio,
      filtrable: raw.filtrable,
      opcionesJson,
      activo: raw.activo,
    };

    const actual = this.propiedadEnEdicion();
    this.guardando.set(true);
    this.errorModal.set('');

    const obs$ = actual
      ? this.crmApi.actualizarPropiedad(actual.id, payload)
      : this.crmApi.crearPropiedad(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (res) => {
        this.guardando.set(false);
        this.cerrarModalPropiedad();
        this.mensajeExito.set(`Propiedad '${res.etiqueta}' guardada correctamente.`);
        this.entidadPropiedades.set(res.entidadTipo);
        this.cargarPropiedades();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(
          extraerMensajeError(err, 'No se pudo guardar la propiedad personalizada.')
        );
      },
    });
  }

  private cargarEtiquetas(): void {
    this.cargandoEtiquetas.set(true);
    this.crmApi
      .listarEtiquetas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.etiquetas.set(lista);
          this.cargandoEtiquetas.set(false);
        },
        error: (err: unknown) => {
          this.cargandoEtiquetas.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las etiquetas.'));
        },
      });
  }

  private cargarPropiedades(): void {
    this.cargandoPropiedades.set(true);
    this.crmApi
      .listarPropiedades(this.entidadPropiedades(), false)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.propiedades.set(lista);
          this.cargandoPropiedades.set(false);
        },
        error: (err: unknown) => {
          this.cargandoPropiedades.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las propiedades.'));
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
