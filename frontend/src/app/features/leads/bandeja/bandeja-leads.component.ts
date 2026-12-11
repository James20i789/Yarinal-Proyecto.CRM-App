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
import { FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import {
  CicloVidaCrm,
  DuplicadoCandidato,
  ETAPAS_CICLO_VIDA,
  descargarBlobCsv,
} from '../../../core/models/crm.models';
import {
  ESTADOS_LEAD,
  EstadoHistorialItem,
  EstadoLead,
  FUENTES_LEAD,
  FiltroLeadRequest,
  FuenteLead,
  LeadItem,
  LeadRequest,
  transicionesManualesPermitidas,
  varianteEstadoLead,
} from '../../../core/models/lead.models';
import { LeadApiService } from '../../../core/services/lead-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';

type TabDrawerLead = 'resumen' | 'convertir' | 'historial';

@Component({
  selector: 'app-bandeja-leads',
  imports: [
    ReactiveFormsModule,
    FormsModule,
    RouterLink,
    DatePipe,
    BadgeEstadoComponent,
    DataTableComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-bandeja">
      <div class="barra-filtros panel-superficie">
        <div class="campo-formulario filtro-q">
          <label for="filtro-q-lead">Buscar</label>
          <input
            id="filtro-q-lead"
            class="control-input"
            [(ngModel)]="filtroQ"
            placeholder="Nombre, correo, teléfono o empresa..."
            (keyup.enter)="aplicarFiltros()"
          />
        </div>

        <div class="campo-formulario">
          <label for="filtro-estado-lead">Estado</label>
          <select id="filtro-estado-lead" class="control-input" [(ngModel)]="filtroEstado" (change)="aplicarFiltros()">
            <option value="">Todos</option>
            @for (e of estadosLead; track e) {
              <option [value]="e">{{ e }}</option>
            }
          </select>
        </div>

        <div class="campo-formulario">
          <label for="filtro-fuente-lead">Fuente</label>
          <select id="filtro-fuente-lead" class="control-input" [(ngModel)]="filtroFuente" (change)="aplicarFiltros()">
            <option value="">Todas</option>
            @for (f of fuentesLead; track f) {
              <option [value]="f">{{ f }}</option>
            }
          </select>
        </div>

        <div class="campo-formulario">
          <label for="filtro-utm-lead">UTM Campaign</label>
          <input
            id="filtro-utm-lead"
            class="control-input"
            [(ngModel)]="filtroUtmCampaign"
            placeholder="campana_q2..."
            (keyup.enter)="aplicarFiltros()"
          />
        </div>

        <div class="campo-formulario filtro-score">
          <label for="filtro-score-min">Score mín.</label>
          <input
            id="filtro-score-min"
            type="number"
            min="0"
            max="100"
            class="control-input"
            [(ngModel)]="filtroScoreMin"
          />
        </div>

        <div class="campo-formulario">
          <label for="filtro-orden-lead">Ordenar por</label>
          <select id="filtro-orden-lead" class="control-input" [(ngModel)]="filtroSort" (change)="aplicarFiltros()">
            <option value="score,desc">Mayor score</option>
            <option value="fechaCreacion,desc">Más recientes</option>
            <option value="nombres,asc">Nombre A–Z</option>
          </select>
        </div>

        <label class="check-linea">
          <input type="checkbox" [(ngModel)]="filtroArchivado" (change)="aplicarFiltros()" />
          <span>Archivados</span>
        </label>

        <div class="acciones-barra">
          <button type="button" class="btn btn-secundario btn-sm" (click)="aplicarFiltros()">Buscar</button>
          <button type="button" class="btn btn-secundario btn-sm" (click)="limpiarFiltros()">Limpiar</button>
          @if (puedeExportar()) {
            <button type="button" class="btn btn-secundario btn-sm" (click)="exportarCsv()">
              Exportar CSV
            </button>
          }
          @if (puedeEditar()) {
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="recalculando()"
              (click)="recalcularScoring()"
            >
              {{ recalculando() ? 'Recalculando...' : 'Recalcular Scoring' }}
            </button>
          }
          @if (puedeCrear()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
              + Nuevo lead
            </button>
          }
        </div>
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <app-data-table
        ariaLabel="Bandeja de leads captados"
        etiquetaEntidad="leads"
        [cargando]="cargando()"
        [error]="errorTabla()"
        [vacio]="leads().length === 0"
        [pagina]="pagina()"
        (cambioPagina)="irAPagina($event)"
        (cambioTamano)="cambiarTamano($event)"
        (reintentar)="cargarLeads()"
      >
        <table class="tabla-datos">
          <thead>
            <tr>
              <th>Lead</th>
              <th>Empresa / Cargo</th>
              <th>Canal / UTM</th>
              <th>Score</th>
              <th>Estado</th>
              <th>Propietario</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (lead of leads(); track lead.id) {
              <tr>
                <td>
                  <strong>{{ lead.nombreCompleto }}</strong>
                  <div class="dato-sec">{{ lead.email || 'Sin correo' }} · {{ lead.telefono || 'Sin tel.' }}</div>
                </td>
                <td>
                  <div>{{ lead.empresaNombre || '—' }}</div>
                  <div class="dato-sec">{{ lead.cargo || '—' }}</div>
                </td>
                <td>
                  <app-badge-estado [texto]="lead.fuente" variante="neutro" />
                  @if (lead.utmCampaign) {
                    <div class="dato-sec"><code>{{ lead.utmCampaign }}</code></div>
                  }
                </td>
                <td>
                  <app-badge-estado
                    [texto]="lead.score + ' pts'"
                    [variante]="lead.score >= 70 ? 'exito' : lead.score >= 40 ? 'alerta' : 'neutro'"
                  />
                </td>
                <td>
                  <app-badge-estado [texto]="lead.estado" [variante]="obtenerVarianteEstado(lead.estado)" />
                </td>
                <td>{{ lead.propietarioNombre || 'Sin asignar' }}</td>
                <td class="acciones-celda">
                  <button type="button" class="btn btn-secundario btn-sm" (click)="abrirDetalle(lead)">
                    Ver detalle
                  </button>
                  @if (puedeEditar() && lead.estado !== 'CONVERTIDO') {
                    <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalEditar(lead)">
                      Editar
                    </button>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </app-data-table>

      <!-- Modal Crear / Editar Lead -->
      <dialog #modalLead class="modal-nativo modal-ancho" (close)="alCerrarModal()">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">{{ leadEditando() ? 'Editar lead' : 'Nuevo lead' }}</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModal()">Cerrar</button>
        </div>

        <form [formGroup]="formLead" (ngSubmit)="guardarLead()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }

            @if (duplicadosDetectados().length > 0) {
              <div class="alerta-banner alerta-info" role="status">
                <strong>Posibles duplicados detectados:</strong>
                @for (dup of duplicadosDetectados(); track dup.id) {
                  <span> #{{ dup.id }} {{ dup.identificadorPrincipal }} ({{ dup.motivosCoincidencia.join(', ') }})</span>
                }
              </div>
            }

            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="lead-nombres">Nombres *</label>
                <input id="lead-nombres" class="control-input" formControlName="nombres" />
              </div>
              <div class="campo-formulario">
                <label for="lead-apellidos">Apellidos *</label>
                <input id="lead-apellidos" class="control-input" formControlName="apellidos" />
              </div>
              <div class="campo-formulario">
                <label for="lead-email">Correo electrónico</label>
                <input id="lead-email" type="email" class="control-input" formControlName="email" (blur)="verificarDuplicadosForm()" />
              </div>
              <div class="campo-formulario">
                <label for="lead-telefono">Teléfono</label>
                <input id="lead-telefono" class="control-input" formControlName="telefono" (blur)="verificarDuplicadosForm()" />
              </div>
              <div class="campo-formulario">
                <label for="lead-empresa">Empresa</label>
                <input id="lead-empresa" class="control-input" formControlName="empresaNombre" />
              </div>
              <div class="campo-formulario">
                <label for="lead-ruc">RUC / Tax ID</label>
                <input id="lead-ruc" class="control-input" formControlName="empresaRuc" />
              </div>
              <div class="campo-formulario">
                <label for="lead-cargo">Cargo</label>
                <input id="lead-cargo" class="control-input" formControlName="cargo" />
              </div>
              <div class="campo-formulario">
                <label for="lead-fuente">Fuente *</label>
                <select id="lead-fuente" class="control-input" formControlName="fuente">
                  @for (f of fuentesLead; track f) {
                    <option [value]="f">{{ f }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="lead-utm-source">UTM Source</label>
                <input id="lead-utm-source" class="control-input" formControlName="utmSource" />
              </div>
              <div class="campo-formulario">
                <label for="lead-utm-medium">UTM Medium</label>
                <input id="lead-utm-medium" class="control-input" formControlName="utmMedium" />
              </div>
              <div class="campo-formulario">
                <label for="lead-utm-campaign">UTM Campaign</label>
                <input id="lead-utm-campaign" class="control-input" formControlName="utmCampaign" />
              </div>
              <div class="campo-formulario">
                <label for="lead-equipo">ID Equipo (opcional)</label>
                <input id="lead-equipo" type="number" class="control-input" formControlName="equipoId" />
              </div>
            </div>

            @if (!leadEditando()) {
              <label class="check-linea">
                <input type="checkbox" formControlName="asignarRoundRobin" />
                <span>Asignar asesor automáticamente por Round-Robin</span>
              </label>
            }

            <div class="campo-formulario">
              <label for="lead-notas">Notas</label>
              <textarea id="lead-notas" rows="3" class="control-input" formControlName="notas"></textarea>
            </div>
          </div>

          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModal()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formLead.invalid">
              {{ guardando() ? 'Guardando...' : 'Guardar lead' }}
            </button>
          </div>
        </form>
      </dialog>

      <!-- Drawer Lateral Detalle Lead -->
      @if (leadActivo(); as detalle) {
        <div class="drawer-backdrop" (click)="cerrarDetalle()"></div>
        <aside class="drawer-360" aria-label="Detalle del lead">
          <div class="drawer-cabecera">
            <div>
              <span class="ficha-id">LEAD #{{ detalle.id }} · SCORE {{ detalle.score }}/100</span>
              <h3 class="drawer-titulo">{{ detalle.nombreCompleto }}</h3>
              <div class="badges-linea">
                <app-badge-estado [texto]="detalle.estado" [variante]="obtenerVarianteEstado(detalle.estado)" />
                <app-badge-estado [texto]="detalle.fuente" variante="neutro" />
              </div>
            </div>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDetalle()">Cerrar</button>
          </div>

          <div class="tabs-ficha">
            <button type="button" class="tab-ficha" [class.activo]="tabDrawer() === 'resumen'" (click)="tabDrawer.set('resumen')">
              Resumen y Estado
            </button>
            <button type="button" class="tab-ficha" [class.activo]="tabDrawer() === 'convertir'" (click)="tabDrawer.set('convertir')">
              Convertir a CRM
            </button>
            <button type="button" class="tab-ficha" [class.activo]="tabDrawer() === 'historial'" (click)="tabDrawer.set('historial')">
              Historial ({{ historialEstados().length }})
            </button>
          </div>

          <div class="drawer-cuerpo">
            @if (errorDrawer()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorDrawer() }}</div>
            }
            @if (exitoDrawer()) {
              <div class="alerta-banner alerta-exito" role="status">{{ exitoDrawer() }}</div>
            }

            @if (tabDrawer() === 'resumen') {
              <dl class="ficha-grid">
                <div><dt>Correo</dt><dd>{{ detalle.email || '—' }}</dd></div>
                <div><dt>Teléfono</dt><dd>{{ detalle.telefono || '—' }}</dd></div>
                <div><dt>Empresa</dt><dd>{{ detalle.empresaNombre || '—' }}</dd></div>
                <div><dt>RUC</dt><dd>{{ detalle.empresaRuc || '—' }}</dd></div>
                <div><dt>Cargo</dt><dd>{{ detalle.cargo || '—' }}</dd></div>
                <div><dt>Propietario</dt><dd>{{ detalle.propietarioNombre || 'Sin asignar' }}</dd></div>
                <div><dt>UTM</dt><dd>{{ detalle.utmSource || '—' }} / {{ detalle.utmMedium || '—' }} / {{ detalle.utmCampaign || '—' }}</dd></div>
                <div><dt>Motivo descarte</dt><dd>{{ detalle.motivoDescarte || '—' }}</dd></div>
              </dl>

              @if (detalle.estado === 'CONVERTIDO') {
                <div class="alerta-banner alerta-exito">
                  <strong>Lead convertido a CRM Core:</strong>
                  @if (detalle.contactoId) {
                    <a class="enlace-ficha" [routerLink]="['/contactos']" [queryParams]="{ abrirContactoId: detalle.contactoId }">
                      Ver Contacto #{{ detalle.contactoId }}
                    </a>
                  }
                  @if (detalle.empresaId) {
                    <span> · </span>
                    <a class="enlace-ficha" [routerLink]="['/contactos/empresas']" [queryParams]="{ abrirEmpresaId: detalle.empresaId }">
                      Ver Empresa #{{ detalle.empresaId }}
                    </a>
                  }
                </div>
              }

              @if (puedeEditar() && transicionesDisponibles().length > 0) {
                <section class="bloque-accion">
                  <h4>Transición de estado</h4>
                  <div class="campo-formulario">
                    <label for="motivo-estado">Motivo (obligatorio al pasar a DESCARTADO)</label>
                    <input id="motivo-estado" class="control-input" [(ngModel)]="motivoCambioEstado" placeholder="Ej: Sin presupuesto en el trimestre" />
                  </div>
                  <div class="acciones-barra">
                    @for (dest of transicionesDisponibles(); track dest) {
                      <button
                        type="button"
                        class="btn btn-sm"
                        [class.btn-peligro]="dest === 'DESCARTADO'"
                        [class.btn-primario]="dest !== 'DESCARTADO'"
                        [disabled]="operandoDrawer()"
                        (click)="cambiarEstadoLead(detalle, dest)"
                      >
                        Pasar a {{ dest }}
                      </button>
                    }
                  </div>
                </section>
              }

              @if (puedeEditar() && detalle.estado !== 'CONVERTIDO') {
                <section class="bloque-accion">
                  <h4>Asignación de asesor</h4>
                  <div class="grilla-dos">
                    <input type="number" class="control-input" [(ngModel)]="asignarPropietarioId" placeholder="ID Propietario" />
                    <input type="number" class="control-input" [(ngModel)]="asignarEquipoId" placeholder="ID Equipo" />
                  </div>
                  <div class="acciones-barra">
                    <button type="button" class="btn btn-secundario btn-sm" [disabled]="operandoDrawer()" (click)="asignarManual(detalle)">
                      Asignar manual
                    </button>
                    <button type="button" class="btn btn-primario btn-sm" [disabled]="operandoDrawer()" (click)="asignarRoundRobin(detalle)">
                      Asignar Round-Robin
                    </button>
                  </div>
                </section>

                <section class="bloque-accion">
                  <h4>Fusión y archivo</h4>
                  <div class="acciones-barra">
                    <input type="number" class="control-input input-id" [(ngModel)]="fusionSecundarioId" placeholder="ID lead duplicado" />
                    <button type="button" class="btn btn-secundario btn-sm" [disabled]="operandoDrawer() || !fusionSecundarioId" (click)="fusionarConDuplicado(detalle)">
                      Fusionar duplicado
                    </button>
                    @if (!detalle.archivado) {
                      <button type="button" class="btn btn-peligro btn-sm" [disabled]="operandoDrawer()" (click)="archivarORestaurar(detalle, true)">
                        Archivar
                      </button>
                    } @else {
                      <button type="button" class="btn btn-secundario btn-sm" [disabled]="operandoDrawer()" (click)="archivarORestaurar(detalle, false)">
                        Restaurar
                      </button>
                    }
                  </div>
                </section>
              }
            }

            @if (tabDrawer() === 'convertir') {
              @if (detalle.estado === 'CONVERTIDO') {
                <div class="alerta-banner alerta-exito">
                  Este lead ya fue convertido al CRM Core (Contacto #{{ detalle.contactoId }}).
                </div>
              } @else if (!puedeEditar()) {
                <div class="alerta-banner alerta-info">
                  No tiene permisos (<code>LEAD:EDITAR</code>) para ejecutar la conversión de leads.
                </div>
              } @else {
                <form [formGroup]="formConversion" (ngSubmit)="convertirLead(detalle)" class="bloque-accion">
                  <h4>Conversión atómica a Contacto y Empresa (M2)</h4>
                  <label class="check-linea">
                    <input type="checkbox" formControlName="crearEmpresa" />
                    <span>Crear nueva Empresa en CRM Core</span>
                  </label>
                  <div class="campo-formulario">
                    <label for="conv-razon">Razón social de la empresa</label>
                    <input id="conv-razon" class="control-input" formControlName="empresaRazonSocial" />
                  </div>
                  <div class="grilla-dos">
                    <div class="campo-formulario">
                      <label for="conv-ruc">RUC / Tax ID</label>
                      <input id="conv-ruc" class="control-input" formControlName="empresaRuc" />
                    </div>
                    <div class="campo-formulario">
                      <label for="conv-rubro">Rubro</label>
                      <input id="conv-rubro" class="control-input" formControlName="empresaRubro" />
                    </div>
                  </div>
                  <div class="grilla-dos">
                    <div class="campo-formulario">
                      <label for="conv-rol">Cargo / rol en empresa</label>
                      <input id="conv-rol" class="control-input" formControlName="rolEnEmpresa" />
                    </div>
                    <div class="campo-formulario">
                      <label for="conv-ciclo">Ciclo de vida inicial</label>
                      <select id="conv-ciclo" class="control-input" formControlName="cicloVidaContacto">
                        @for (c of ciclosVida; track c) {
                          <option [value]="c">{{ c }}</option>
                        }
                      </select>
                    </div>
                  </div>
                  <div class="campo-formulario">
                    <label for="conv-notas">Notas de conversión</label>
                    <textarea id="conv-notas" rows="2" class="control-input" formControlName="notasConversion"></textarea>
                  </div>
                  <button type="submit" class="btn btn-primario" [disabled]="operandoDrawer()">
                    {{ operandoDrawer() ? 'Convirtiendo...' : 'Convertir a Contacto / Empresa' }}
                  </button>
                </form>
              }
            }

            @if (tabDrawer() === 'historial') {
              @if (historialEstados().length === 0) {
                <p class="ayuda-campo">Sin transiciones registradas aún.</p>
              } @else {
                <ol class="lista-historial">
                  @for (h of historialEstados(); track h.id) {
                    <li class="item-historial">
                      <div class="hist-cab">
                        <strong>{{ h.estadoAnterior || 'INICIO' }} → {{ h.estadoNuevo }}</strong>
                        <span class="dato-sec">{{ h.fechaCambio | date:'yyyy-MM-dd HH:mm' }}</span>
                      </div>
                      <div class="dato-sec">Por: {{ h.username || 'sistema' }}</div>
                      @if (h.motivo) {
                        <p class="hist-motivo">{{ h.motivo }}</p>
                      }
                    </li>
                  }
                </ol>
              }
            }
          </div>
        </aside>
      }
    </div>
  `,
  styles: `
    .vista-bandeja {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .filtro-q {
      flex: 1 1 220px;
    }

    .filtro-score {
      max-inline-size: 110px;
    }

    .acciones-barra {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      gap: var(--esp-2);
    }

    .dato-sec {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .grilla-dos {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: var(--esp-3);
    }

    .badges-linea {
      display: flex;
      gap: var(--esp-2);
      margin-block-start: var(--esp-2);
    }

    .ficha-grid {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: var(--esp-3);
      margin: 0;
    }

    .ficha-grid dt {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .ficha-grid dd {
      margin: 0;
      font-size: var(--fs-sm);
      font-weight: 600;
    }

    .bloque-accion {
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
      padding-block-start: var(--esp-3);
      border-block-start: 1px solid var(--color-borde);
    }

    .bloque-accion h4 {
      margin: 0;
      font-size: var(--fs-sm);
    }

    .input-id {
      max-inline-size: 170px;
    }

    .enlace-ficha {
      font-weight: 700;
      text-decoration: underline;
    }

    .lista-historial {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .item-historial {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
    }

    .hist-cab {
      display: flex;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .hist-motivo {
      margin: var(--esp-1) 0 0;
      font-size: var(--fs-sm);
    }
  `,
})
export class BandejaLeadsComponent implements OnInit {
  private readonly leadApi = inject(LeadApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalRef = viewChild<ElementRef<HTMLDialogElement>>('modalLead');

  readonly estadosLead = ESTADOS_LEAD;
  readonly fuentesLead = FUENTES_LEAD;
  readonly ciclosVida = ETAPAS_CICLO_VIDA;
  readonly obtenerVarianteEstado = varianteEstadoLead;

  readonly puedeCrear = computed(() => this.authService.tienePermiso('LEAD:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('LEAD:EDITAR'));
  readonly puedeExportar = computed(() => this.authService.tienePermiso('LEAD:EXPORTAR'));

  // Filtros
  filtroQ = '';
  filtroEstado: EstadoLead | '' = '';
  filtroFuente: FuenteLead | '' = '';
  filtroUtmCampaign = '';
  filtroScoreMin: number | null = null;
  filtroSort = 'score,desc';
  filtroArchivado = false;

  readonly paginaActual = signal(0);
  readonly tamanoPagina = signal(20);
  readonly pagina = signal<PageResponse<LeadItem> | null>(null);
  readonly leads = computed(() => this.pagina()?.content ?? []);
  readonly cargando = signal(false);
  readonly recalculando = signal(false);
  readonly guardando = signal(false);
  readonly operandoDrawer = signal(false);
  readonly errorTabla = signal('');
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');
  readonly errorDrawer = signal('');
  readonly exitoDrawer = signal('');

  readonly leadEditando = signal<LeadItem | null>(null);
  readonly duplicadosDetectados = signal<readonly DuplicadoCandidato[]>([]);
  readonly leadActivo = signal<LeadItem | null>(null);
  readonly tabDrawer = signal<TabDrawerLead>('resumen');
  readonly historialEstados = signal<readonly EstadoHistorialItem[]>([]);
  readonly transicionesDisponibles = computed(() => {
    const activo = this.leadActivo();
    return activo ? transicionesManualesPermitidas(activo.estado) : [];
  });

  motivoCambioEstado = '';
  asignarPropietarioId: number | null = null;
  asignarEquipoId: number | null = null;
  fusionSecundarioId: number | null = null;

  readonly formLead = this.fb.group({
    nombres: ['', [Validators.required, Validators.maxLength(120)]],
    apellidos: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.email, Validators.maxLength(160)]],
    telefono: ['', [Validators.maxLength(30)]],
    empresaNombre: ['', [Validators.maxLength(180)]],
    empresaRuc: ['', [Validators.maxLength(20)]],
    cargo: ['', [Validators.maxLength(120)]],
    fuente: ['MANUAL' as FuenteLead, [Validators.required]],
    utmSource: [''],
    utmMedium: [''],
    utmCampaign: [''],
    equipoId: [null as number | null],
    asignarRoundRobin: [false],
    notas: [''],
  });

  readonly formConversion = this.fb.group({
    crearEmpresa: [true],
    empresaRazonSocial: [''],
    empresaRuc: [''],
    empresaRubro: [''],
    rolEnEmpresa: [''],
    cicloVidaContacto: ['MQL' as CicloVidaCrm],
    notasConversion: [''],
  });

  ngOnInit(): void {
    this.cargarLeads();
  }

  private construirFiltro(): FiltroLeadRequest {
    return {
      q: this.filtroQ.trim() || null,
      estado: this.filtroEstado || null,
      fuente: this.filtroFuente || null,
      utmCampaign: this.filtroUtmCampaign.trim() || null,
      scoreMin: this.filtroScoreMin !== null && String(this.filtroScoreMin) !== '' ? Number(this.filtroScoreMin) : null,
      archivado: this.filtroArchivado,
      page: this.paginaActual(),
      size: this.tamanoPagina(),
      sort: this.filtroSort,
    };
  }

  cargarLeads(): void {
    this.cargando.set(true);
    this.errorTabla.set('');
    this.leadApi
      .buscarLeads(this.construirFiltro())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.pagina.set(res);
          this.cargando.set(false);
        },
        error: (err) => {
          this.errorTabla.set(extraerMensajeError(err, 'No se pudo cargar la bandeja de leads.'));
          this.cargando.set(false);
        },
      });
  }

  aplicarFiltros(): void {
    this.paginaActual.set(0);
    this.cargarLeads();
  }

  limpiarFiltros(): void {
    this.filtroQ = '';
    this.filtroEstado = '';
    this.filtroFuente = '';
    this.filtroUtmCampaign = '';
    this.filtroScoreMin = null;
    this.filtroSort = 'score,desc';
    this.filtroArchivado = false;
    this.paginaActual.set(0);
    this.cargarLeads();
  }

  irAPagina(pag: number): void {
    this.paginaActual.set(pag);
    this.cargarLeads();
  }

  cambiarTamano(tam: number): void {
    this.tamanoPagina.set(tam);
    this.paginaActual.set(0);
    this.cargarLeads();
  }

  exportarCsv(): void {
    this.mensajeError.set('');
    this.leadApi
      .exportarCsv(this.construirFiltro())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (blob) => descargarBlobCsv(blob, 'leads-yarinal.csv'),
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo exportar el CSV.')),
      });
  }

  recalcularScoring(): void {
    this.recalculando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.leadApi
      .recalcularScoring()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.recalculando.set(false);
          this.mensajeExito.set(`Scoring recalculado en ${res.leadsActualizados} leads.`);
          this.cargarLeads();
        },
        error: (err) => {
          this.recalculando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'Error al recalcular el scoring.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.leadEditando.set(null);
    this.errorModal.set('');
    this.duplicadosDetectados.set([]);
    this.formLead.reset({
      nombres: '',
      apellidos: '',
      email: '',
      telefono: '',
      empresaNombre: '',
      empresaRuc: '',
      cargo: '',
      fuente: 'MANUAL',
      utmSource: '',
      utmMedium: '',
      utmCampaign: '',
      equipoId: null,
      asignarRoundRobin: false,
      notas: '',
    });
    this.modalRef()?.nativeElement.showModal();
  }

  abrirModalEditar(lead: LeadItem): void {
    this.leadEditando.set(lead);
    this.errorModal.set('');
    this.duplicadosDetectados.set([]);
    this.formLead.reset({
      nombres: lead.nombres,
      apellidos: lead.apellidos,
      email: lead.email ?? '',
      telefono: lead.telefono ?? '',
      empresaNombre: lead.empresaNombre ?? '',
      empresaRuc: lead.empresaRuc ?? '',
      cargo: lead.cargo ?? '',
      fuente: lead.fuente,
      utmSource: lead.utmSource ?? '',
      utmMedium: lead.utmMedium ?? '',
      utmCampaign: lead.utmCampaign ?? '',
      equipoId: lead.equipoId,
      asignarRoundRobin: false,
      notas: lead.notas ?? '',
    });
    this.modalRef()?.nativeElement.showModal();
  }

  cerrarModal(): void {
    this.modalRef()?.nativeElement.close();
  }

  alCerrarModal(): void {
    this.errorModal.set('');
  }

  verificarDuplicadosForm(): void {
    const email = this.formLead.controls.email.value.trim();
    const telefono = this.formLead.controls.telefono.value.trim();
    if (!email && !telefono) {
      this.duplicadosDetectados.set([]);
      return;
    }
    this.leadApi
      .detectarDuplicados({
        email: email || undefined,
        telefono: telefono || undefined,
        excluirId: this.leadEditando()?.id ?? null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.duplicadosDetectados.set(lista),
        error: () => this.duplicadosDetectados.set([]),
      });
  }

  guardarLead(): void {
    if (this.formLead.invalid) {
      this.formLead.markAllAsTouched();
      return;
    }
    const v = this.formLead.getRawValue();
    const payload: LeadRequest = {
      nombres: v.nombres.trim(),
      apellidos: v.apellidos.trim(),
      email: v.email.trim() || null,
      telefono: v.telefono.trim() || null,
      empresaNombre: v.empresaNombre.trim() || null,
      empresaRuc: v.empresaRuc.trim() || null,
      cargo: v.cargo.trim() || null,
      fuente: v.fuente,
      utmSource: v.utmSource.trim() || null,
      utmMedium: v.utmMedium.trim() || null,
      utmCampaign: v.utmCampaign.trim() || null,
      propietarioId: null,
      equipoId: v.equipoId ? Number(v.equipoId) : null,
      asignarRoundRobin: v.asignarRoundRobin,
      notas: v.notas.trim() || null,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    const edit = this.leadEditando();
    const obs = edit
      ? this.leadApi.actualizarLead(edit.id, payload)
      : this.leadApi.crearLead(payload);

    obs.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrarModal();
        this.mensajeExito.set(edit ? 'Lead actualizado.' : 'Lead registrado correctamente.');
        this.cargarLeads();
      },
      error: (err) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar el lead.'));
      },
    });
  }

  abrirDetalle(lead: LeadItem): void {
    this.leadActivo.set(lead);
    this.tabDrawer.set('resumen');
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.motivoCambioEstado = '';
    this.asignarPropietarioId = lead.propietarioId;
    this.asignarEquipoId = lead.equipoId;
    this.fusionSecundarioId = null;
    this.formConversion.reset({
      crearEmpresa: Boolean(lead.empresaNombre),
      empresaRazonSocial: lead.empresaNombre ?? '',
      empresaRuc: lead.empresaRuc ?? '',
      empresaRubro: '',
      rolEnEmpresa: lead.cargo ?? '',
      cicloVidaContacto: 'MQL',
      notasConversion: '',
    });
    this.cargarHistorial(lead.id);
  }

  cerrarDetalle(): void {
    this.leadActivo.set(null);
  }

  private cargarHistorial(leadId: number): void {
    this.leadApi
      .listarHistorialEstados(leadId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.historialEstados.set(lista),
        error: () => this.historialEstados.set([]),
      });
  }

  cambiarEstadoLead(lead: LeadItem, destino: EstadoLead): void {
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.leadApi
      .cambiarEstado(lead.id, {
        estado: destino,
        motivo: this.motivoCambioEstado.trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (actualizado) => {
          this.operandoDrawer.set(false);
          this.leadActivo.set(actualizado);
          this.motivoCambioEstado = '';
          this.exitoDrawer.set(`Estado actualizado a ${actualizado.estado}.`);
          this.cargarHistorial(actualizado.id);
          this.cargarLeads();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo cambiar el estado del lead.'));
        },
      });
  }

  asignarManual(lead: LeadItem): void {
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.leadApi
      .asignarManual(lead.id, {
        propietarioId: this.asignarPropietarioId ? Number(this.asignarPropietarioId) : null,
        equipoId: this.asignarEquipoId ? Number(this.asignarEquipoId) : null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (actualizado) => {
          this.operandoDrawer.set(false);
          this.leadActivo.set(actualizado);
          this.exitoDrawer.set('Asignación manual actualizada.');
          this.cargarLeads();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo asignar el lead.'));
        },
      });
  }

  asignarRoundRobin(lead: LeadItem): void {
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.leadApi
      .asignarRoundRobin(lead.id, this.asignarEquipoId ? Number(this.asignarEquipoId) : null)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (actualizado) => {
          this.operandoDrawer.set(false);
          this.leadActivo.set(actualizado);
          this.exitoDrawer.set(`Asignado por Round-Robin a ${actualizado.propietarioNombre ?? 'asesor'}.`);
          this.cargarLeads();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo asignar por Round-Robin.'));
        },
      });
  }

  fusionarConDuplicado(lead: LeadItem): void {
    if (!this.fusionSecundarioId) {
      return;
    }
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.leadApi
      .fusionarLead(lead.id, { secundarioId: Number(this.fusionSecundarioId) })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (actualizado) => {
          this.operandoDrawer.set(false);
          this.leadActivo.set(actualizado);
          this.fusionSecundarioId = null;
          this.exitoDrawer.set('Lead duplicado fusionado y archivado.');
          this.cargarLeads();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo fusionar el lead duplicado.'));
        },
      });
  }

  archivarORestaurar(lead: LeadItem, archivar: boolean): void {
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    const obs = archivar ? this.leadApi.archivarLead(lead.id) : this.leadApi.restaurarLead(lead.id);
    obs.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (actualizado) => {
        this.operandoDrawer.set(false);
        this.leadActivo.set(actualizado);
        this.exitoDrawer.set(archivar ? 'Lead archivado.' : 'Lead restaurado.');
        this.cargarLeads();
      },
      error: (err) => {
        this.operandoDrawer.set(false);
        this.errorDrawer.set(extraerMensajeError(err, 'No se pudo actualizar el estado de archivo.'));
      },
    });
  }

  convertirLead(lead: LeadItem): void {
    const v = this.formConversion.getRawValue();
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.leadApi
      .convertirLead(lead.id, {
        crearEmpresa: v.crearEmpresa,
        empresaExistenteId: null,
        empresaRazonSocial: v.empresaRazonSocial.trim() || null,
        empresaRuc: v.empresaRuc.trim() || null,
        empresaRubro: v.empresaRubro.trim() || null,
        rolEnEmpresa: v.rolEnEmpresa.trim() || null,
        contactoExistenteId: null,
        cicloVidaContacto: v.cicloVidaContacto,
        notasConversion: v.notasConversion.trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.operandoDrawer.set(false);
          this.leadActivo.set(res.lead);
          this.tabDrawer.set('resumen');
          this.exitoDrawer.set(
            `Conversión completada: Contacto #${res.contactoId}${res.empresaId ? ` y Empresa #${res.empresaId}` : ''}.`
          );
          this.cargarHistorial(res.lead.id);
          this.cargarLeads();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo convertir el lead.'));
        },
      });
  }
}
