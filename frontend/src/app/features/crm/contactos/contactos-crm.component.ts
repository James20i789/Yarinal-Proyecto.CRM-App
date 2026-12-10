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
import {
  FormArray,
  FormGroup,
  FormsModule,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import {
  ActividadTimelineItem,
  CAMPOS_BASE_FILTRO_CONTACTO,
  CAMPOS_ORDEN_CONTACTO,
  CANALES_PREFERIDOS,
  CanalPreferido,
  CicloVidaCrm,
  ConsentimientoItem,
  ContactoEmpresaItemRequest,
  ContactoEmpresaVinculo,
  ContactoFicha360,
  ContactoItem,
  ContactoRequest,
  DireccionItem,
  DuplicadoCandidato,
  ETAPAS_CICLO_VIDA,
  EmailContactoItem,
  EmpresaItem,
  EtiquetaItem,
  FiltroRequest,
  NotaTimelineRequest,
  PropiedadDefItem,
  TIPOS_DOC_IDENTIDAD,
  TelefonoContactoItem,
  TipoDocumentoIdentidad,
  VistaGuardadaItem,
  descargarBlobCsv,
  varianteCicloVida,
  varianteRfm,
} from '../../../core/models/crm.models';
import { CrmApiService } from '../../../core/services/crm-api.service';
import { ActividadTimelineComponent } from '../../../shared/components/actividad-timeline/actividad-timeline.component';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { FilterBarComponent } from '../../../shared/components/filter-bar/filter-bar.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

type TabFichaContacto = 'resumen' | 'timeline' | 'privacidad';

@Component({
  selector: 'app-contactos-crm',
  imports: [
    ReactiveFormsModule,
    FormsModule,
    RouterLink,
    DatePipe,
    DecimalPipe,
    BadgeEstadoComponent,
    KpiCardComponent,
    FilterBarComponent,
    DataTableComponent,
    ActividadTimelineComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-contactos">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="barra-acciones-top">
        <div>
          <h2 class="subtitulo-seccion">Directorio de Contactos, Segmentación RFM y Ley N.º 29733</h2>
          <p class="ayuda-campo">
            Cartera de contactos con detección de duplicados, propiedades dinámicas, consentimientos y Ficha 360°.
          </p>
        </div>
        <div class="acciones-celda">
          @if (puedeEditar()) {
            <button
              type="button"
              class="btn btn-secundario"
              [disabled]="recalculandoRfm()"
              (click)="recalcularRfmGlobal()"
            >
              {{ recalculandoRfm() ? 'Recalculando RFM...' : 'Recalcular RFM' }}
            </button>
          }
          @if (puedeCrear()) {
            <button type="button" class="btn btn-primario" (click)="abrirModalCrear()">
              + Nuevo contacto
            </button>
          }
        </div>
      </div>

      <app-filter-bar
        [entidad]="'CONTACTO'"
        placeholderBusqueda="Nombre, apellidos, DNI/RUC, correo o teléfono..."
        [camposBase]="camposBase"
        [camposOrden]="camposOrden"
        campoOrdenDefecto="apellidos"
        [propiedadesPersonalizadas]="propiedadesContacto()"
        [etiquetasDisponibles]="etiquetasDisponibles()"
        [vistasGuardadas]="vistasGuardadas()"
        [usuarioActualId]="usuarioActualId()"
        [esAdmin]="esAdmin()"
        [puedeExportar]="puedeExportar()"
        [tamanoPagina]="tamanoPagina()"
        (aplicarFiltro)="ejecutarBusqueda($event)"
        (exportarCsv)="exportarCsv($event)"
        (guardarVista)="guardarVista($event)"
        (eliminarVista)="eliminarVista($event)"
      />

      <app-data-table
        ariaLabel="Listado paginado de contactos CRM"
        [cargando]="cargando()"
        mensajeCarga="Cargando contactos..."
        [error]="errorTabla()"
        [vacio]="contactos().length === 0"
        mensajeVacio="No se encontraron contactos con los criterios aplicados."
        [pagina]="paginaActual()"
        etiquetaEntidad="contactos"
        (cambioPagina)="irAPagina($event)"
        (cambioTamano)="cambiarTamanoPagina($event)"
        (reintentar)="recargarListado()"
      >
        <table class="tabla-datos">
          <thead>
            <tr>
              <th scope="col">Contacto</th>
              <th scope="col">Canales</th>
              <th scope="col">Empresas vinculadas</th>
              <th scope="col">Ciclo de vida</th>
              <th scope="col">Segmento RFM</th>
              <th scope="col">Compras (PEN)</th>
              <th scope="col">Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (cto of contactos(); track cto.id) {
              <tr>
                <td>
                  <div class="celda-principal">{{ cto.nombreCompleto }}</div>
                  <div class="celda-sub">
                    @if (cto.tipoDoc && cto.numDoc) {
                      <code>{{ cto.tipoDoc }} {{ cto.numDoc }}</code>
                    } @else {
                      <span>Sin doc.</span>
                    }
                    @if (cto.cargo) {
                      · {{ cto.cargo }}
                    }
                  </div>
                </td>
                <td>
                  <div>{{ cto.emailPrincipal ?? 'Sin correo' }}</div>
                  <div class="celda-sub">
                    {{ cto.telefonoPrincipal ?? 'Sin teléfono' }} · {{ cto.canalPreferido }}
                  </div>
                </td>
                <td>
                  @if (cto.empresas.length === 0) {
                    <span class="celda-sub">—</span>
                  } @else {
                    <div class="lista-emp-celda">
                      @for (vin of cto.empresas; track vin.empresaId) {
                        <a
                          class="enlace-empresa"
                          [routerLink]="['/contactos/empresas']"
                          [queryParams]="{ fichaId: vin.empresaId }"
                        >
                          {{ vin.empresaRazonSocial }} ({{ vin.rol }})
                        </a>
                      }
                    </div>
                  }
                </td>
                <td>
                  <app-badge-estado
                    [texto]="cto.cicloVida"
                    [variante]="varianteCiclo(cto.cicloVida)"
                  />
                  @if (cto.anonimizado) {
                    <app-badge-estado texto="Anonimizado" variante="error" />
                  } @else if (cto.archivado) {
                    <app-badge-estado texto="Archivado" variante="alerta" />
                  }
                </td>
                <td>
                  <app-badge-estado
                    [texto]="cto.segmentoRfm"
                    [variante]="varianteRfmFn(cto.segmentoRfm)"
                  />
                </td>
                <td>
                  <div><strong>S/ {{ cto.totalComprasMonto | number:'1.2-2' }}</strong></div>
                  <div class="celda-sub">{{ cto.totalComprasCant }} compra(s)</div>
                </td>
                <td>
                  <div class="acciones-celda">
                    <button
                      type="button"
                      class="btn btn-primario btn-sm"
                      (click)="abrirFicha360(cto.id)"
                    >
                      Ficha 360°
                    </button>
                    @if (puedeEditar() && !cto.anonimizado) {
                      <button
                        type="button"
                        class="btn btn-secundario btn-sm"
                        (click)="abrirModalEditar(cto)"
                      >
                        Editar
                      </button>
                    }
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </app-data-table>

      <!-- Drawer lateral Ficha 360 de Contacto -->
      @if (fichaAbierta()) {
        <div class="drawer-backdrop" (click)="cerrarFicha360()" aria-hidden="true"></div>
        <aside
          class="drawer-360"
          role="dialog"
          aria-modal="true"
          aria-labelledby="titulo-ficha-contacto"
        >
          @if (cargandoFicha()) {
            <div class="drawer-cuerpo">
              <p class="estado-vacio" role="status">Cargando Ficha 360° del contacto...</p>
            </div>
          } @else if (fichaActual(); as ficha) {
            <header class="drawer-cabecera">
              <div>
                <div class="acciones-celda">
                  <span class="ficha-id">CONTACTO #{{ ficha.contacto.id }}</span>
                  <app-badge-estado
                    [texto]="ficha.contacto.cicloVida"
                    [variante]="varianteCiclo(ficha.contacto.cicloVida)"
                  />
                  <app-badge-estado
                    [texto]="'RFM: ' + ficha.contacto.segmentoRfm"
                    [variante]="varianteRfmFn(ficha.contacto.segmentoRfm)"
                  />
                  @if (ficha.contacto.anonimizado) {
                    <app-badge-estado texto="Anonimizado Ley 29733" variante="error" />
                  }
                </div>
                <h2 id="titulo-ficha-contacto" class="drawer-titulo">
                  {{ ficha.contacto.nombreCompleto }}
                </h2>
                <p class="celda-sub">
                  {{ ficha.contacto.cargo ?? 'Sin cargo registrado' }}
                  @if (ficha.contacto.propietarioNombre) {
                    · Ejecutivo: {{ ficha.contacto.propietarioNombre }}
                  }
                </p>
              </div>
              <div class="acciones-celda">
                @if (puedeEditar() && !ficha.contacto.anonimizado) {
                  <button
                    type="button"
                    class="btn btn-secundario btn-sm"
                    (click)="abrirModalEditar(ficha.contacto)"
                  >
                    Editar
                  </button>
                }
                <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarFicha360()">
                  Cerrar
                </button>
              </div>
            </header>

            <nav class="tabs-ficha" aria-label="Secciones de Ficha 360 de contacto">
              <button
                type="button"
                class="tab-ficha"
                [class.activo]="tabFicha() === 'resumen'"
                (click)="tabFicha.set('resumen')"
              >
                Resumen y Relaciones
              </button>
              <button
                type="button"
                class="tab-ficha"
                [class.activo]="tabFicha() === 'timeline'"
                (click)="tabFicha.set('timeline')"
              >
                Timeline ({{ timelineEventos().length }})
              </button>
              <button
                type="button"
                class="tab-ficha"
                [class.activo]="tabFicha() === 'privacidad'"
                (click)="abrirTabPrivacidad(ficha.contacto.id)"
              >
                Ley N.º 29733 ({{ ficha.consentimientosVigentes.length }})
              </button>
            </nav>

            <div class="drawer-cuerpo">
              @if (tabFicha() === 'resumen') {
                <div class="kpis-ficha">
                  <app-kpi-card
                    etiqueta="Compras Acumuladas"
                    [valor]="'S/ ' + (ficha.resumenOperativo.totalComprasMonto | number:'1.2-2')"
                    [detalle]="ficha.resumenOperativo.totalComprasCantidad + ' compra(s)'"
                  />
                  <app-kpi-card
                    etiqueta="Oportunidades / Tickets"
                    [valor]="
                      ficha.resumenOperativo.oportunidadesAbiertas +
                      ' op. · ' +
                      ficha.resumenOperativo.ticketsAbiertos +
                      ' tkt'
                    "
                    detalle="Trazabilidad M3 y M11"
                  />
                </div>

                @if (puedeEditar() && !ficha.contacto.anonimizado) {
                  <div class="caja-accion-rapida">
                    <label for="ficha-cto-ciclo" class="etiqueta-campo">Cambiar ciclo de vida:</label>
                    <div class="fila-inline">
                      <select
                        id="ficha-cto-ciclo"
                        class="control-input"
                        [ngModel]="nuevoCicloFicha()"
                        (ngModelChange)="nuevoCicloFicha.set($event)"
                      >
                        @for (et of etapasCiclo; track et) {
                          <option [value]="et">{{ et }}</option>
                        }
                      </select>
                      <button
                        type="button"
                        class="btn btn-primario btn-sm"
                        (click)="actualizarCicloVidaDesdeFicha(ficha.contacto.id)"
                      >
                        Actualizar etapa
                      </button>
                    </div>
                  </div>
                }

                <section class="bloque-ficha">
                  <h3 class="subtitulo-ficha">Identificación, Canales y Direcciones</h3>
                  <dl class="grilla-datos">
                    <div>
                      <dt>Documento</dt>
                      <dd>
                        {{
                          ficha.contacto.tipoDoc && ficha.contacto.numDoc
                            ? ficha.contacto.tipoDoc + ' ' + ficha.contacto.numDoc
                            : '—'
                        }}
                      </dd>
                    </div>
                    <div>
                      <dt>Canal preferido / Cumpleaños</dt>
                      <dd>
                        {{ ficha.contacto.canalPreferido }} ·
                        {{ ficha.contacto.fechaNacimiento ?? '—' }}
                      </dd>
                    </div>
                    <div>
                      <dt>Correos electrónicos</dt>
                      <dd>
                        @for (em of ficha.contacto.emails; track em.email) {
                          <div>{{ em.email }} {{ em.principal ? '(principal)' : '' }}</div>
                        } @empty {
                          <span>—</span>
                        }
                      </dd>
                    </div>
                    <div>
                      <dt>Teléfonos</dt>
                      <dd>
                        @for (tl of ficha.contacto.telefonos; track tl.telefono) {
                          <div>
                            {{ tl.telefono }}
                            @if (tl.etiqueta) {
                              ({{ tl.etiqueta }})
                            }
                          </div>
                        } @empty {
                          <span>—</span>
                        }
                      </dd>
                    </div>
                  </dl>

                  @if (ficha.contacto.direcciones.length > 0) {
                    <ul class="lista-simple">
                      @for (d of ficha.contacto.direcciones; track $index) {
                        <li>
                          <strong>{{ d.tipo }}:</strong> {{ d.linea }}
                          @if (d.ciudad) {
                            , {{ d.ciudad }}
                          }
                          ({{ d.pais }})
                        </li>
                      }
                    </ul>
                  }

                  @if (entradasPropiedades(ficha.contacto.propiedadesPersonalizadas).length > 0) {
                    <div class="acciones-celda">
                      @for (
                        par of entradasPropiedades(ficha.contacto.propiedadesPersonalizadas);
                        track par.codigo
                      ) {
                        <span class="chip-prop">{{ par.codigo }}: <strong>{{ par.valor }}</strong></span>
                      }
                    </div>
                  }
                </section>

                <section class="bloque-ficha">
                  <h3 class="subtitulo-ficha">
                    Empresas Vinculadas ({{ ficha.contacto.empresas.length }})
                  </h3>
                  @if (ficha.contacto.empresas.length === 0) {
                    <p class="ayuda-campo">Este contacto no tiene empresas vinculadas.</p>
                  } @else {
                    <ul class="lista-tarjetas">
                      @for (ev of ficha.contacto.empresas; track ev.empresaId) {
                        <li class="tarjeta-vinculo">
                          <div>
                            <strong>{{ ev.empresaRazonSocial }}</strong>
                            <div class="celda-sub">
                              Rol: <strong>{{ ev.rol }}</strong>
                              @if (ev.empresaRuc) {
                                · RUC {{ ev.empresaRuc }}
                              }
                            </div>
                          </div>
                          <a
                            class="btn btn-secundario btn-sm"
                            [routerLink]="['/contactos/empresas']"
                            [queryParams]="{ fichaId: ev.empresaId }"
                          >
                            Ver empresa
                          </a>
                        </li>
                      }
                    </ul>
                  }
                </section>

                @if (!ficha.contacto.anonimizado) {
                  <section class="bloque-ficha">
                    <h3 class="subtitulo-ficha">Fusión de Duplicados y Archivo</h3>
                    @if (puedeEditar()) {
                      <div class="fila-inline">
                        <input
                          type="number"
                          min="1"
                          class="control-input"
                          placeholder="ID contacto duplicado a absorber"
                          aria-label="ID de contacto secundario para fusionar"
                          [ngModel]="idSecundarioFusion()"
                          (ngModelChange)="idSecundarioFusion.set($event)"
                        />
                        <button
                          type="button"
                          class="btn btn-secundario btn-sm"
                          [disabled]="!idSecundarioFusion()"
                          (click)="fusionarEnActual(ficha.contacto.id)"
                        >
                          Fusionar en este maestro
                        </button>
                      </div>
                    }
                    @if (puedeEliminar()) {
                      <div class="acciones-celda">
                        @if (!ficha.contacto.archivado) {
                          <button
                            type="button"
                            class="btn btn-peligro btn-sm"
                            (click)="cambiarArchivado(ficha.contacto.id, true)"
                          >
                            Archivar contacto
                          </button>
                        } @else {
                          <button
                            type="button"
                            class="btn btn-primario btn-sm"
                            (click)="cambiarArchivado(ficha.contacto.id, false)"
                          >
                            Restaurar contacto
                          </button>
                        }
                      </div>
                    }
                  </section>
                }
              }

              @if (tabFicha() === 'timeline') {
                <app-actividad-timeline
                  [actividades]="timelineEventos()"
                  [cargando]="cargandoTimeline()"
                  [guardandoNota]="guardandoNota()"
                  [puedeAgregarNota]="puedeEditar() && !ficha.contacto.anonimizado"
                  [hayMasPaginas]="timelineHayMas()"
                  (registrarNota)="agregarNotaFicha($event)"
                  (cargarMas)="cargarMasTimeline()"
                />
              }

              @if (tabFicha() === 'privacidad') {
                <section class="bloque-ficha">
                  <h3 class="subtitulo-ficha">
                    Consentimientos de Datos Personales (Ley N.º 29733 · Perú)
                  </h3>

                  @if (puedeEditar() && !ficha.contacto.anonimizado) {
                    <form
                      [formGroup]="consentimientoForm"
                      (ngSubmit)="registrarConsentimiento(ficha.contacto.id)"
                      class="caja-accion-rapida"
                    >
                      <div class="grilla-form">
                        <div class="campo-form">
                          <label for="cons-fin">Finalidad</label>
                          <input
                            id="cons-fin"
                            type="text"
                            class="control-input"
                            formControlName="finalidad"
                            placeholder="COMERCIAL / BOLETIN / POSTVENTA"
                            required
                          />
                        </div>
                        <div class="campo-form">
                          <label for="cons-canal">Canal</label>
                          <input
                            id="cons-canal"
                            type="text"
                            class="control-input"
                            formControlName="canal"
                            placeholder="WEB / WHATSAPP / CONTRATO"
                            required
                          />
                        </div>
                        <div class="campo-form">
                          <label for="cons-evid">Evidencia / Referencia</label>
                          <input
                            id="cons-evid"
                            type="text"
                            class="control-input"
                            formControlName="evidencia"
                            placeholder="Formulario #104"
                          />
                        </div>
                      </div>
                      <div class="fila-inline-justificada">
                        <label class="check-linea">
                          <input type="checkbox" formControlName="otorgado" />
                          <span>Consentimiento otorgado (desmarcar para registrar revocación)</span>
                        </label>
                        <button type="submit" class="btn btn-primario btn-sm">
                          Registrar constancia
                        </button>
                      </div>
                    </form>
                  }

                  @if (historialConsentimientos().length === 0) {
                    <p class="ayuda-campo">Sin registros de consentimiento para este contacto.</p>
                  } @else {
                    <ul class="lista-tarjetas">
                      @for (cs of historialConsentimientos(); track cs.id) {
                        <li class="tarjeta-vinculo">
                          <div>
                            <strong>{{ cs.finalidad }}</strong> · Canal: <code>{{ cs.canal }}</code>
                            <div class="celda-sub">
                              {{ cs.fecha | date:'yyyy-MM-dd HH:mm' }}
                              @if (cs.evidencia) {
                                · {{ cs.evidencia }}
                              }
                            </div>
                          </div>
                          <app-badge-estado
                            [texto]="cs.otorgado ? 'OTORGADO' : 'REVOCADO'"
                            [variante]="cs.otorgado ? 'exito' : 'error'"
                          />
                        </li>
                      }
                    </ul>
                  }
                </section>

                @if (puedeEliminar() && !ficha.contacto.anonimizado) {
                  <section class="bloque-ficha zona-peligro">
                    <h3 class="subtitulo-ficha">Anonimización Irreversible (Derecho de Cancelación)</h3>
                    <p class="ayuda-campo">
                      Elimina irreversiblemente nombres, documentos, correos, teléfonos y propiedades personales conservando el historial transaccional conforme a la Ley N.º 29733.
                    </p>
                    <label class="check-linea">
                      <input
                        type="checkbox"
                        [ngModel]="confirmacionAnonimizar()"
                        (ngModelChange)="confirmacionAnonimizar.set($event)"
                      />
                      <span>Confirmo que esta operación es irreversible.</span>
                    </label>
                    <div>
                      <button
                        type="button"
                        class="btn btn-peligro btn-sm"
                        [disabled]="!confirmacionAnonimizar()"
                        (click)="anonimizarContactoActual(ficha.contacto.id)"
                      >
                        Ejecutar anonimización Ley N.º 29733
                      </button>
                    </div>
                  </section>
                }
              }
            </div>
          }
        </aside>
      }

      <!-- Modal Crear / Editar Contacto -->
      <dialog #dialogoContacto class="modal-nativo modal-ancho" aria-labelledby="titulo-modal-cto">
        <div class="modal-cabecera">
          <h2 id="titulo-modal-cto" class="modal-titulo">
            {{ contactoEnEdicion() ? 'Editar contacto' : 'Registrar nuevo contacto' }}
          </h2>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalContacto()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="contactoForm" (ngSubmit)="guardarContacto()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }

            @if (duplicadosDetectados().length > 0) {
              <div class="alerta-banner alerta-info" role="status">
                <strong>Posibles contactos duplicados detectados:</strong>
                <ul class="lista-dup">
                  @for (dup of duplicadosDetectados(); track dup.id) {
                    <li>
                      #{{ dup.id }} · <strong>{{ dup.identificadorPrincipal }}</strong> ({{ dup.descripcion }})
                      — Coincide por: {{ dup.motivosCoincidencia.join(', ') }}
                    </li>
                  }
                </ul>
              </div>
            }

            <div class="grilla-form">
              <div class="campo-form">
                <label for="cto-nombres">Nombres *</label>
                <input
                  id="cto-nombres"
                  type="text"
                  class="control-input"
                  formControlName="nombres"
                  maxlength="100"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cto-apellidos">Apellidos *</label>
                <input
                  id="cto-apellidos"
                  type="text"
                  class="control-input"
                  formControlName="apellidos"
                  maxlength="100"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="cto-tipodoc">Tipo de documento</label>
                <select id="cto-tipodoc" class="control-input" formControlName="tipoDoc">
                  <option value="">Sin documento</option>
                  @for (td of tiposDoc; track td) {
                    <option [value]="td">{{ td }}</option>
                  }
                </select>
              </div>

              <div class="campo-form">
                <label for="cto-numdoc">Número de documento</label>
                <div class="fila-inline">
                  <input
                    id="cto-numdoc"
                    type="text"
                    class="control-input"
                    formControlName="numDoc"
                    maxlength="30"
                  />
                  <button
                    type="button"
                    class="btn btn-secundario btn-sm"
                    (click)="verificarDuplicadosFormulario()"
                  >
                    Validar
                  </button>
                </div>
              </div>

              <div class="campo-form">
                <label for="cto-cargo">Cargo</label>
                <input
                  id="cto-cargo"
                  type="text"
                  class="control-input"
                  formControlName="cargo"
                  maxlength="100"
                />
              </div>

              <div class="campo-form">
                <label for="cto-nac">Fecha de nacimiento</label>
                <input
                  id="cto-nac"
                  type="date"
                  class="control-input"
                  formControlName="fechaNacimiento"
                />
              </div>

              <div class="campo-form">
                <label for="cto-canal">Canal preferido</label>
                <select id="cto-canal" class="control-input" formControlName="canalPreferido">
                  @for (cn of canales; track cn) {
                    <option [value]="cn">{{ cn }}</option>
                  }
                </select>
              </div>

              <div class="campo-form">
                <label for="cto-ciclo">Ciclo de vida</label>
                <select id="cto-ciclo" class="control-input" formControlName="cicloVida">
                  @for (et of etapasCiclo; track et) {
                    <option [value]="et">{{ et }}</option>
                  }
                </select>
              </div>
            </div>

            <!-- Correos electronicos -->
            <fieldset class="grupo-subform" formArrayName="emails">
              <legend class="etiqueta-campo">
                Correos electrónicos
                <button type="button" class="btn btn-secundario btn-sm" (click)="agregarEmail()">
                  + Correo
                </button>
              </legend>
              @for (ctrl of emailsArray.controls; track $index; let i = $index) {
                <div [formGroupName]="i" class="fila-canal">
                  <input
                    type="email"
                    class="control-input"
                    formControlName="email"
                    placeholder="correo@empresa.pe"
                    aria-label="Correo electrónico"
                  />
                  <label class="check-linea">
                    <input type="checkbox" formControlName="principal" />
                    <span>Principal</span>
                  </label>
                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    (click)="eliminarEmail(i)"
                  >
                    Quitar
                  </button>
                </div>
              }
            </fieldset>

            <!-- Telefonos -->
            <fieldset class="grupo-subform" formArrayName="telefonos">
              <legend class="etiqueta-campo">
                Teléfonos
                <button type="button" class="btn btn-secundario btn-sm" (click)="agregarTelefono()">
                  + Teléfono
                </button>
              </legend>
              @for (ctrl of telefonosArray.controls; track $index; let i = $index) {
                <div [formGroupName]="i" class="fila-tel">
                  <input
                    type="tel"
                    class="control-input"
                    formControlName="telefono"
                    placeholder="+51 999 888 777"
                    aria-label="Teléfono"
                  />
                  <input
                    type="text"
                    class="control-input"
                    formControlName="etiqueta"
                    placeholder="Móvil / Oficina"
                    aria-label="Etiqueta de teléfono"
                  />
                  <label class="check-linea">
                    <input type="checkbox" formControlName="principal" />
                    <span>Principal</span>
                  </label>
                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    (click)="eliminarTelefono(i)"
                  >
                    Quitar
                  </button>
                </div>
              }
            </fieldset>

            <!-- Empresas vinculadas N:M con rol -->
            <fieldset class="grupo-subform" formArrayName="empresas">
              <legend class="etiqueta-campo">
                Empresas vinculadas y rol
                <button
                  type="button"
                  class="btn btn-secundario btn-sm"
                  (click)="agregarVinculoEmpresa()"
                >
                  + Vincular empresa
                </button>
              </legend>
              @for (ctrl of empresasArray.controls; track $index; let i = $index) {
                <div [formGroupName]="i" class="fila-tel">
                  <select
                    class="control-input"
                    formControlName="empresaId"
                    aria-label="Empresa vinculada"
                  >
                    <option value="">Seleccione empresa...</option>
                    @for (emp of catalogoEmpresas(); track emp.id) {
                      <option [value]="emp.id">{{ emp.razonSocial }}</option>
                    }
                  </select>
                  <input
                    type="text"
                    class="control-input"
                    formControlName="rol"
                    placeholder="Ej. Jefe de Compras"
                    aria-label="Rol en la empresa"
                  />
                  <label class="check-linea">
                    <input type="checkbox" formControlName="principal" />
                    <span>Principal</span>
                  </label>
                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    (click)="eliminarVinculoEmpresa(i)"
                  >
                    Quitar
                  </button>
                </div>
              }
            </fieldset>

            <!-- Direcciones -->
            <fieldset class="grupo-subform" formArrayName="direcciones">
              <legend class="etiqueta-campo">
                Direcciones físicas
                <button type="button" class="btn btn-secundario btn-sm" (click)="agregarDireccion()">
                  + Dirección
                </button>
              </legend>
              @for (ctrl of direccionesArray.controls; track $index; let i = $index) {
                <div [formGroupName]="i" class="fila-dir">
                  <input
                    type="text"
                    class="control-input"
                    formControlName="tipo"
                    placeholder="OFICINA"
                    aria-label="Tipo de dirección"
                  />
                  <input
                    type="text"
                    class="control-input"
                    formControlName="linea"
                    placeholder="Dirección completa"
                    aria-label="Línea de dirección"
                  />
                  <input
                    type="text"
                    class="control-input"
                    formControlName="ciudad"
                    placeholder="Ciudad"
                    aria-label="Ciudad"
                  />
                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    (click)="eliminarDireccion(i)"
                  >
                    Quitar
                  </button>
                </div>
              }
            </fieldset>

            <div class="campo-form">
              <label for="cto-notas">Notas comerciales</label>
              <textarea
                id="cto-notas"
                rows="2"
                class="control-input"
                formControlName="notas"
                maxlength="2000"
              ></textarea>
            </div>

            <!-- Etiquetas -->
            @if (etiquetasDisponibles().length > 0) {
              <fieldset class="grupo-subform">
                <legend class="etiqueta-campo">Etiquetas</legend>
                <div class="acciones-celda">
                  @for (et of etiquetasDisponibles(); track et.id) {
                    <label class="check-linea">
                      <input
                        type="checkbox"
                        [checked]="etiquetasFormIds().includes(et.id)"
                        (change)="alternarEtiquetaForm(et.id)"
                      />
                      <span>{{ et.nombre }}</span>
                    </label>
                  }
                </div>
              </fieldset>
            }

            <!-- Propiedades personalizadas -->
            @if (propiedadesContacto().length > 0) {
              <fieldset class="grupo-subform">
                <legend class="etiqueta-campo">Propiedades personalizadas de Contacto</legend>
                <div class="grilla-form">
                  @for (prop of propiedadesContacto(); track prop.id) {
                    <div class="campo-form">
                      <label [attr.for]="'cto-prop-' + prop.codigo">
                        {{ prop.etiqueta }} {{ prop.obligatorio ? '*' : '' }}
                      </label>
                      @if (prop.tipoDato === 'BOOLEANO') {
                        <select
                          [id]="'cto-prop-' + prop.codigo"
                          class="control-input"
                          [ngModel]="valoresPropiedadesForm()[prop.codigo] ?? ''"
                          [ngModelOptions]="{ standalone: true }"
                          (ngModelChange)="actualizarPropiedadForm(prop.codigo, $event)"
                        >
                          <option value="">Sin definir</option>
                          <option value="true">Sí (true)</option>
                          <option value="false">No (false)</option>
                        </select>
                      } @else if (prop.tipoDato === 'LISTA') {
                        <select
                          [id]="'cto-prop-' + prop.codigo"
                          class="control-input"
                          [ngModel]="valoresPropiedadesForm()[prop.codigo] ?? ''"
                          [ngModelOptions]="{ standalone: true }"
                          (ngModelChange)="actualizarPropiedadForm(prop.codigo, $event)"
                        >
                          <option value="">Seleccione...</option>
                          @for (op of prop.opcionesJson ?? []; track op) {
                            <option [value]="op">{{ op }}</option>
                          }
                        </select>
                      } @else {
                        <input
                          [id]="'cto-prop-' + prop.codigo"
                          class="control-input"
                          [type]="
                            prop.tipoDato === 'NUMERO'
                              ? 'number'
                              : prop.tipoDato === 'FECHA'
                                ? 'date'
                                : 'text'
                          "
                          [ngModel]="valoresPropiedadesForm()[prop.codigo] ?? ''"
                          [ngModelOptions]="{ standalone: true }"
                          (ngModelChange)="actualizarPropiedadForm(prop.codigo, $event)"
                        />
                      }
                    </div>
                  }
                </div>
              </fieldset>
            }
          </div>

          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalContacto()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar contacto' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-contactos {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .barra-acciones-top {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-3);
    }

    .subtitulo-seccion {
      margin: 0;
      font-size: var(--fs-lg);
    }

    .celda-principal {
      font-weight: 600;
      color: var(--color-texto);
    }

    .celda-sub {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .lista-emp-celda {
      display: flex;
      flex-direction: column;
      gap: 2px;
    }

    .enlace-empresa {
      font-size: var(--fs-xs);
      font-weight: 600;
    }

    .kpis-ficha {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: var(--esp-3);
    }

    .caja-accion-rapida {
      padding: var(--esp-3);
      background-color: var(--color-fondo);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .fila-inline {
      display: flex;
      gap: var(--esp-2);
      align-items: center;
    }

    .fila-inline-justificada {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .bloque-ficha {
      padding-block-start: var(--esp-2);
      border-block-start: 1px solid var(--color-borde);
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .zona-peligro {
      padding: var(--esp-3);
      border: 1px solid #FCA5A5;
      border-radius: var(--radio-md);
      background-color: var(--color-error-suave);
    }

    .subtitulo-ficha {
      margin: 0;
      font-size: var(--fs-base);
    }

    .grilla-datos {
      margin: 0;
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: var(--esp-3);
    }

    .grilla-datos dt {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .grilla-datos dd {
      margin: 2px 0 0;
      font-size: var(--fs-sm);
      font-weight: 600;
    }

    .lista-simple {
      margin: 0;
      padding-inline-start: var(--esp-4);
      font-size: var(--fs-sm);
    }

    .chip-prop {
      padding: 0.2rem 0.55rem;
      border-radius: var(--radio-sm);
      background-color: var(--color-superficie-alt);
      font-size: var(--fs-xs);
    }

    .lista-tarjetas {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .tarjeta-vinculo {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    dialog.modal-ancho {
      inline-size: min(880px, calc(100vw - 2rem));
    }

    .grupo-subform {
      margin: 0;
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .fila-canal {
      display: grid;
      grid-template-columns: 1fr auto auto;
      gap: var(--esp-2);
      align-items: center;
    }

    .fila-tel,
    .fila-dir {
      display: grid;
      grid-template-columns: 1.5fr 1fr auto auto;
      gap: var(--esp-2);
      align-items: center;
    }

    @media (max-width: 720px) {
      .fila-canal,
      .fila-tel,
      .fila-dir {
        grid-template-columns: 1fr;
      }
    }

    .lista-dup {
      margin: var(--esp-1) 0 0;
      padding-inline-start: var(--esp-4);
      font-size: var(--fs-xs);
    }
  `,
})
export class ContactosCrmComponent implements OnInit {
  private readonly crmApi = inject(CrmApiService);
  private readonly authService = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoContactoRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoContacto');

  readonly camposBase = CAMPOS_BASE_FILTRO_CONTACTO;
  readonly camposOrden = CAMPOS_ORDEN_CONTACTO;
  readonly etapasCiclo = ETAPAS_CICLO_VIDA;
  readonly canales = CANALES_PREFERIDOS;
  readonly tiposDoc = TIPOS_DOC_IDENTIDAD;
  readonly varianteCiclo = varianteCicloVida;
  readonly varianteRfmFn = varianteRfm;

  readonly usuarioActualId = computed(() => this.authService.usuarioActual()?.id ?? null);
  readonly esAdmin = computed(() => this.authService.tieneRol('ADMIN'));
  readonly puedeCrear = computed(() => this.authService.tienePermiso('CRM:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('CRM:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('CRM:ELIMINAR'));
  readonly puedeExportar = computed(() => this.authService.tienePermiso('CRM:EXPORTAR'));

  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly recalculandoRfm = signal<boolean>(false);
  readonly errorTabla = signal<string>('');
  readonly mensajeExito = signal<string>('');
  readonly mensajeError = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly tamanoPagina = signal<number>(20);
  readonly ultimoFiltro = signal<FiltroRequest>({
    archivado: false,
    page: 0,
    size: 20,
    sort: 'apellidos,asc',
  });
  readonly paginaActual = signal<PageResponse<ContactoItem> | null>(null);
  readonly contactos = computed(() => this.paginaActual()?.content ?? []);

  readonly etiquetasDisponibles = signal<readonly EtiquetaItem[]>([]);
  readonly propiedadesContacto = signal<readonly PropiedadDefItem[]>([]);
  readonly vistasGuardadas = signal<readonly VistaGuardadaItem[]>([]);
  readonly catalogoEmpresas = signal<readonly EmpresaItem[]>([]);

  readonly contactoEnEdicion = signal<ContactoItem | null>(null);
  readonly etiquetasFormIds = signal<readonly number[]>([]);
  readonly valoresPropiedadesForm = signal<Record<string, string>>({});
  readonly duplicadosDetectados = signal<readonly DuplicadoCandidato[]>([]);

  // Ficha 360 lateral
  readonly fichaAbierta = signal<boolean>(false);
  readonly cargandoFicha = signal<boolean>(false);
  readonly fichaActual = signal<ContactoFicha360 | null>(null);
  readonly tabFicha = signal<TabFichaContacto>('resumen');
  readonly nuevoCicloFicha = signal<CicloVidaCrm>('LEAD');
  readonly idSecundarioFusion = signal<string>('');
  readonly historialConsentimientos = signal<readonly ConsentimientoItem[]>([]);
  readonly confirmacionAnonimizar = signal<boolean>(false);

  readonly timelineEventos = signal<readonly ActividadTimelineItem[]>([]);
  readonly cargandoTimeline = signal<boolean>(false);
  readonly guardandoNota = signal<boolean>(false);
  readonly timelinePagina = signal<number>(0);
  readonly timelineHayMas = signal<boolean>(false);

  readonly contactoForm = this.fb.group({
    nombres: ['', [Validators.required, Validators.maxLength(100)]],
    apellidos: ['', [Validators.required, Validators.maxLength(100)]],
    tipoDoc: [''],
    numDoc: [''],
    cargo: [''],
    fechaNacimiento: [''],
    canalPreferido: ['EMAIL' as CanalPreferido],
    cicloVida: ['LEAD' as CicloVidaCrm],
    notas: [''],
    emails: this.fb.array<FormGroup>([]),
    telefonos: this.fb.array<FormGroup>([]),
    empresas: this.fb.array<FormGroup>([]),
    direcciones: this.fb.array<FormGroup>([]),
  });

  readonly consentimientoForm = this.fb.group({
    finalidad: ['COMERCIAL', [Validators.required, Validators.maxLength(60)]],
    canal: ['WEB', [Validators.required, Validators.maxLength(30)]],
    evidencia: [''],
    otorgado: [true],
  });

  get emailsArray(): FormArray<FormGroup> {
    return this.contactoForm.controls.emails;
  }

  get telefonosArray(): FormArray<FormGroup> {
    return this.contactoForm.controls.telefonos;
  }

  get empresasArray(): FormArray<FormGroup> {
    return this.contactoForm.controls.empresas;
  }

  get direccionesArray(): FormArray<FormGroup> {
    return this.contactoForm.controls.direcciones;
  }

  ngOnInit(): void {
    this.cargarCatalogosAuxiliares();
    this.ejecutarBusqueda(this.ultimoFiltro());

    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const fichaId = Number(params.get('fichaId'));
      if (!Number.isNaN(fichaId) && fichaId > 0) {
        this.abrirFicha360(fichaId);
      }
    });
  }

  ejecutarBusqueda(filtro: FiltroRequest): void {
    this.ultimoFiltro.set(filtro);
    this.cargando.set(true);
    this.errorTabla.set('');

    this.crmApi
      .buscarContactos(filtro)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pag) => {
          this.paginaActual.set(pag);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.errorTabla.set(
            extraerMensajeError(err, 'No se pudo cargar el listado de contactos.')
          );
        },
      });
  }

  recargarListado(): void {
    this.ejecutarBusqueda(this.ultimoFiltro());
  }

  irAPagina(page: number): void {
    this.ejecutarBusqueda({ ...this.ultimoFiltro(), page });
  }

  cambiarTamanoPagina(size: number): void {
    this.tamanoPagina.set(size);
    this.ejecutarBusqueda({ ...this.ultimoFiltro(), page: 0, size });
  }

  recalcularRfmGlobal(): void {
    this.recalculandoRfm.set(true);
    this.mensajeError.set('');
    this.crmApi
      .recalcularRfm()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.recalculandoRfm.set(false);
          this.mensajeExito.set(
            `Segmentación RFM recalculada (${res.contactosActualizados} contacto(s) actualizados).`
          );
          this.recargarListado();
        },
        error: (err: unknown) => {
          this.recalculandoRfm.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo recalcular RFM.'));
        },
      });
  }

  exportarCsv(filtro: FiltroRequest): void {
    this.crmApi
      .exportarContactosCsv(filtro)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (blob) => {
          descargarBlobCsv(blob, 'contactos.csv');
          this.mensajeExito.set('Exportación CSV de contactos generada correctamente.');
        },
        error: (err: unknown) => {
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo exportar el CSV de contactos.')
          );
        },
      });
  }

  guardarVista(ev: {
    readonly nombre: string;
    readonly compartida: boolean;
    readonly filtro: FiltroRequest;
  }): void {
    this.crmApi
      .crearVistaGuardada({
        entidad: 'CONTACTO',
        nombre: ev.nombre,
        compartida: ev.compartida,
        filtro: ev.filtro,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (creada) => {
          this.mensajeExito.set(`Vista '${creada.nombre}' guardada.`);
          this.cargarVistasGuardadas();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo guardar la vista.'));
        },
      });
  }

  eliminarVista(id: number): void {
    this.crmApi
      .eliminarVistaGuardada(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set('Vista guardada eliminada.');
          this.cargarVistasGuardadas();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo eliminar la vista.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.contactoEnEdicion.set(null);
    this.errorModal.set('');
    this.duplicadosDetectados.set([]);
    this.etiquetasFormIds.set([]);
    this.valoresPropiedadesForm.set({});

    this.emailsArray.clear();
    this.telefonosArray.clear();
    this.empresasArray.clear();
    this.direccionesArray.clear();
    this.agregarEmail({ email: '', principal: true });

    this.contactoForm.reset({
      nombres: '',
      apellidos: '',
      tipoDoc: '',
      numDoc: '',
      cargo: '',
      fechaNacimiento: '',
      canalPreferido: 'EMAIL',
      cicloVida: 'LEAD',
      notas: '',
    });
    this.cargarEmpresasParaSelector();
    this.mostrarDialogo(this.dialogoContactoRef()?.nativeElement);
  }

  abrirModalEditar(cto: ContactoItem): void {
    this.contactoEnEdicion.set(cto);
    this.errorModal.set('');
    this.duplicadosDetectados.set([]);
    this.etiquetasFormIds.set(cto.etiquetas.map((e) => e.id));
    this.valoresPropiedadesForm.set({ ...cto.propiedadesPersonalizadas });

    this.emailsArray.clear();
    for (const em of cto.emails) {
      this.agregarEmail(em);
    }
    this.telefonosArray.clear();
    for (const tl of cto.telefonos) {
      this.agregarTelefono(tl);
    }
    this.empresasArray.clear();
    for (const emp of cto.empresas) {
      this.agregarVinculoEmpresa(emp);
    }
    this.direccionesArray.clear();
    for (const d of cto.direcciones) {
      this.agregarDireccion(d);
    }

    this.contactoForm.reset({
      nombres: cto.nombres,
      apellidos: cto.apellidos,
      tipoDoc: cto.tipoDoc ?? '',
      numDoc: cto.numDoc ?? '',
      cargo: cto.cargo ?? '',
      fechaNacimiento: cto.fechaNacimiento ?? '',
      canalPreferido: cto.canalPreferido,
      cicloVida: cto.cicloVida,
      notas: cto.notas ?? '',
    });
    this.cargarEmpresasParaSelector();
    this.mostrarDialogo(this.dialogoContactoRef()?.nativeElement);
  }

  cerrarModalContacto(): void {
    this.ocultarDialogo(this.dialogoContactoRef()?.nativeElement);
  }

  agregarEmail(inicial?: EmailContactoItem): void {
    this.emailsArray.push(
      this.fb.group({
        email: [inicial?.email ?? ''],
        principal: [inicial?.principal ?? this.emailsArray.length === 0],
      })
    );
  }

  eliminarEmail(idx: number): void {
    this.emailsArray.removeAt(idx);
  }

  agregarTelefono(inicial?: TelefonoContactoItem): void {
    this.telefonosArray.push(
      this.fb.group({
        telefono: [inicial?.telefono ?? ''],
        etiqueta: [inicial?.etiqueta ?? 'Móvil'],
        principal: [inicial?.principal ?? this.telefonosArray.length === 0],
      })
    );
  }

  eliminarTelefono(idx: number): void {
    this.telefonosArray.removeAt(idx);
  }

  agregarVinculoEmpresa(inicial?: ContactoEmpresaVinculo): void {
    this.empresasArray.push(
      this.fb.group({
        empresaId: [inicial?.empresaId ? String(inicial.empresaId) : ''],
        rol: [inicial?.rol ?? 'Contacto Comercial'],
        principal: [inicial?.principal ?? this.empresasArray.length === 0],
      })
    );
  }

  eliminarVinculoEmpresa(idx: number): void {
    this.empresasArray.removeAt(idx);
  }

  agregarDireccion(inicial?: DireccionItem): void {
    this.direccionesArray.push(
      this.fb.group({
        tipo: [inicial?.tipo ?? 'OFICINA'],
        linea: [inicial?.linea ?? ''],
        ciudad: [inicial?.ciudad ?? ''],
        principal: [inicial?.principal ?? this.direccionesArray.length === 0],
      })
    );
  }

  eliminarDireccion(idx: number): void {
    this.direccionesArray.removeAt(idx);
  }

  alternarEtiquetaForm(id: number): void {
    const set = new Set(this.etiquetasFormIds());
    if (set.has(id)) {
      set.delete(id);
    } else {
      set.add(id);
    }
    this.etiquetasFormIds.set([...set]);
  }

  actualizarPropiedadForm(codigo: string, valor: string): void {
    this.valoresPropiedadesForm.update((actual) => ({ ...actual, [codigo]: String(valor ?? '') }));
  }

  verificarDuplicadosFormulario(): void {
    const raw = this.contactoForm.getRawValue();
    const primerEmail =
      (this.emailsArray.at(0)?.getRawValue() as { email?: string } | undefined)?.email ?? '';
    const primerTel =
      (this.telefonosArray.at(0)?.getRawValue() as { telefono?: string } | undefined)?.telefono ??
      '';

    if (!primerEmail.trim() && !primerTel.trim() && !raw.numDoc.trim()) {
      return;
    }

    this.crmApi
      .detectarContactosDuplicados({
        email: primerEmail,
        telefono: primerTel,
        tipoDoc: raw.tipoDoc ? (raw.tipoDoc as TipoDocumentoIdentidad) : null,
        numDoc: raw.numDoc,
        excluirId: this.contactoEnEdicion()?.id ?? null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.duplicadosDetectados.set(lista),
        error: () => this.duplicadosDetectados.set([]),
      });
  }

  guardarContacto(): void {
    const raw = this.contactoForm.getRawValue();
    if (!raw.nombres.trim() || !raw.apellidos.trim()) {
      this.errorModal.set('Los nombres y apellidos del contacto son obligatorios.');
      return;
    }
    const tieneTipoDoc = Boolean(raw.tipoDoc);
    const tieneNumDoc = Boolean(raw.numDoc.trim());
    if (tieneTipoDoc !== tieneNumDoc) {
      this.errorModal.set('Indique tanto el tipo como el número de documento (o deje ambos vacíos).');
      return;
    }

    const emails: EmailContactoItem[] = this.emailsArray.controls
      .map((g) => g.getRawValue() as { email: string; principal: boolean })
      .filter((e) => e.email.trim().length > 0)
      .map((e) => ({ email: e.email.trim(), principal: Boolean(e.principal) }));

    const telefonos: TelefonoContactoItem[] = this.telefonosArray.controls
      .map((g) => g.getRawValue() as { telefono: string; etiqueta: string; principal: boolean })
      .filter((t) => t.telefono.trim().length > 0)
      .map((t) => ({
        telefono: t.telefono.trim(),
        etiqueta: t.etiqueta.trim() || null,
        principal: Boolean(t.principal),
      }));

    const empresas: ContactoEmpresaItemRequest[] = this.empresasArray.controls
      .map((g) => g.getRawValue() as { empresaId: string; rol: string; principal: boolean })
      .filter((v) => v.empresaId && v.rol.trim().length > 0)
      .map((v) => ({
        empresaId: Number(v.empresaId),
        rol: v.rol.trim(),
        principal: Boolean(v.principal),
      }));

    const direcciones: DireccionItem[] = this.direccionesArray.controls
      .map((g) => g.getRawValue() as { tipo: string; linea: string; ciudad: string; principal: boolean })
      .filter((d) => d.linea.trim().length > 0)
      .map((d) => ({
        tipo: d.tipo.trim() || 'PRINCIPAL',
        linea: d.linea.trim(),
        ciudad: d.ciudad.trim() || null,
        region: null,
        pais: 'Peru',
        codigoPostal: null,
        principal: Boolean(d.principal),
      }));

    const propsLimpias: Record<string, string> = {};
    for (const [k, v] of Object.entries(this.valoresPropiedadesForm())) {
      if (v.trim()) {
        propsLimpias[k] = v.trim();
      }
    }

    const payload: ContactoRequest = {
      nombres: raw.nombres.trim(),
      apellidos: raw.apellidos.trim(),
      tipoDoc: raw.tipoDoc ? (raw.tipoDoc as TipoDocumentoIdentidad) : null,
      numDoc: raw.numDoc.trim() || null,
      cargo: raw.cargo.trim() || null,
      fechaNacimiento: raw.fechaNacimiento || null,
      canalPreferido: raw.canalPreferido,
      cicloVida: raw.cicloVida,
      propietarioId: this.contactoEnEdicion()?.propietarioId ?? null,
      notas: raw.notas.trim() || null,
      emails,
      telefonos,
      direcciones,
      empresas,
      etiquetaIds: this.etiquetasFormIds(),
      propiedadesPersonalizadas: propsLimpias,
    };

    const edicion = this.contactoEnEdicion();
    this.guardando.set(true);
    this.errorModal.set('');

    const obs$ = edicion
      ? this.crmApi.actualizarContacto(edicion.id, payload)
      : this.crmApi.crearContacto(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (guardado) => {
        this.guardando.set(false);
        this.cerrarModalContacto();
        this.mensajeExito.set(`Contacto '${guardado.nombreCompleto}' guardado correctamente.`);
        this.recargarListado();
        if (this.fichaAbierta() && this.fichaActual()?.contacto.id === guardado.id) {
          this.abrirFicha360(guardado.id);
        }
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar el contacto.'));
      },
    });
  }

  abrirFicha360(id: number): void {
    this.fichaAbierta.set(true);
    this.cargandoFicha.set(true);
    this.idSecundarioFusion.set('');
    this.confirmacionAnonimizar.set(false);

    this.crmApi
      .obtenerFicha360Contacto(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (ficha) => {
          this.fichaActual.set(ficha);
          this.nuevoCicloFicha.set(ficha.contacto.cicloVida);
          this.historialConsentimientos.set(ficha.consentimientosVigentes);
          this.timelineEventos.set(ficha.lineaTiempoReciente);
          this.timelinePagina.set(0);
          this.timelineHayMas.set(ficha.lineaTiempoReciente.length >= 20);
          this.cargandoFicha.set(false);
        },
        error: (err: unknown) => {
          this.cargandoFicha.set(false);
          this.fichaAbierta.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo cargar la Ficha 360° del contacto.')
          );
        },
      });
  }

  cerrarFicha360(): void {
    this.fichaAbierta.set(false);
    this.fichaActual.set(null);
  }

  abrirTabPrivacidad(contactoId: number): void {
    this.tabFicha.set('privacidad');
    this.crmApi
      .listarConsentimientosContacto(contactoId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.historialConsentimientos.set(lista),
        error: () => {},
      });
  }

  actualizarCicloVidaDesdeFicha(id: number): void {
    this.crmApi
      .cambiarCicloVidaContacto(id, { cicloVida: this.nuevoCicloFicha() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set('Ciclo de vida del contacto actualizado.');
          this.abrirFicha360(id);
          this.recargarListado();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo actualizar el ciclo de vida.'));
        },
      });
  }

  cambiarArchivado(id: number, archivar: boolean): void {
    const obs$ = archivar
      ? this.crmApi.archivarContacto(id)
      : this.crmApi.restaurarContacto(id);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.mensajeExito.set(archivar ? 'Contacto archivado.' : 'Contacto restaurado.');
        this.abrirFicha360(id);
        this.recargarListado();
      },
      error: (err: unknown) => {
        this.mensajeError.set(extraerMensajeError(err, 'No se pudo cambiar el estado de archivo.'));
      },
    });
  }

  fusionarEnActual(maestroId: number): void {
    const secId = Number(this.idSecundarioFusion());
    if (Number.isNaN(secId) || secId <= 0) {
      return;
    }
    this.crmApi
      .fusionarContacto(maestroId, {
        secundarioId: secId,
        motivo: 'Fusión ejecutada desde Ficha 360°',
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(
            `Contacto #${secId} fusionado exitosamente en #${maestroId}.`
          );
          this.idSecundarioFusion.set('');
          this.abrirFicha360(maestroId);
          this.recargarListado();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo fusionar el contacto.'));
        },
      });
  }

  registrarConsentimiento(contactoId: number): void {
    const raw = this.consentimientoForm.getRawValue();
    if (!raw.finalidad.trim() || !raw.canal.trim()) {
      return;
    }
    this.crmApi
      .registrarConsentimientoContacto(contactoId, {
        finalidad: raw.finalidad.trim().toUpperCase(),
        canal: raw.canal.trim().toUpperCase(),
        evidencia: raw.evidencia.trim() || null,
        otorgado: raw.otorgado,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set('Constancia de consentimiento Ley N.º 29733 registrada.');
          this.abrirFicha360(contactoId);
          this.abrirTabPrivacidad(contactoId);
        },
        error: (err: unknown) => {
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo registrar el consentimiento.')
          );
        },
      });
  }

  anonimizarContactoActual(contactoId: number): void {
    if (!this.confirmacionAnonimizar()) {
      return;
    }
    this.crmApi
      .anonimizarContacto(contactoId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(
            `Contacto #${contactoId} anonimizado irreversiblemente conforme a la Ley N.º 29733.`
          );
          this.confirmacionAnonimizar.set(false);
          this.abrirFicha360(contactoId);
          this.recargarListado();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo anonimizar el contacto.'));
        },
      });
  }

  agregarNotaFicha(nota: NotaTimelineRequest): void {
    const contactoId = this.fichaActual()?.contacto.id;
    if (!contactoId) {
      return;
    }
    this.guardandoNota.set(true);
    this.crmApi
      .agregarNotaContacto(contactoId, nota)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardandoNota.set(false);
          this.cargarTimelineContacto(contactoId, 0, false);
        },
        error: (err: unknown) => {
          this.guardandoNota.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo registrar la nota.'));
        },
      });
  }

  cargarMasTimeline(): void {
    const contactoId = this.fichaActual()?.contacto.id;
    if (!contactoId) {
      return;
    }
    this.cargarTimelineContacto(contactoId, this.timelinePagina() + 1, true);
  }

  entradasPropiedades(
    mapa: Readonly<Record<string, string>>
  ): readonly { readonly codigo: string; readonly valor: string }[] {
    return Object.entries(mapa ?? {}).map(([codigo, valor]) => ({ codigo, valor }));
  }

  private cargarTimelineContacto(id: number, page: number, anexar: boolean): void {
    this.cargandoTimeline.set(true);
    this.crmApi
      .listarLineaTiempoContacto(id, page, 20)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pag) => {
          this.timelinePagina.set(pag.page);
          this.timelineHayMas.set(!pag.last);
          this.timelineEventos.set(
            anexar ? [...this.timelineEventos(), ...pag.content] : pag.content
          );
          this.cargandoTimeline.set(false);
        },
        error: () => this.cargandoTimeline.set(false),
      });
  }

  private cargarCatalogosAuxiliares(): void {
    this.crmApi
      .listarEtiquetas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.etiquetasDisponibles.set(l), error: () => {} });
    this.crmApi
      .listarPropiedades('CONTACTO', true)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.propiedadesContacto.set(l), error: () => {} });
    this.cargarVistasGuardadas();
  }

  private cargarVistasGuardadas(): void {
    this.crmApi
      .listarVistasGuardadas('CONTACTO')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.vistasGuardadas.set(l), error: () => {} });
  }

  private cargarEmpresasParaSelector(): void {
    this.crmApi
      .buscarEmpresas({ archivado: false, page: 0, size: 100, sort: 'razonSocial,asc' })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (p) => this.catalogoEmpresas.set(p.content), error: () => {} });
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
