import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  FUENTES_LEAD,
  FilaImportacionLead,
  FuenteLead,
  ImportacionCsvLeadRequest,
  ImportacionCsvLeadResponse,
} from '../../../core/models/lead.models';
import { LeadApiService } from '../../../core/services/lead-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

const CSV_EJEMPLO = [
  'nombres,apellidos,email,telefono,empresa,cargo,utm_source,utm_campaign',
  'Valeria,Mendoza,valeria.mendoza@ejemplo.pe,+51987654321,Textiles Andinos SAC,Gerente Comercial,linkedin,q2_b2b',
  'Mateo,Quispe,mateo.quispe@ejemplo.pe,+51912345678,Logistica Sur EIRL,Jefe de Compras,google,sem_lima',
].join('\n');

@Component({
  selector: 'app-importar-csv-leads',
  imports: [FormsModule, BadgeEstadoComponent, KpiCardComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-importar">
      <section class="panel-superficie bloque-panel">
        <div class="cabecera-bloque">
          <div>
            <h2 class="subtitulo-bloque">Asistente de Importación CSV de Leads</h2>
            <p class="ayuda-campo">
              Cargue un archivo CSV o pegue su contenido, valide duplicados y errores en vista previa y confirme la importación masiva.
            </p>
          </div>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cargarCsvEjemplo()">
            Cargar CSV de ejemplo
          </button>
        </div>

        <div class="grilla-opciones">
          <div class="campo-formulario">
            <label for="csv-archivo">Archivo CSV local</label>
            <input id="csv-archivo" type="file" accept=".csv,text/csv" class="control-input" (change)="alSeleccionarArchivo($event)" />
          </div>

          <div class="campo-formulario">
            <label for="csv-delimitador">Delimitador</label>
            <select id="csv-delimitador" class="control-input" [(ngModel)]="delimitador">
              <option value=",">Coma (,)</option>
              <option value=";">Punto y coma (;)</option>
              <option value="	">Tabulador</option>
            </select>
          </div>

          <div class="campo-formulario">
            <label for="csv-fuente">Fuente por defecto</label>
            <select id="csv-fuente" class="control-input" [(ngModel)]="fuentePorDefecto">
              @for (f of fuentesLead; track f) {
                <option [value]="f">{{ f }}</option>
              }
            </select>
          </div>

          <div class="campo-formulario">
            <label for="csv-equipo">ID Equipo (opcional)</label>
            <input id="csv-equipo" type="number" class="control-input" [(ngModel)]="equipoId" />
          </div>
        </div>

        <div class="checks-fila">
          <label class="check-linea">
            <input type="checkbox" [(ngModel)]="omitirDuplicados" />
            <span>Omitir filas duplicadas (por correo o teléfono)</span>
          </label>
          <label class="check-linea">
            <input type="checkbox" [(ngModel)]="asignarRoundRobin" />
            <span>Asignar automáticamente por Round-Robin</span>
          </label>
        </div>

        <div class="campo-formulario">
          <label for="csv-contenido">Contenido CSV *</label>
          <textarea
            id="csv-contenido"
            rows="6"
            class="control-input mono-textarea"
            [(ngModel)]="contenidoCsv"
            placeholder="nombres,apellidos,email,telefono,empresa,cargo..."
          ></textarea>
        </div>

        <details class="mapeo-avanzado">
          <summary>Mapeo explícito de columnas (opcional — el servidor detecta cabeceras estándar automáticamente)</summary>
          <div class="grilla-opciones">
            <div class="campo-formulario">
              <label for="map-nombres">Columna nombres</label>
              <input id="map-nombres" class="control-input" [(ngModel)]="mapNombres" placeholder="nombres" />
            </div>
            <div class="campo-formulario">
              <label for="map-apellidos">Columna apellidos</label>
              <input id="map-apellidos" class="control-input" [(ngModel)]="mapApellidos" placeholder="apellidos" />
            </div>
            <div class="campo-formulario">
              <label for="map-email">Columna email</label>
              <input id="map-email" class="control-input" [(ngModel)]="mapEmail" placeholder="email" />
            </div>
            <div class="campo-formulario">
              <label for="map-telefono">Columna teléfono</label>
              <input id="map-telefono" class="control-input" [(ngModel)]="mapTelefono" placeholder="telefono" />
            </div>
            <div class="campo-formulario">
              <label for="map-empresa">Columna empresa</label>
              <input id="map-empresa" class="control-input" [(ngModel)]="mapEmpresa" placeholder="empresa" />
            </div>
            <div class="campo-formulario">
              <label for="map-cargo">Columna cargo</label>
              <input id="map-cargo" class="control-input" [(ngModel)]="mapCargo" placeholder="cargo" />
            </div>
          </div>
        </details>

        <div class="acciones-barra">
          <button
            type="button"
            class="btn btn-secundario"
            [disabled]="procesando() || !contenidoCsv.trim()"
            (click)="analizarVistaPrevia()"
          >
            {{ procesando() ? 'Analizando...' : 'Analizar vista previa' }}
          </button>

          @if (puedeCrear()) {
            <button
              type="button"
              class="btn btn-primario"
              [disabled]="procesando() || !contenidoCsv.trim()"
              (click)="confirmarImportacion()"
            >
              {{ procesando() ? 'Importando...' : 'Confirmar e importar' }}
            </button>
          }
        </div>
      </section>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (resultado(); as res) {
        <div class="grilla-kpis">
          <app-kpi-card etiqueta="Total filas" [valor]="String(res.totalFilas)" [detalle]="res.soloVistaPrevia ? 'Vista previa (sin guardar)' : 'Importación ejecutada'" />
          <app-kpi-card [etiqueta]="res.soloVistaPrevia ? 'Filas válidas' : 'Leads creados'" [valor]="String(res.validasOCreadas)" detalle="Listas / persistidas" />
          <app-kpi-card etiqueta="Duplicados" [valor]="String(res.duplicados)" detalle="Detectados por email o teléfono" />
          <app-kpi-card etiqueta="Errores" [valor]="String(res.errores)" detalle="Requieren corrección" />
        </div>

        <div class="panel-superficie tabla-contenedor">
          <table class="tabla-datos">
            <thead>
              <tr>
                <th>Fila</th>
                <th>Estado</th>
                <th>Nombre</th>
                <th>Correo</th>
                <th>Teléfono</th>
                <th>Detalle</th>
              </tr>
            </thead>
            <tbody>
              @for (fila of res.filas; track fila.numeroFila) {
                <tr>
                  <td>#{{ fila.numeroFila }}</td>
                  <td>
                    <app-badge-estado [texto]="fila.estado" [variante]="varianteFila(fila.estado)" />
                  </td>
                  <td>{{ fila.nombres || '' }} {{ fila.apellidos || '' }}</td>
                  <td>{{ fila.email || '—' }}</td>
                  <td>{{ fila.telefono || '—' }}</td>
                  <td>
                    {{ fila.detalle }}
                    @if (fila.leadId) {
                      <strong> (Lead #{{ fila.leadId }})</strong>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>
  `,
  styles: `
    .vista-importar {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .bloque-panel {
      padding: var(--esp-5);
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .cabecera-bloque {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      flex-wrap: wrap;
      gap: var(--esp-3);
    }

    .subtitulo-bloque {
      margin: 0 0 var(--esp-1);
      font-size: var(--fs-lg);
    }

    .grilla-opciones {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: var(--esp-3);
    }

    .checks-fila,
    .acciones-barra {
      display: flex;
      flex-wrap: wrap;
      gap: var(--esp-3);
    }

    .mono-textarea {
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
    }

    .mapeo-avanzado {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
    }

    .mapeo-avanzado summary {
      cursor: pointer;
      font-size: var(--fs-sm);
      font-weight: 600;
      margin-block-end: var(--esp-3);
    }

    .grilla-kpis {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: var(--esp-3);
    }
  `,
})
export class ImportarCsvLeadsComponent {
  private readonly leadApi = inject(LeadApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly String = String;
  readonly fuentesLead = FUENTES_LEAD;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('LEAD:CREAR'));

  contenidoCsv = '';
  delimitador = ',';
  fuentePorDefecto: FuenteLead = 'IMPORTACION';
  equipoId: number | null = null;
  omitirDuplicados = true;
  asignarRoundRobin = false;

  mapNombres = '';
  mapApellidos = '';
  mapEmail = '';
  mapTelefono = '';
  mapEmpresa = '';
  mapCargo = '';

  readonly procesando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly resultado = signal<ImportacionCsvLeadResponse | null>(null);

  cargarCsvEjemplo(): void {
    this.contenidoCsv = CSV_EJEMPLO;
    this.delimitador = ',';
    this.mensajeError.set('');
  }

  alSeleccionarArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (!archivo) {
      return;
    }
    const lector = new FileReader();
    lector.onload = () => {
      this.contenidoCsv = typeof lector.result === 'string' ? lector.result : '';
    };
    lector.readAsText(archivo, 'UTF-8');
  }

  private construirPayload(): ImportacionCsvLeadRequest {
    const mapeo: Record<string, string> = {};
    if (this.mapNombres.trim()) mapeo['nombres'] = this.mapNombres.trim();
    if (this.mapApellidos.trim()) mapeo['apellidos'] = this.mapApellidos.trim();
    if (this.mapEmail.trim()) mapeo['email'] = this.mapEmail.trim();
    if (this.mapTelefono.trim()) mapeo['telefono'] = this.mapTelefono.trim();
    if (this.mapEmpresa.trim()) mapeo['empresa'] = this.mapEmpresa.trim();
    if (this.mapCargo.trim()) mapeo['cargo'] = this.mapCargo.trim();

    return {
      contenidoCsv: this.contenidoCsv,
      delimitador: this.delimitador || null,
      mapeoColumnas: mapeo,
      fuentePorDefecto: this.fuentePorDefecto,
      equipoId: this.equipoId ? Number(this.equipoId) : null,
      asignarRoundRobin: this.asignarRoundRobin,
      omitirDuplicados: this.omitirDuplicados,
    };
  }

  analizarVistaPrevia(): void {
    this.procesando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.leadApi
      .vistaPreviaCsv(this.construirPayload())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.procesando.set(false);
          this.resultado.set(res);
          this.mensajeExito.set(
            `Vista previa lista: ${res.validasOCreadas} válidas, ${res.duplicados} duplicadas y ${res.errores} con error.`
          );
        },
        error: (err) => {
          this.procesando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo analizar el CSV.'));
        },
      });
  }

  confirmarImportacion(): void {
    this.procesando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.leadApi
      .ejecutarImportacionCsv(this.construirPayload())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.procesando.set(false);
          this.resultado.set(res);
          this.mensajeExito.set(
            `Importación completada: ${res.validasOCreadas} leads creados, ${res.duplicados} duplicados omitidos y ${res.errores} errores.`
          );
        },
        error: (err) => {
          this.procesando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo ejecutar la importación CSV.'));
        },
      });
  }

  varianteFila(estado: FilaImportacionLead['estado']): 'exito' | 'alerta' | 'error' | 'info' {
    switch (estado) {
      case 'CREADA':
        return 'exito';
      case 'VALIDA':
        return 'info';
      case 'DUPLICADO':
        return 'alerta';
      case 'ERROR':
        return 'error';
    }
  }
}
