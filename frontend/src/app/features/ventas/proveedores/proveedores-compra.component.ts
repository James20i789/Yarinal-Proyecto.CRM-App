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
import { ProveedorItem } from '../../../core/models/compra-venta.models';
import { CompraApiService } from '../../../core/services/compra-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-proveedores-compra',
  imports: [ReactiveFormsModule, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-prov">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Directorio de Proveedores (M8)</h2>
          <p class="dato-sec">Proveedores habilitados para emisión de órdenes de compra y recepción de mercadería.</p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
            + Nuevo proveedor
          </button>
        }
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="panel-superficie tabla-contenedor">
        @if (cargando()) {
          <div class="estado-vacio" role="status">Cargando proveedores...</div>
        } @else if (proveedores().length === 0) {
          <div class="estado-vacio">No hay proveedores registrados.</div>
        } @else {
          <table class="tabla-datos">
            <thead>
              <tr>
                <th>Razón Social / Comercial</th>
                <th>RUC</th>
                <th>Contacto</th>
                <th>Condición de pago</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              @for (p of proveedores(); track p.id) {
                <tr>
                  <td>
                    <strong>{{ p.razonSocial }}</strong>
                    @if (p.nombreComercial) {
                      <div class="dato-sec">{{ p.nombreComercial }}</div>
                    }
                  </td>
                  <td><code>{{ p.ruc }}</code></td>
                  <td>
                    <div>{{ p.contactoNombre || '—' }}</div>
                    <div class="dato-sec">{{ p.email || '' }} {{ p.telefono || '' }}</div>
                  </td>
                  <td>{{ p.condicionPagoDias }} días</td>
                  <td>
                    <app-badge-estado [texto]="p.activo ? 'Activo' : 'Inactivo'" [variante]="p.activo ? 'exito' : 'neutro'" />
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>

      <dialog #modalProv class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nuevo proveedor</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModal()">Cerrar</button>
        </div>
        <form [formGroup]="formProv" (ngSubmit)="guardarProveedor()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="pr-raz">Razón social *</label>
                <input id="pr-raz" class="control-input" formControlName="razonSocial" />
              </div>
              <div class="campo-formulario">
                <label for="pr-ruc">RUC *</label>
                <input id="pr-ruc" class="control-input" formControlName="ruc" />
              </div>
              <div class="campo-formulario">
                <label for="pr-com">Nombre comercial</label>
                <input id="pr-com" class="control-input" formControlName="nombreComercial" />
              </div>
              <div class="campo-formulario">
                <label for="pr-cto">Persona de contacto</label>
                <input id="pr-cto" class="control-input" formControlName="contactoNombre" />
              </div>
              <div class="campo-formulario">
                <label for="pr-ema">Correo</label>
                <input id="pr-ema" type="email" class="control-input" formControlName="email" />
              </div>
              <div class="campo-formulario">
                <label for="pr-dias">Días de crédito</label>
                <input id="pr-dias" type="number" min="0" class="control-input" formControlName="condicionPagoDias" />
              </div>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModal()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formProv.invalid">Guardar</button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-prov { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-lg); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
  `,
})
export class ProveedoresCompraComponent implements OnInit {
  private readonly compraApi = inject(CompraApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalRef = viewChild<ElementRef<HTMLDialogElement>>('modalProv');

  readonly puedeCrear = computed(() => this.authService.tienePermiso('COMPRA:CREAR'));
  readonly proveedores = signal<readonly ProveedorItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');

  readonly formProv = this.fb.group({
    razonSocial: ['', [Validators.required, Validators.maxLength(200)]],
    ruc: ['', [Validators.required, Validators.maxLength(20)]],
    nombreComercial: [''],
    contactoNombre: [''],
    email: [''],
    condicionPagoDias: [30, [Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargarProveedores();
  }

  cargarProveedores(): void {
    this.cargando.set(true);
    this.compraApi
      .listarProveedores()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.proveedores.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los proveedores.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.errorModal.set('');
    this.formProv.reset({ razonSocial: '', ruc: '', nombreComercial: '', contactoNombre: '', email: '', condicionPagoDias: 30 });
    this.modalRef()?.nativeElement.showModal?.();
  }

  cerrarModal(): void {
    this.modalRef()?.nativeElement.close?.();
  }

  guardarProveedor(): void {
    if (this.formProv.invalid) return;
    const v = this.formProv.getRawValue();
    this.guardando.set(true);
    this.compraApi
      .crearProveedor({
        razonSocial: v.razonSocial.trim(),
        nombreComercial: v.nombreComercial.trim() || null,
        ruc: v.ruc.trim(),
        email: v.email.trim() || null,
        telefono: null,
        direccion: null,
        contactoNombre: v.contactoNombre.trim() || null,
        condicionPagoDias: Number(v.condicionPagoDias),
        activo: true,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarModal();
          this.mensajeExito.set('Proveedor registrado.');
          this.cargarProveedores();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo registrar el proveedor.'));
        },
      });
  }
}
