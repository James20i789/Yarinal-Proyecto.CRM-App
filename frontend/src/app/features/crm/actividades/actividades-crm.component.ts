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
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  ActividadTimelineItem,
  ContactoItem,
  EmpresaItem,
  EntidadPersonalizable,
  NotaTimelineRequest,
  varianteCicloVida,
} from '../../../core/models/crm.models';
import { CrmApiService } from '../../../core/services/crm-api.service';
import { ActividadTimelineComponent } from '../../../shared/components/actividad-timeline/actividad-timeline.component';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

interface RegistroSeleccionadoTimeline {
  readonly tipo: EntidadPersonalizable;
  readonly id: number;
  readonly titulo: string;
  readonly subtitulo: string;
}

@Component({
  selector: 'app-actividades-crm',
  imports: [
    FormsModule,
    RouterLink,
    DatePipe,
    BadgeEstadoComponent,
    ActividadTimelineComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-actividades">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="layout-actividades">
        <!-- Columna izquierda: Selector de Contacto o Empresa -->
        <aside class="panel-superficie selector-entidades" aria-label="Seleccionar titular de actividades">
          <div class="selector-cabecera">
            <h2 class="titulo-col">Titular de la Línea de Tiempo</h2>
            <div class="tabs-tipo" role="group" aria-label="Tipo de registro">
              <button
                type="button"
                class="btn btn-sm"
                [class.btn-primario]="tipoEntidad() === 'CONTACTO'"
                [class.btn-secundario]="tipoEntidad() !== 'CONTACTO'"
                (click)="cambiarTipoEntidad('CONTACTO')"
              >
                Contactos
              </button>
              <button
                type="button"
                class="btn btn-sm"
                [class.btn-primario]="tipoEntidad() === 'EMPRESA'"
                [class.btn-secundario]="tipoEntidad() !== 'EMPRESA'"
                (click)="cambiarTipoEntidad('EMPRESA')"
              >
                Empresas
              </button>
            </div>

            <form (submit)="$event.preventDefault(); buscarTitulares()" class="fila-busqueda">
              <input
                type="search"
                class="control-input"
                aria-label="Buscar titular"
                [placeholder]="
                  tipoEntidad() === 'CONTACTO'
                    ? 'Buscar contacto por nombre o correo...'
                    : 'Buscar empresa por razón social o RUC...'
                "
                [ngModel]="terminoBusqueda()"
                name="qTitular"
                (ngModelChange)="terminoBusqueda.set($event)"
              />
              <button type="submit" class="btn btn-secundario btn-sm">Buscar</button>
            </form>
          </div>

          <div class="lista-titulares">
            @if (cargandoTitulares()) {
              <p class="estado-vacio" role="status">Cargando registros...</p>
            } @else if (tipoEntidad() === 'CONTACTO') {
              @if (contactos().length === 0) {
                <p class="estado-vacio">No se encontraron contactos activos.</p>
              } @else {
                @for (c of contactos(); track c.id) {
                  <button
                    type="button"
                    class="item-titular"
                    [class.seleccionado]="
                      seleccionado()?.tipo === 'CONTACTO' && seleccionado()?.id === c.id
                    "
                    (click)="seleccionarContacto(c)"
                  >
                    <div class="titular-fila">
                      <span class="titular-nombre">{{ c.nombreCompleto }}</span>
                      <app-badge-estado
                        [texto]="c.cicloVida"
                        [variante]="varianteCiclo(c.cicloVida)"
                      />
                    </div>
                    <span class="titular-sub">
                      {{ c.emailPrincipal ?? c.telefonoPrincipal ?? 'Contacto #' + c.id }}
                    </span>
                  </button>
                }
              }
            } @else {
              @if (empresas().length === 0) {
                <p class="estado-vacio">No se encontraron empresas activas.</p>
              } @else {
                @for (e of empresas(); track e.id) {
                  <button
                    type="button"
                    class="item-titular"
                    [class.seleccionado]="
                      seleccionado()?.tipo === 'EMPRESA' && seleccionado()?.id === e.id
                    "
                    (click)="seleccionarEmpresa(e)"
                  >
                    <div class="titular-fila">
                      <span class="titular-nombre">{{ e.razonSocial }}</span>
                      <app-badge-estado
                        [texto]="e.cicloVida"
                        [variante]="varianteCiclo(e.cicloVida)"
                      />
                    </div>
                    <span class="titular-sub">
                      {{ e.ruc ? 'RUC ' + e.ruc : 'Sin RUC' }}
                      @if (e.matrizRazonSocial) {
                        · Filial de {{ e.matrizRazonSocial }}
                      }
                    </span>
                  </button>
                }
              }
            }
          </div>
        </aside>

        <!-- Columna derecha: Timeline cronologico, formulario de notas y acceso a Ficha 360 -->
        <section class="panel-superficie panel-timeline" aria-labelledby="titulo-tl-panel">
          @if (seleccionado(); as actual) {
            <header class="timeline-encabezado">
              <div>
                <p class="etiqueta-tipo">{{ actual.tipo }} #{{ actual.id }}</p>
                <h2 id="titulo-tl-panel" class="titulo-col">{{ actual.titulo }}</h2>
                <p class="ayuda-campo">{{ actual.subtitulo }} · Total eventos: {{ totalEventos() }}</p>
              </div>
              <div class="acciones-celda">
                <a
                  class="btn btn-secundario btn-sm"
                  [routerLink]="actual.tipo === 'CONTACTO' ? ['/contactos'] : ['/contactos/empresas']"
                  [queryParams]="{ fichaId: actual.id }"
                >
                  Abrir Ficha 360°
                </a>
                <button
                  type="button"
                  class="btn btn-secundario btn-sm"
                  (click)="recargarTimelineActual()"
                >
                  Actualizar
                </button>
              </div>
            </header>

            <div class="timeline-cuerpo">
              <app-actividad-timeline
                [actividades]="actividades()"
                [cargando]="cargandoTimeline()"
                [guardandoNota]="guardandoNota()"
                [puedeAgregarNota]="puedeEditar()"
                [hayMasPaginas]="hayMasPaginas()"
                [permitirInspeccion]="true"
                (registrarNota)="registrarNota($event)"
                (cargarMas)="cargarSiguientePagina()"
                (seleccionarActividad)="abrirDetalleActividad($event)"
              />
            </div>
          } @else {
            <div class="estado-vacio">
              <h2 id="titulo-tl-panel" class="titulo-col">Línea de Tiempo Cronológica</h2>
              <p>Seleccione un contacto o empresa en el panel izquierdo para consultar o registrar actividades.</p>
            </div>
          }
        </section>
      </div>

      <!-- Modal Detalle completo de Actividad -->
      <dialog #dialogoDetalle class="modal-nativo" aria-labelledby="titulo-det-act">
        <div class="modal-cabecera">
          <h2 id="titulo-det-act" class="modal-titulo">
            Detalle de Actividad #{{ actividadEnDetalle()?.id }}
          </h2>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDetalleActividad()">
            Cerrar
          </button>
        </div>
        @if (actividadEnDetalle(); as act) {
          <div class="modal-cuerpo">
            <dl class="atributos-detalle">
              <div>
                <dt>Tipo de actividad</dt>
                <dd><app-badge-estado [texto]="act.tipo" variante="info" /></dd>
              </div>
              <div>
                <dt>Entidad origen</dt>
                <dd><code>{{ act.entidadTipo }} #{{ act.entidadId }}</code></dd>
              </div>
              <div>
                <dt>Fecha y hora (UTC)</dt>
                <dd>{{ act.fechaEvento | date:'yyyy-MM-dd HH:mm:ss' : 'UTC' }} UTC</dd>
              </div>
              <div>
                <dt>Autor</dt>
                <dd>{{ act.username ?? 'sistema' }}</dd>
              </div>
            </dl>

            <div class="bloque-texto-act">
              <span class="etiqueta-campo">Resumen</span>
              <p>{{ act.resumen }}</p>
            </div>

            @if (act.detalle) {
              <div class="bloque-texto-act">
                <span class="etiqueta-campo">Detalle</span>
                <p>{{ act.detalle }}</p>
              </div>
            }

            @if (entradasMetadata(act.metadata).length > 0) {
              <div class="bloque-texto-act">
                <span class="etiqueta-campo">Metadatos registrados</span>
                <table class="tabla-datos">
                  <thead>
                    <tr>
                      <th scope="col">Clave</th>
                      <th scope="col">Valor</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (item of entradasMetadata(act.metadata); track item.clave) {
                      <tr>
                        <td><code>{{ item.clave }}</code></td>
                        <td>{{ item.valor }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            }
          </div>
        }
        <div class="modal-pie">
          <button type="button" class="btn btn-primario" (click)="cerrarDetalleActividad()">
            Entendido
          </button>
        </div>
      </dialog>
    </div>
  `,
  styles: `
    .vista-actividades {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .layout-actividades {
      display: grid;
      grid-template-columns: minmax(290px, 360px) 1fr;
      gap: var(--esp-4);
      align-items: start;
    }

    @media (max-width: 900px) {
      .layout-actividades {
        grid-template-columns: 1fr;
      }
    }

    .selector-entidades {
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }

    .selector-cabecera {
      padding: var(--esp-4);
      border-block-end: 1px solid var(--color-borde);
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .titulo-col {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .tabs-tipo {
      display: flex;
      gap: var(--esp-2);
    }

    .fila-busqueda {
      display: flex;
      gap: var(--esp-2);
    }

    .lista-titulares {
      max-block-size: 560px;
      overflow-y: auto;
      display: flex;
      flex-direction: column;
    }

    .item-titular {
      padding: var(--esp-3) var(--esp-4);
      border: 0;
      border-block-end: 1px solid var(--color-borde);
      background-color: var(--color-superficie);
      text-align: start;
      display: flex;
      flex-direction: column;
      gap: var(--esp-1);
      cursor: pointer;
    }

    .item-titular:hover {
      background-color: var(--color-fondo);
    }

    .item-titular.seleccionado {
      background-color: var(--color-primario-suave);
      border-inline-start: 4px solid var(--color-primario);
    }

    .titular-fila {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .titular-nombre {
      font-size: var(--fs-sm);
      font-weight: 700;
      color: var(--color-texto);
    }

    .titular-sub {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .panel-timeline {
      display: flex;
      flex-direction: column;
    }

    .timeline-encabezado {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-start;
      justify-content: space-between;
      gap: var(--esp-3);
      padding: var(--esp-4) var(--esp-5);
      border-block-end: 1px solid var(--color-borde);
    }

    .etiqueta-tipo {
      margin: 0;
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      font-weight: 700;
      color: var(--color-primario);
    }

    .timeline-cuerpo {
      padding: var(--esp-4) var(--esp-5);
    }

    .atributos-detalle {
      margin: 0;
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
      gap: var(--esp-3);
    }

    .atributos-detalle dt {
      font-size: var(--fs-xs);
      font-weight: 600;
      color: var(--color-texto-3);
    }

    .atributos-detalle dd {
      margin: var(--esp-1) 0 0;
      font-size: var(--fs-sm);
      font-weight: 600;
    }

    .bloque-texto-act {
      display: flex;
      flex-direction: column;
      gap: var(--esp-1);
    }

    .bloque-texto-act p {
      margin: 0;
      padding: var(--esp-3);
      background-color: var(--color-fondo);
      border-radius: var(--radio-md);
      font-size: var(--fs-sm);
      white-space: pre-line;
    }
  `,
})
export class ActividadesCrmComponent implements OnInit {
  private readonly crmApi = inject(CrmApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoDetalleRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoDetalle');

  readonly varianteCiclo = varianteCicloVida;
  readonly puedeEditar = computed(() => this.authService.tienePermiso('CRM:EDITAR'));

  readonly tipoEntidad = signal<EntidadPersonalizable>('CONTACTO');
  readonly terminoBusqueda = signal<string>('');
  readonly cargandoTitulares = signal<boolean>(true);
  readonly contactos = signal<readonly ContactoItem[]>([]);
  readonly empresas = signal<readonly EmpresaItem[]>([]);

  readonly seleccionado = signal<RegistroSeleccionadoTimeline | null>(null);
  readonly actividades = signal<readonly ActividadTimelineItem[]>([]);
  readonly cargandoTimeline = signal<boolean>(false);
  readonly guardandoNota = signal<boolean>(false);
  readonly paginaActual = signal<number>(0);
  readonly hayMasPaginas = signal<boolean>(false);
  readonly totalEventos = signal<number>(0);

  readonly actividadEnDetalle = signal<ActividadTimelineItem | null>(null);
  readonly mensajeExito = signal<string>('');
  readonly mensajeError = signal<string>('');

  ngOnInit(): void {
    this.buscarTitulares();
  }

  cambiarTipoEntidad(tipo: EntidadPersonalizable): void {
    this.tipoEntidad.set(tipo);
    this.terminoBusqueda.set('');
    this.buscarTitulares();
  }

  buscarTitulares(): void {
    this.cargandoTitulares.set(true);
    this.mensajeError.set('');
    const q = this.terminoBusqueda().trim() || null;

    if (this.tipoEntidad() === 'CONTACTO') {
      this.crmApi
        .buscarContactos({ q, archivado: false, page: 0, size: 25, sort: 'apellidos,asc' })
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (pag) => {
            this.contactos.set(pag.content);
            this.cargandoTitulares.set(false);
            if (pag.content.length > 0 && this.seleccionado()?.tipo !== 'CONTACTO') {
              this.seleccionarContacto(pag.content[0]);
            }
          },
          error: (err: unknown) => {
            this.cargandoTitulares.set(false);
            this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los contactos.'));
          },
        });
    } else {
      this.crmApi
        .buscarEmpresas({ q, archivado: false, page: 0, size: 25, sort: 'razonSocial,asc' })
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (pag) => {
            this.empresas.set(pag.content);
            this.cargandoTitulares.set(false);
            if (pag.content.length > 0 && this.seleccionado()?.tipo !== 'EMPRESA') {
              this.seleccionarEmpresa(pag.content[0]);
            }
          },
          error: (err: unknown) => {
            this.cargandoTitulares.set(false);
            this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las empresas.'));
          },
        });
    }
  }

  seleccionarContacto(c: ContactoItem): void {
    this.seleccionado.set({
      tipo: 'CONTACTO',
      id: c.id,
      titulo: c.nombreCompleto,
      subtitulo: c.emailPrincipal ?? c.cargo ?? 'Contacto CRM',
    });
    this.cargarTimeline(0, false);
  }

  seleccionarEmpresa(e: EmpresaItem): void {
    this.seleccionado.set({
      tipo: 'EMPRESA',
      id: e.id,
      titulo: e.razonSocial,
      subtitulo: e.ruc ? `RUC ${e.ruc}` : (e.rubro ?? 'Empresa CRM'),
    });
    this.cargarTimeline(0, false);
  }

  recargarTimelineActual(): void {
    this.cargarTimeline(0, false);
  }

  cargarSiguientePagina(): void {
    this.cargarTimeline(this.paginaActual() + 1, true);
  }

  registrarNota(nota: NotaTimelineRequest): void {
    const actual = this.seleccionado();
    if (!actual) {
      return;
    }
    this.guardandoNota.set(true);
    this.mensajeError.set('');

    const obs$ =
      actual.tipo === 'CONTACTO'
        ? this.crmApi.agregarNotaContacto(actual.id, nota)
        : this.crmApi.agregarNotaEmpresa(actual.id, nota);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.guardandoNota.set(false);
        this.mensajeExito.set('Nota registrada en la línea de tiempo.');
        this.cargarTimeline(0, false);
      },
      error: (err: unknown) => {
        this.guardandoNota.set(false);
        this.mensajeError.set(extraerMensajeError(err, 'No se pudo registrar la nota.'));
      },
    });
  }

  abrirDetalleActividad(act: ActividadTimelineItem): void {
    this.actividadEnDetalle.set(act);
    const dlg = this.dialogoDetalleRef()?.nativeElement;
    if (!dlg) {
      return;
    }
    if (typeof dlg.showModal === 'function') {
      dlg.showModal();
    } else {
      dlg.setAttribute('open', '');
    }
  }

  cerrarDetalleActividad(): void {
    const dlg = this.dialogoDetalleRef()?.nativeElement;
    if (!dlg) {
      return;
    }
    if (typeof dlg.close === 'function') {
      dlg.close();
    } else {
      dlg.removeAttribute('open');
    }
  }

  entradasMetadata(
    meta: Readonly<Record<string, unknown>> | null
  ): readonly { readonly clave: string; readonly valor: string }[] {
    if (!meta) {
      return [];
    }
    return Object.entries(meta).map(([clave, val]) => ({
      clave,
      valor: String(val),
    }));
  }

  private cargarTimeline(page: number, anexar: boolean): void {
    const actual = this.seleccionado();
    if (!actual) {
      return;
    }
    this.cargandoTimeline.set(true);

    const obs$ =
      actual.tipo === 'CONTACTO'
        ? this.crmApi.listarLineaTiempoContacto(actual.id, page, 20)
        : this.crmApi.listarLineaTiempoEmpresa(actual.id, page, 20);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (pag) => {
        this.paginaActual.set(pag.page);
        this.totalEventos.set(pag.totalElements);
        this.hayMasPaginas.set(!pag.last);
        this.actividades.set(anexar ? [...this.actividades(), ...pag.content] : pag.content);
        this.cargandoTimeline.set(false);
      },
      error: (err: unknown) => {
        this.cargandoTimeline.set(false);
        this.mensajeError.set(
          extraerMensajeError(err, 'No se pudo cargar la línea de tiempo.')
        );
      },
    });
  }
}
