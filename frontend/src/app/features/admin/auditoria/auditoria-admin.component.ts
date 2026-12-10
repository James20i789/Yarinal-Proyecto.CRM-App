import { DatePipe } from '@angular/common';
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
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { AuditoriaItem } from '../../../core/models/admin.models';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import { AdminApiService } from '../../../core/services/admin-api.service';
import { BadgeEstadoComponent, VarianteBadge } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-auditoria-admin',
  imports: [ReactiveFormsModule, DatePipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="panel-superficie">
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <form [formGroup]="filtroForm" (ngSubmit)="cargar(0)" class="barra-filtros">
        <div class="campo-form campo-crece">
          <label for="aud-q">Búsqueda rápida</label>
          <input
            id="aud-q"
            type="search"
            class="control-input"
            formControlName="q"
            placeholder="Usuario, entidad o acción..."
          />
        </div>

        <div class="campo-form">
          <label for="aud-entidad">Entidad</label>
          <select id="aud-entidad" class="control-input" formControlName="entidad">
            <option value="">Todas</option>
            <option value="USUARIO">USUARIO</option>
            <option value="ROL">ROL</option>
            <option value="EQUIPO">EQUIPO</option>
            <option value="CONFIGURACION_EMPRESA">CONFIGURACION_EMPRESA</option>
            <option value="IMPUESTO">IMPUESTO</option>
            <option value="SERIE_DOCUMENTO">SERIE_DOCUMENTO</option>
            <option value="REFRESH_TOKEN">REFRESH_TOKEN</option>
          </select>
        </div>

        <div class="campo-form">
          <label for="aud-accion">Acción</label>
          <input
            id="aud-accion"
            type="text"
            class="control-input"
            formControlName="accion"
            placeholder="Ej. LOGIN_EXITOSO"
          />
        </div>

        <div class="acciones-celda">
          <button type="submit" class="btn btn-secundario">Filtrar</button>
          <button type="button" class="btn btn-secundario" (click)="limpiar()">Limpiar</button>
        </div>
      </form>

      <div tabindex="0" role="region" aria-label="Bitácora de auditoría" class="tabla-contenedor">
        @if (cargando()) {
          <p class="estado-vacio" role="status">Consultando bitácora inmutable...</p>
        } @else if (registros().length === 0) {
          <p class="estado-vacio">No existen eventos auditados para los filtros actuales.</p>
        } @else {
          <table class="tabla-datos">
            <thead>
              <tr>
                <th scope="col">Fecha / Hora</th>
                <th scope="col">Actor</th>
                <th scope="col">Entidad</th>
                <th scope="col">Acción</th>
                <th scope="col">Detalle de cambios</th>
              </tr>
            </thead>
            <tbody>
              @for (item of registros(); track item.id) {
                <tr>
                  <td><code>{{ item.fecha | date:'yyyy-MM-dd HH:mm:ss' }}</code></td>
                  <td>{{ item.username ?? 'Sistema' }}</td>
                  <td>
                    <code>{{ item.entidad }}</code>
                    @if (item.entidadId !== null) {
                      <span class="ayuda-campo"> #{{ item.entidadId }}</span>
                    }
                  </td>
                  <td>
                    <app-badge-estado
                      [texto]="item.accion"
                      [variante]="varianteAccion(item.accion)"
                    />
                  </td>
                  <td>
                    <code class="json-resumen">{{ formatearCambios(item.cambios) }}</code>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>

      @if (pagina(); as pag) {
        <div class="paginador">
          <span>
            Página {{ pag.page + 1 }} de {{ pag.totalPages || 1 }} · Total: {{ pag.totalElements }} eventos
          </span>
          <div class="paginador-controles">
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="pag.first || cargando()"
              (click)="cargar(pag.page - 1)"
            >
              Anterior
            </button>
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="pag.last || cargando()"
              (click)="cargar(pag.page + 1)"
            >
              Siguiente
            </button>
          </div>
        </div>
      }
    </div>
  `,
  styles: `
    .campo-crece {
      flex: 1 1 220px;
    }

    .json-resumen {
      font-size: var(--fs-xs);
      color: var(--color-texto-2);
      overflow-wrap: anywhere;
    }
  `,
})
export class AuditoriaAdminComponent implements OnInit {
  private readonly adminApi = inject(AdminApiService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  readonly cargando = signal<boolean>(true);
  readonly mensajeError = signal<string>('');
  readonly pagina = signal<PageResponse<AuditoriaItem> | null>(null);
  readonly registros = computed(() => this.pagina()?.content ?? []);

  readonly filtroForm = this.fb.group({
    q: [''],
    entidad: [''],
    accion: [''],
  });

  ngOnInit(): void {
    this.cargar(0);
  }

  cargar(page: number): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    const { q, entidad, accion } = this.filtroForm.getRawValue();

    this.adminApi
      .buscarAuditoria({ q, entidad, accion, page, size: 15 })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.pagina.set(res);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo consultar la bitácora de auditoría.')
          );
        },
      });
  }

  limpiar(): void {
    this.filtroForm.reset({ q: '', entidad: '', accion: '' });
    this.cargar(0);
  }

  varianteAccion(accion: string): VarianteBadge {
    if (accion.includes('BLOQUEAD') || accion.includes('FALLIDO') || accion.includes('REUSO')) {
      return 'error';
    }
    if (accion.includes('CREAR') || accion.includes('EXITOSO') || accion.includes('DESBLOQUEAR')) {
      return 'exito';
    }
    return 'info';
  }

  formatearCambios(cambios: Readonly<Record<string, unknown>> | null): string {
    if (!cambios || Object.keys(cambios).length === 0) {
      return '—';
    }
    return JSON.stringify(cambios);
  }
}
