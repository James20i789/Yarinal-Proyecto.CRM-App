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
import { forkJoin } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import {
  ImpuestoItem,
  SerieDocumentoItem,
  TipoDocumentoSerie,
  TipoImpuesto,
} from '../../../core/models/admin.models';
import { extraerMensajeError } from '../../../core/models/api.models';
import { AdminApiService } from '../../../core/services/admin-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

const TIPOS_DOCUMENTO: readonly TipoDocumentoSerie[] = [
  'COT',
  'PED',
  'FAC',
  'NC',
  'OC',
  'REC',
  'ENT',
  'DEV',
  'TKT',
  'CNT',
  'PAG',
];

@Component({
  selector: 'app-configuracion-admin',
  imports: [ReactiveFormsModule, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="cfg-escenario">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">
          Cargando configuración de empresa, impuestos y series documentales...
        </div>
      } @else {
        <!-- 1. Configuracion unica de empresa -->
        <section class="panel-superficie cfg-bloque" aria-labelledby="titulo-cfg-emp">
          <header class="cfg-cabecera">
            <div>
              <h2 id="titulo-cfg-emp" class="seccion-titulo">Datos Fiscales y Regionales de Empresa</h2>
              <p class="ayuda-campo">
                Parámetros globales de moneda ISO 4217, zona horaria de presentación e impuesto predeterminado.
              </p>
            </div>
          </header>

          <form [formGroup]="empresaForm" (ngSubmit)="guardarEmpresa()" class="cfg-form">
            <div class="grilla-form">
              <div class="campo-form">
                <label for="cfg-comercial">Nombre comercial</label>
                <input
                  id="cfg-comercial"
                  type="text"
                  class="control-input"
                  formControlName="nombreComercial"
                  [readonly]="!puedeEditar()"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cfg-razon">Razón social</label>
                <input
                  id="cfg-razon"
                  type="text"
                  class="control-input"
                  formControlName="razonSocial"
                  [readonly]="!puedeEditar()"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cfg-ruc">RUC / Identificador fiscal</label>
                <input
                  id="cfg-ruc"
                  type="text"
                  class="control-input"
                  formControlName="ruc"
                  [readonly]="!puedeEditar()"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cfg-moneda">Moneda base (ISO 4217)</label>
                <input
                  id="cfg-moneda"
                  type="text"
                  maxlength="3"
                  class="control-input"
                  formControlName="moneda"
                  [readonly]="!puedeEditar()"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cfg-tz">Zona horaria</label>
                <input
                  id="cfg-tz"
                  type="text"
                  class="control-input"
                  formControlName="zonaHoraria"
                  [readonly]="!puedeEditar()"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cfg-impuesto">Impuesto por defecto</label>
                <select
                  id="cfg-impuesto"
                  class="control-input"
                  formControlName="impuestoDefectoId"
                >
                  @for (imp of impuestosActivos(); track imp.id) {
                    <option [ngValue]="imp.id">
                      {{ imp.nombre }} ({{ imp.codigo }} · {{ imp.tasa }}%)
                    </option>
                  }
                </select>
              </div>

              <div class="campo-form">
                <label for="cfg-direccion">Dirección fiscal</label>
                <input
                  id="cfg-direccion"
                  type="text"
                  class="control-input"
                  formControlName="direccionFiscal"
                  [readonly]="!puedeEditar()"
                />
              </div>

              <div class="campo-form">
                <label for="cfg-telefono">Teléfono corporativo</label>
                <input
                  id="cfg-telefono"
                  type="tel"
                  class="control-input"
                  formControlName="telefono"
                  [readonly]="!puedeEditar()"
                />
              </div>

              <div class="campo-form">
                <label for="cfg-email">Correo de contacto</label>
                <input
                  id="cfg-email"
                  type="email"
                  class="control-input"
                  formControlName="emailContacto"
                  [readonly]="!puedeEditar()"
                />
              </div>
            </div>

            @if (puedeEditar()) {
              <div class="cfg-pie">
                <button type="submit" class="btn btn-primario" [disabled]="guardando()">
                  {{ guardando() ? 'Guardando...' : 'Guardar configuración de empresa' }}
                </button>
              </div>
            }
          </form>
        </section>

        <!-- 2. Impuestos configurables -->
        <section class="panel-superficie" aria-labelledby="titulo-impuestos">
          <header class="cfg-cabecera cfg-cabecera-borde">
            <div>
              <h2 id="titulo-impuestos" class="seccion-titulo">Impuestos Configurables</h2>
              <p class="ayuda-campo">Soporta regímenes AFECTO (ej. IGV 18%), EXONERADO (0%) e INAFECTO (0%).</p>
            </div>
            @if (puedeCrear()) {
              <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalImpuesto()">
                + Nuevo impuesto
              </button>
            }
          </header>

          <div tabindex="0" role="region" aria-labelledby="titulo-impuestos" class="tabla-contenedor">
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th scope="col">Código</th>
                  <th scope="col">Nombre</th>
                  <th scope="col">Tipo</th>
                  <th scope="col">Tasa (%)</th>
                  <th scope="col">Estado</th>
                  @if (puedeEditar()) {
                    <th scope="col">Acciones</th>
                  }
                </tr>
              </thead>
              <tbody>
                @for (imp of impuestos(); track imp.id) {
                  <tr>
                    <td><code>{{ imp.codigo }}</code></td>
                    <td>
                      <strong>{{ imp.nombre }}</strong>
                      @if (imp.porDefecto) {
                        <app-badge-estado texto="Predeterminado" variante="info" />
                      }
                    </td>
                    <td>{{ imp.tipo }}</td>
                    <td>{{ imp.tasa }}%</td>
                    <td>
                      <app-badge-estado
                        [texto]="imp.activo ? 'Activo' : 'Inactivo'"
                        [variante]="imp.activo ? 'exito' : 'neutro'"
                      />
                    </td>
                    @if (puedeEditar()) {
                      <td>
                        <button
                          type="button"
                          class="btn btn-secundario btn-sm"
                          (click)="abrirModalImpuesto(imp)"
                        >
                          Editar
                        </button>
                      </td>
                    }
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </section>

        <!-- 3. Series y correlativos transaccionales -->
        <section class="panel-superficie" aria-labelledby="titulo-series">
          <header class="cfg-cabecera cfg-cabecera-borde">
            <div>
              <h2 id="titulo-series" class="seccion-titulo">Series y Correlativos de Documentos</h2>
              <p class="ayuda-campo">
                Numeración transaccional con bloqueo pesimista sin huecos ni duplicados.
              </p>
            </div>
            @if (puedeCrear()) {
              <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalSerie()">
                + Nueva serie
              </button>
            }
          </header>

          <div tabindex="0" role="region" aria-labelledby="titulo-series" class="tabla-contenedor">
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th scope="col">Tipo</th>
                  <th scope="col">Serie</th>
                  <th scope="col">Correlativo actual</th>
                  <th scope="col">Próximo número</th>
                  <th scope="col">Estado</th>
                  @if (puedeEditar()) {
                    <th scope="col">Acciones</th>
                  }
                </tr>
              </thead>
              <tbody>
                @for (s of series(); track s.id) {
                  <tr>
                    <td><code>{{ s.tipoDocumento }}</code></td>
                    <td><strong>{{ s.serie }}</strong></td>
                    <td>{{ s.correlativoActual }}</td>
                    <td><code>{{ s.proximoEjemplo }}</code></td>
                    <td>
                      <app-badge-estado
                        [texto]="s.activo ? 'Activa' : 'Inactiva'"
                        [variante]="s.activo ? 'exito' : 'neutro'"
                      />
                    </td>
                    @if (puedeEditar()) {
                      <td>
                        <button
                          type="button"
                          class="btn btn-secundario btn-sm"
                          (click)="abrirModalSerie(s)"
                        >
                          Editar
                        </button>
                      </td>
                    }
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </section>
      }

      <!-- Dialogo Impuesto -->
      <dialog #dialogoImpuesto class="modal-nativo" aria-labelledby="titulo-modal-imp">
        <div class="modal-cabecera">
          <h1 id="titulo-modal-imp" class="modal-titulo">
            {{ impuestoEnEdicion() ? 'Editar impuesto' : 'Nuevo impuesto' }}
          </h1>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDialogoImpuesto()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="impuestoForm" (ngSubmit)="guardarImpuesto()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="imp-codigo">Código</label>
                <input id="imp-codigo" type="text" class="control-input" formControlName="codigo" required />
              </div>
              <div class="campo-form">
                <label for="imp-nombre">Nombre</label>
                <input id="imp-nombre" type="text" class="control-input" formControlName="nombre" required />
              </div>
              <div class="campo-form">
                <label for="imp-tipo">Tipo</label>
                <select
                  id="imp-tipo"
                  class="control-input"
                  formControlName="tipo"
                  (change)="ajustarTasaPorTipo()"
                >
                  <option value="AFECTO">AFECTO</option>
                  <option value="EXONERADO">EXONERADO</option>
                  <option value="INAFECTO">INAFECTO</option>
                </select>
              </div>
              <div class="campo-form">
                <label for="imp-tasa">Tasa (%)</label>
                <input
                  id="imp-tasa"
                  type="number"
                  step="0.01"
                  min="0"
                  max="100"
                  class="control-input"
                  formControlName="tasa"
                  [readonly]="impuestoForm.controls.tipo.value !== 'AFECTO'"
                />
              </div>
            </div>
            <label class="check-linea">
              <input type="checkbox" formControlName="porDefecto" />
              <span>Marcar como impuesto predeterminado para nuevos productos</span>
            </label>
            <label class="check-linea">
              <input type="checkbox" formControlName="activo" />
              <span>Impuesto activo</span>
            </label>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarDialogoImpuesto()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              Guardar impuesto
            </button>
          </div>
        </form>
      </dialog>

      <!-- Dialogo Serie Documental -->
      <dialog #dialogoSerie class="modal-nativo" aria-labelledby="titulo-modal-serie">
        <div class="modal-cabecera">
          <h1 id="titulo-modal-serie" class="modal-titulo">
            {{ serieEnEdicion() ? 'Editar serie documental' : 'Nueva serie documental' }}
          </h1>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDialogoSerie()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="serieForm" (ngSubmit)="guardarSerie()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="ser-tipo">Tipo de documento</label>
                <select id="ser-tipo" class="control-input" formControlName="tipoDocumento">
                  @for (t of tiposDocumento; track t) {
                    <option [value]="t">{{ t }}</option>
                  }
                </select>
              </div>
              <div class="campo-form">
                <label for="ser-codigo">Serie (alfanumérico mayúsculas)</label>
                <input id="ser-codigo" type="text" maxlength="10" class="control-input" formControlName="serie" required />
              </div>
              <div class="campo-form">
                <label for="ser-long">Longitud correlativo (4 a 10)</label>
                <input id="ser-long" type="number" min="4" max="10" class="control-input" formControlName="longitudCorrelativo" required />
              </div>
            </div>
            <label class="check-linea">
              <input type="checkbox" formControlName="activo" />
              <span>Serie habilitada para emisión</span>
            </label>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarDialogoSerie()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              Guardar serie
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .cfg-escenario {
      display: flex;
      flex-direction: column;
      gap: var(--esp-5);
    }

    .cfg-bloque {
      padding: var(--esp-5);
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .cfg-cabecera {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-3);
    }

    .cfg-cabecera-borde {
      padding: var(--esp-4) var(--esp-5);
      border-block-end: 1px solid var(--color-borde);
    }

    .seccion-titulo {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .cfg-form {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .cfg-pie {
      display: flex;
      justify-content: flex-end;
    }
  `,
})
export class ConfiguracionAdminComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoImpuestoRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoImpuesto');
  private readonly dialogoSerieRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoSerie');

  readonly tiposDocumento = TIPOS_DOCUMENTO;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('ADMIN:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('ADMIN:EDITAR'));

  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly mensajeExito = signal<string>('');
  readonly mensajeError = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly impuestos = signal<readonly ImpuestoItem[]>([]);
  readonly impuestosActivos = computed(() => this.impuestos().filter((i) => i.activo));
  readonly series = signal<readonly SerieDocumentoItem[]>([]);

  readonly impuestoEnEdicion = signal<ImpuestoItem | null>(null);
  readonly serieEnEdicion = signal<SerieDocumentoItem | null>(null);

  readonly empresaForm = this.fb.group({
    nombreComercial: ['', [Validators.required, Validators.maxLength(150)]],
    razonSocial: ['', [Validators.required, Validators.maxLength(200)]],
    ruc: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(20)]],
    direccionFiscal: [''],
    telefono: [''],
    emailContacto: [''],
    moneda: ['PEN', [Validators.required, Validators.pattern(/^[A-Za-z]{3}$/)]],
    zonaHoraria: ['America/Lima', [Validators.required]],
    impuestoDefectoId: [1, [Validators.required]],
    logoUrl: [''],
  });

  readonly impuestoForm = this.fb.group({
    codigo: ['', [Validators.required, Validators.maxLength(20)]],
    nombre: ['', [Validators.required, Validators.maxLength(80)]],
    tipo: ['AFECTO' as TipoImpuesto, [Validators.required]],
    tasa: [18, [Validators.required, Validators.min(0), Validators.max(100)]],
    porDefecto: [false],
    activo: [true],
  });

  readonly serieForm = this.fb.group({
    tipoDocumento: ['FAC' as TipoDocumentoSerie, [Validators.required]],
    serie: ['', [Validators.required, Validators.maxLength(10)]],
    longitudCorrelativo: [6, [Validators.required, Validators.min(4), Validators.max(10)]],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargarTodo();
  }

  guardarEmpresa(): void {
    if (this.empresaForm.invalid) {
      this.mensajeError.set('Revise los datos obligatorios de la configuración de empresa.');
      return;
    }

    const v = this.empresaForm.getRawValue();
    this.guardando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');

    this.adminApi
      .actualizarConfiguracionEmpresa({
        nombreComercial: v.nombreComercial.trim(),
        razonSocial: v.razonSocial.trim(),
        ruc: v.ruc.trim(),
        direccionFiscal: v.direccionFiscal.trim() || null,
        telefono: v.telefono.trim() || null,
        emailContacto: v.emailContacto.trim() || null,
        moneda: v.moneda.trim().toUpperCase(),
        zonaHoraria: v.zonaHoraria.trim(),
        impuestoDefectoId: v.impuestoDefectoId,
        logoUrl: v.logoUrl.trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.mensajeExito.set('Configuración de empresa actualizada y registrada en auditoría.');
          this.cargarTodo();
        },
        error: (err: unknown) => {
          this.guardando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo actualizar la configuración de empresa.')
          );
        },
      });
  }

  ajustarTasaPorTipo(): void {
    if (this.impuestoForm.controls.tipo.value !== 'AFECTO') {
      this.impuestoForm.controls.tasa.setValue(0);
    }
  }

  abrirModalImpuesto(impuesto?: ImpuestoItem): void {
    this.impuestoEnEdicion.set(impuesto ?? null);
    this.errorModal.set('');
    if (impuesto) {
      this.impuestoForm.reset({
        codigo: impuesto.codigo,
        nombre: impuesto.nombre,
        tipo: impuesto.tipo,
        tasa: impuesto.tasa,
        porDefecto: impuesto.porDefecto,
        activo: impuesto.activo,
      });
    } else {
      this.impuestoForm.reset({
        codigo: '',
        nombre: '',
        tipo: 'AFECTO',
        tasa: 18,
        porDefecto: false,
        activo: true,
      });
    }
    this.mostrarDialogo(this.dialogoImpuestoRef()?.nativeElement);
  }

  cerrarDialogoImpuesto(): void {
    this.ocultarDialogo(this.dialogoImpuestoRef()?.nativeElement);
  }

  guardarImpuesto(): void {
    if (this.impuestoForm.invalid) {
      this.errorModal.set('Complete los datos del impuesto.');
      return;
    }
    const v = this.impuestoForm.getRawValue();
    const payload = {
      codigo: v.codigo.trim().toUpperCase(),
      nombre: v.nombre.trim(),
      tipo: v.tipo,
      tasa: v.tipo === 'AFECTO' ? Number(v.tasa) : 0,
      porDefecto: v.porDefecto,
      activo: v.activo,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    const edicion = this.impuestoEnEdicion();
    const obs$ = edicion
      ? this.adminApi.actualizarImpuesto(edicion.id, payload)
      : this.adminApi.crearImpuesto(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (guardado) => {
        this.guardando.set(false);
        this.cerrarDialogoImpuesto();
        this.mensajeExito.set(`Impuesto '${guardado.codigo}' guardado correctamente.`);
        this.cargarTodo();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar el impuesto.'));
      },
    });
  }

  abrirModalSerie(serie?: SerieDocumentoItem): void {
    this.serieEnEdicion.set(serie ?? null);
    this.errorModal.set('');
    if (serie) {
      this.serieForm.reset({
        tipoDocumento: serie.tipoDocumento,
        serie: serie.serie,
        longitudCorrelativo: serie.longitudCorrelativo,
        activo: serie.activo,
      });
    } else {
      this.serieForm.reset({
        tipoDocumento: 'FAC',
        serie: '',
        longitudCorrelativo: 6,
        activo: true,
      });
    }
    this.mostrarDialogo(this.dialogoSerieRef()?.nativeElement);
  }

  cerrarDialogoSerie(): void {
    this.ocultarDialogo(this.dialogoSerieRef()?.nativeElement);
  }

  guardarSerie(): void {
    if (this.serieForm.invalid) {
      this.errorModal.set('Complete los campos de la serie documental.');
      return;
    }
    const v = this.serieForm.getRawValue();
    const payload = {
      tipoDocumento: v.tipoDocumento,
      serie: v.serie.trim().toUpperCase(),
      longitudCorrelativo: Number(v.longitudCorrelativo),
      activo: v.activo,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    const edicion = this.serieEnEdicion();
    const obs$ = edicion
      ? this.adminApi.actualizarSerie(edicion.id, payload)
      : this.adminApi.crearSerie(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (guardada) => {
        this.guardando.set(false);
        this.cerrarDialogoSerie();
        this.mensajeExito.set(`Serie '${guardada.serie}' guardada correctamente.`);
        this.cargarTodo();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la serie.'));
      },
    });
  }

  private cargarTodo(): void {
    this.cargando.set(true);
    forkJoin({
      empresa: this.adminApi.obtenerConfiguracionEmpresa(),
      impuestos: this.adminApi.listarImpuestos(undefined, 0, 50),
      series: this.adminApi.listarSeries(undefined, 0, 50),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ empresa, impuestos, series }) => {
          this.impuestos.set(impuestos.content);
          this.series.set(series.content);
          this.empresaForm.reset({
            nombreComercial: empresa.nombreComercial,
            razonSocial: empresa.razonSocial,
            ruc: empresa.ruc,
            direccionFiscal: empresa.direccionFiscal ?? '',
            telefono: empresa.telefono ?? '',
            emailContacto: empresa.emailContacto ?? '',
            moneda: empresa.moneda,
            zonaHoraria: empresa.zonaHoraria,
            impuestoDefectoId: empresa.impuestoDefecto.id,
            logoUrl: empresa.logoUrl ?? '',
          });
          if (!this.puedeEditar()) {
            this.empresaForm.controls.impuestoDefectoId.disable();
          } else {
            this.empresaForm.controls.impuestoDefectoId.enable();
          }
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo cargar la configuración administrativa.')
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
