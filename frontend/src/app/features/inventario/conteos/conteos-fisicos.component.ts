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
import { AuthService } from '../../../core/auth/auth.service';
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  AlmacenItem,
  ConteoFisicoItem,
  UbicacionItem,
  varianteEstadoConteo,
} from '../../../core/models/catalogo-inventario.models';
import { InventarioApiService } from '../../../core/services/inventario-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-conteos-fisicos',
  imports: [ReactiveFormsModule, DatePipe, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-conteos">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Conteos Físicos de Inventario</h2>
          <p class="dato-sec">
            Al aprobar un conteo (requiere permiso <code>INVENTARIO:APROBAR</code>), las diferencias generan ajustes inmutables en el kardex.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalConteo()">
            + Nuevo conteo físico
          </button>
        }
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Cargando conteos físicos...</div>
      } @else if (conteos().length === 0) {
        <div class="panel-superficie estado-vacio">No hay conteos físicos registrados aún.</div>
      } @else {
        <div class="lista-conteos">
          @for (c of conteos(); track c.id) {
            <section class="panel-superficie tarjeta-conteo">
              <header class="conteo-cab">
                <div>
                  <code>{{ c.codigoDocumento }}</code>
                  <h3>{{ c.almacenNombre }}</h3>
                  <div class="dato-sec">
                    Creado: {{ c.fechaCreacion | date:'yyyy-MM-dd HH:mm' }}
                    @if (c.aprobadoPorNombre) {
                      · Aprobado por {{ c.aprobadoPorNombre }} ({{ c.fechaAprobacion | date:'yyyy-MM-dd HH:mm' }})
                    }
                  </div>
                </div>
                <div class="acciones-barra">
                  <app-badge-estado [texto]="c.estado" [variante]="varianteEstado(c.estado)" />
                  @if (puedeAprobar() && (c.estado === 'EN_CONTEO' || c.estado === 'BORRADOR')) {
                    <button
                      type="button"
                      class="btn btn-primario btn-sm"
                      [disabled]="aprobando()"
                      (click)="aprobarConteo(c)"
                    >
                      Aprobar y ajustar stock
                    </button>
                  }
                </div>
              </header>

              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Ubicación</th>
                    <th>Sistema</th>
                    <th>Contado</th>
                    <th>Diferencia</th>
                  </tr>
                </thead>
                <tbody>
                  @for (l of c.lineas; track l.id) {
                    <tr>
                      <td><code>{{ l.sku }}</code></td>
                      <td><code>{{ l.ubicacionCodigo }}</code></td>
                      <td>{{ l.cantSistema | number:'1.0-4' }}</td>
                      <td>{{ l.cantContada | number:'1.0-4' }}</td>
                      <td>
                        <app-badge-estado
                          [texto]="(l.diferencia > 0 ? '+' : '') + (l.diferencia | number:'1.0-4')"
                          [variante]="l.diferencia === 0 ? 'neutro' : l.diferencia > 0 ? 'exito' : 'error'"
                        />
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </section>
          }
        </div>
      }

      <!-- Modal Nuevo Conteo -->
      <dialog #modalConteo class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Registrar conteo físico</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalConteo()">Cerrar</button>
        </div>
        <form [formGroup]="formConteo" (ngSubmit)="guardarConteo()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="ct-alm">Almacén *</label>
                <select id="ct-alm" class="control-input" formControlName="almacenId">
                  @for (a of almacenes(); track a.id) {
                    <option [ngValue]="a.id">{{ a.codigo }} — {{ a.nombre }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="ct-ubi">Ubicación *</label>
                <select id="ct-ubi" class="control-input" formControlName="ubicacionId">
                  @for (u of ubicaciones(); track u.id) {
                    <option [ngValue]="u.id">{{ u.almacenCodigo }} / {{ u.codigo }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="ct-var">ID Variante *</label>
                <input id="ct-var" type="number" min="1" class="control-input" formControlName="varianteId" />
              </div>
              <div class="campo-formulario">
                <label for="ct-cant">Cantidad contada *</label>
                <input id="ct-cant" type="number" step="0.0001" min="0" class="control-input" formControlName="cantContada" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="ct-obs">Observaciones</label>
              <input id="ct-obs" class="control-input" formControlName="observaciones" />
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalConteo()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formConteo.invalid">
              Guardar conteo
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-conteos { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-lg); }
    .lista-conteos { display: flex; flex-direction: column; gap: var(--esp-4); }
    .tarjeta-conteo { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .conteo-cab { display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: var(--esp-3); }
    .conteo-cab h3 { margin: var(--esp-1) 0 0; font-size: var(--fs-md); }
    .acciones-barra { display: flex; align-items: safe center; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
  `,
})
export class ConteosFisicosComponent implements OnInit {
  private readonly invApi = inject(InventarioApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalRef = viewChild<ElementRef<HTMLDialogElement>>('modalConteo');

  readonly varianteEstado = varianteEstadoConteo;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('INVENTARIO:CREAR'));
  readonly puedeAprobar = computed(() => this.authService.tienePermiso('INVENTARIO:APROBAR'));

  readonly almacenes = signal<readonly AlmacenItem[]>([]);
  readonly ubicaciones = signal<readonly UbicacionItem[]>([]);
  readonly conteos = signal<readonly ConteoFisicoItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly aprobando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');

  readonly formConteo = this.fb.group({
    almacenId: [0, [Validators.required, Validators.min(1)]],
    ubicacionId: [0, [Validators.required, Validators.min(1)]],
    varianteId: [1, [Validators.required, Validators.min(1)]],
    cantContada: [0, [Validators.required, Validators.min(0)]],
    observaciones: [''],
  });

  ngOnInit(): void {
    this.invApi
      .listarAlmacenes()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (a) => this.almacenes.set(a), error: () => this.almacenes.set([]) });
    this.invApi
      .listarUbicaciones()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (u) => this.ubicaciones.set(u), error: () => this.ubicaciones.set([]) });
    this.cargarConteos();
  }

  cargarConteos(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.invApi
      .listarConteos()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.conteos.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los conteos físicos.'));
        },
      });
  }

  abrirModalConteo(): void {
    this.errorModal.set('');
    this.formConteo.reset({
      almacenId: this.almacenes()[0]?.id ?? 0,
      ubicacionId: this.ubicaciones()[0]?.id ?? 0,
      varianteId: 1,
      cantContada: 0,
      observaciones: '',
    });
    this.modalRef()?.nativeElement.showModal?.();
  }

  cerrarModalConteo(): void {
    this.modalRef()?.nativeElement.close?.();
  }

  guardarConteo(): void {
    if (this.formConteo.invalid) return;
    const v = this.formConteo.getRawValue();
    this.guardando.set(true);
    this.errorModal.set('');
    this.invApi
      .crearConteo({
        almacenId: Number(v.almacenId),
        observaciones: v.observaciones.trim() || null,
        lineas: [
          {
            varianteId: Number(v.varianteId),
            ubicacionId: Number(v.ubicacionId),
            loteId: null,
            cantContada: Number(v.cantContada),
          },
        ],
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalConteo();
          this.mensajeExito.set(`Conteo ${res.codigoDocumento} creado.`);
          this.cargarConteos();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear el conteo físico.'));
        },
      });
  }

  aprobarConteo(c: ConteoFisicoItem): void {
    this.aprobando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.invApi
      .aprobarConteo(c.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.aprobando.set(false);
          this.mensajeExito.set(`Conteo ${res.codigoDocumento} aprobado y stock ajustado en kardex.`);
          this.cargarConteos();
        },
        error: (err) => {
          this.aprobando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo aprobar el conteo físico.'));
        },
      });
  }
}
