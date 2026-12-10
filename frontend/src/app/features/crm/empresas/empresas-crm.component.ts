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
  CAMPOS_BASE_FILTRO_EMPRESA,
  CAMPOS_ORDEN_EMPRESA,
  CicloVidaCrm,
  DireccionItem,
  DuplicadoCandidato,
  ETAPAS_CICLO_VIDA,
  EmpresaFicha360,
  EmpresaItem,
  EmpresaRequest,
  EtiquetaItem,
  FiltroRequest,
  NotaTimelineRequest,
  PropiedadDefItem,
  TAMANOS_EMPRESA,
  TamanoEmpresa,
  VistaGuardadaItem,
  descargarBlobCsv,
  varianteCicloVida,
} from '../../../core/models/crm.models';
import { CrmApiService } from '../../../core/services/crm-api.service';
import { ActividadTimelineComponent } from '../../../shared/components/actividad-timeline/actividad-timeline.component';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { FilterBarComponent } from '../../../shared/components/filter-bar/filter-bar.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

type TabFichaEmpresa = 'resumen' | 'jerarquia' | 'timeline';

@Component({
  selector: 'app-empresas-crm',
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
    <div class="vista-empresas">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="barra-acciones-top">
        <div>
          <h2 class="subtitulo-seccion">Directorio de Empresas y Jerarquía Matriz / Filial</h2>
          <p class="ayuda-campo">
            Gestione cuentas corporativas, relaciones matriz–sucursal, contactos con rol y ficha 360°.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario" (click)="abrirModalCrear()">
            + Nueva empresa
          </button>
        }
      </div>

      <app-filter-bar
        [entidad]="'EMPRESA'"
        placeholderBusqueda="Razón social, nombre comercial, RUC, correo o teléfono..."
        [camposBase]="camposBase"
        [camposOrden]="camposOrden"
        campoOrdenDefecto="razonSocial"
        [propiedadesPersonalizadas]="propiedadesEmpresa()"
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
        ariaLabel="Listado paginado de empresas CRM"
        [cargando]="cargando()"
        mensajeCarga="Cargando empresas..."
        [error]="errorTabla()"
        [vacio]="empresas().length === 0"
        mensajeVacio="No se encontraron empresas con los filtros seleccionados."
        [pagina]="paginaActual()"
        etiquetaEntidad="empresas"
        (cambioPagina)="irAPagina($event)"
        (cambioTamano)="cambiarTamanoPagina($event)"
        (reintentar)="recargarListado()"
      >
        <table class="tabla-datos">
          <thead>
            <tr>
              <th scope="col">Empresa y RUC</th>
              <th scope="col">Rubro / Tamaño</th>
              <th scope="col">Jerarquía Corporativa</th>
              <th scope="col">Ciclo de vida</th>
              <th scope="col">Etiquetas</th>
              <th scope="col">Última actividad</th>
              <th scope="col">Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (emp of empresas(); track emp.id) {
              <tr>
                <td>
                  <div class="celda-principal">{{ emp.razonSocial }}</div>
                  <div class="celda-sub">
                    @if (emp.ruc) {
                      <code>RUC {{ emp.ruc }}</code>
                    } @else {
                      <span>Sin RUC</span>
                    }
                    @if (emp.nombreComercial) {
                      · {{ emp.nombreComercial }}
                    }
                  </div>
                </td>
                <td>
                  <div>{{ emp.rubro ?? '—' }}</div>
                  <div class="celda-sub">{{ emp.tamano ?? 'Sin clasificar' }}</div>
                </td>
                <td>
                  @if (emp.matrizId && emp.matrizRazonSocial) {
                    <div class="jerarquia-celda">
                      <app-badge-estado texto="Filial / Sucursal" variante="info" />
                      <button
                        type="button"
                        class="enlace-boton"
                        (click)="abrirFicha360(emp.matrizId)"
                      >
                        Matriz: {{ emp.matrizRazonSocial }}
                      </button>
                    </div>
                  } @else {
                    <app-badge-estado texto="Matriz / Principal" variante="neutro" />
                  }
                </td>
                <td>
                  <app-badge-estado
                    [texto]="emp.cicloVida"
                    [variante]="varianteCiclo(emp.cicloVida)"
                  />
                  @if (emp.archivado) {
                    <app-badge-estado texto="Archivada" variante="alerta" />
                  }
                </td>
                <td>
                  <div class="acciones-celda">
                    @for (et of emp.etiquetas; track et.id) {
                      <span class="badge-etiqueta" [style.border-color]="et.color">
                        <span class="punto-et" [style.background-color]="et.color"></span>
                        {{ et.nombre }}
                      </span>
                    } @empty {
                      <span class="celda-sub">—</span>
                    }
                  </div>
                </td>
                <td>
                  {{ emp.ultimaActividadEn ? (emp.ultimaActividadEn | date:'yyyy-MM-dd HH:mm') : '—' }}
                </td>
                <td>
                  <div class="acciones-celda">
                    <button
                      type="button"
                      class="btn btn-primario btn-sm"
                      (click)="abrirFicha360(emp.id)"
                    >
                      Ficha 360°
                    </button>
                    @if (puedeEditar()) {
                      <button
                        type="button"
                        class="btn btn-secundario btn-sm"
                        (click)="abrirModalEditar(emp)"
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

      <!-- Drawer lateral Ficha 360 de Empresa -->
      @if (fichaAbierta()) {
        <div class="drawer-backdrop" (click)="cerrarFicha360()" aria-hidden="true"></div>
        <aside
          class="drawer-360"
          role="dialog"
          aria-modal="true"
          aria-labelledby="titulo-ficha-empresa"
        >
          @if (cargandoFicha()) {
            <div class="drawer-cuerpo">
              <p class="estado-vacio" role="status">Cargando Ficha 360° de la empresa...</p>
            </div>
          } @else if (fichaActual(); as ficha) {
            <header class="drawer-cabecera">
              <div>
                <div class="acciones-celda">
                  <span class="ficha-id">EMPRESA #{{ ficha.empresa.id }}</span>
                  <app-badge-estado
                    [texto]="ficha.empresa.cicloVida"
                    [variante]="varianteCiclo(ficha.empresa.cicloVida)"
                  />
                  @if (ficha.empresa.matrizId) {
                    <app-badge-estado texto="Filial / Sucursal" variante="info" />
                  } @else {
                    <app-badge-estado
                      [texto]="
                        ficha.sucursales.length > 0
                          ? 'Casa Matriz (' + ficha.sucursales.length + ' filiales)'
                          : 'Empresa Independiente'
                      "
                      variante="exito"
                    />
                  }
                </div>
                <h2 id="titulo-ficha-empresa" class="drawer-titulo">
                  {{ ficha.empresa.razonSocial }}
                </h2>
                <p class="celda-sub">
                  {{ ficha.empresa.ruc ? 'RUC ' + ficha.empresa.ruc : 'Sin RUC' }}
                  @if (ficha.empresa.rubro) {
                    · {{ ficha.empresa.rubro }}
                  }
                  @if (ficha.empresa.propietarioNombre) {
                    · Ejecutivo: {{ ficha.empresa.propietarioNombre }}
                  }
                </p>
              </div>
              <div class="acciones-celda">
                @if (puedeEditar()) {
                  <button
                    type="button"
                    class="btn btn-secundario btn-sm"
                    (click)="abrirModalEditar(ficha.empresa)"
                  >
                    Editar
                  </button>
                }
                <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarFicha360()">
                  Cerrar
                </button>
              </div>
            </header>

            <nav class="tabs-ficha" aria-label="Secciones de Ficha 360 de empresa">
              <button
                type="button"
                class="tab-ficha"
                [class.activo]="tabFicha() === 'resumen'"
                (click)="tabFicha.set('resumen')"
              >
                Resumen y Contactos ({{ ficha.contactosVinculados.length }})
              </button>
              <button
                type="button"
                class="tab-ficha"
                [class.activo]="tabFicha() === 'jerarquia'"
                (click)="tabFicha.set('jerarquia')"
              >
                Jerarquía Matriz / Filiales ({{ ficha.sucursales.length }})
              </button>
              <button
                type="button"
                class="tab-ficha"
                [class.activo]="tabFicha() === 'timeline'"
                (click)="tabFicha.set('timeline')"
              >
                Timeline ({{ timelineEventos().length }})
              </button>
            </nav>

            <div class="drawer-cuerpo">
              @if (tabFicha() === 'resumen') {
                <div class="kpis-ficha">
                  <app-kpi-card
                    etiqueta="Compras consolidadas"
                    [valor]="'S/ ' + (ficha.resumenOperativo.totalComprasMonto | number:'1.2-2')"
                    [detalle]="ficha.resumenOperativo.totalComprasCantidad + ' operación(es)'"
                  />
                  <app-kpi-card
                    etiqueta="Oportunidades / Tickets"
                    [valor]="
                      ficha.resumenOperativo.oportunidadesAbiertas +
                      ' op. · ' +
                      ficha.resumenOperativo.ticketsAbiertos +
                      ' tkt'
                    "
                    detalle="Integrado con M3 y M11"
                  />
                </div>

                @if (puedeEditar()) {
                  <div class="caja-accion-rapida">
                    <label for="ficha-emp-ciclo" class="etiqueta-campo">Cambiar ciclo de vida:</label>
                    <div class="fila-inline">
                      <select
                        id="ficha-emp-ciclo"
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
                        (click)="actualizarCicloVidaDesdeFicha(ficha.empresa.id)"
                      >
                        Actualizar etapa
                      </button>
                    </div>
                  </div>
                }

                <section class="bloque-ficha">
                  <h3 class="subtitulo-ficha">Datos Corporativos y Direcciones</h3>
                  <dl class="grilla-datos">
                    <div>
                      <dt>Nombre comercial</dt>
                      <dd>{{ ficha.empresa.nombreComercial ?? '—' }}</dd>
                    </div>
                    <div>
                      <dt>Tamaño</dt>
                      <dd>{{ ficha.empresa.tamano ?? '—' }}</dd>
                    </div>
                    <div>
                      <dt>Correo</dt>
                      <dd>{{ ficha.empresa.email ?? '—' }}</dd>
                    </div>
                    <div>
                      <dt>Teléfono / Web</dt>
                      <dd>{{ ficha.empresa.telefono ?? '—' }} · {{ ficha.empresa.sitioWeb ?? '—' }}</dd>
                    </div>
                  </dl>

                  @if (ficha.empresa.direcciones.length > 0) {
                    <ul class="lista-simple">
                      @for (d of ficha.empresa.direcciones; track $index) {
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

                  @if (entradasPropiedades(ficha.empresa.propiedadesPersonalizadas).length > 0) {
                    <div class="props-ficha">
                      <span class="etiqueta-campo">Propiedades personalizadas:</span>
                      <div class="acciones-celda">
                        @for (
                          par of entradasPropiedades(ficha.empresa.propiedadesPersonalizadas);
                          track par.codigo
                        ) {
                          <span class="chip-prop">{{ par.codigo }}: <strong>{{ par.valor }}</strong></span>
                        }
                      </div>
                    </div>
                  }
                </section>

                <section class="bloque-ficha">
                  <h3 class="subtitulo-ficha">
                    Contactos Vinculados ({{ ficha.contactosVinculados.length }})
                  </h3>
                  @if (ficha.contactosVinculados.length === 0) {
                    <p class="ayuda-campo">No hay contactos asociados a esta empresa.</p>
                  } @else {
                    <ul class="lista-tarjetas">
                      @for (cv of ficha.contactosVinculados; track cv.contactoId) {
                        <li class="tarjeta-vinculo">
                          <div>
                            <strong>{{ cv.nombreCompleto }}</strong>
                            <div class="celda-sub">
                              Rol: <strong>{{ cv.rol }}</strong>
                              @if (cv.emailPrincipal) {
                                · {{ cv.emailPrincipal }}
                              }
                            </div>
                          </div>
                          <a
                            class="btn btn-secundario btn-sm"
                            [routerLink]="['/contactos']"
                            [queryParams]="{ fichaId: cv.contactoId }"
                          >
                            Ver contacto
                          </a>
                        </li>
                      }
                    </ul>
                  }
                </section>

                <!-- Fusion y Archivado -->
                <section class="bloque-ficha">
                  <h3 class="subtitulo-ficha">Gobierno de Datos (Fusión y Archivo)</h3>
                  @if (puedeEditar()) {
                    <div class="fila-inline">
                      <input
                        type="number"
                        min="1"
                        class="control-input"
                        placeholder="ID empresa duplicada a absorber"
                        aria-label="ID de empresa secundaria para fusionar"
                        [ngModel]="idSecundariaFusion()"
                        (ngModelChange)="idSecundariaFusion.set($event)"
                      />
                      <button
                        type="button"
                        class="btn btn-secundario btn-sm"
                        [disabled]="!idSecundariaFusion()"
                        (click)="fusionarEnActual(ficha.empresa.id)"
                      >
                        Fusionar en esta empresa
                      </button>
                    </div>
                  }
                  @if (puedeEliminar()) {
                    <div class="acciones-celda">
                      @if (!ficha.empresa.archivado) {
                        <button
                          type="button"
                          class="btn btn-peligro btn-sm"
                          (click)="cambiarArchivado(ficha.empresa.id, true)"
                        >
                          Archivar empresa
                        </button>
                      } @else {
                        <button
                          type="button"
                          class="btn btn-primario btn-sm"
                          (click)="cambiarArchivado(ficha.empresa.id, false)"
                        >
                          Restaurar empresa
                        </button>
                      }
                    </div>
                  }
                </section>
              }

              @if (tabFicha() === 'jerarquia') {
                <section class="bloque-ficha">
                  <div class="cabecera-jerarquia">
                    <h3 class="subtitulo-ficha">Árbol Corporativo Matriz / Filiales</h3>
                    @if (puedeCrear() && !ficha.empresa.archivado) {
                      <button
                        type="button"
                        class="btn btn-primario btn-sm"
                        (click)="abrirModalCrearFilial(ficha.empresa)"
                      >
                        + Registrar filial de esta matriz
                      </button>
                    }
                  </div>

                  @if (ficha.empresa.matrizId && ficha.empresa.matrizRazonSocial) {
                    <div class="nodo-jerarquia nodo-matriz">
                      <div>
                        <span class="etiqueta-nodo">EMPRESA MATRIZ SUPERIOR</span>
                        <strong>{{ ficha.empresa.matrizRazonSocial }}</strong>
                      </div>
                      <button
                        type="button"
                        class="btn btn-secundario btn-sm"
                        (click)="abrirFicha360(ficha.empresa.matrizId)"
                      >
                        Ir a matriz
                      </button>
                    </div>
                  }

                  <div class="nodo-jerarquia nodo-actual">
                    <div>
                      <span class="etiqueta-nodo">CUENTA ACTUAL</span>
                      <strong>{{ ficha.empresa.razonSocial }}</strong>
                      <div class="celda-sub">{{ ficha.empresa.ruc ? 'RUC ' + ficha.empresa.ruc : 'Sin RUC' }}</div>
                    </div>
                    <app-badge-estado
                      [texto]="ficha.empresa.cicloVida"
                      [variante]="varianteCiclo(ficha.empresa.cicloVida)"
                    />
                  </div>

                  @if (ficha.sucursales.length === 0) {
                    <p class="ayuda-campo">
                      Esta empresa no registra filiales ni sucursales dependientes activas.
                    </p>
                  } @else {
                    <ul class="lista-filiales">
                      @for (filial of ficha.sucursales; track filial.id) {
                        <li class="nodo-jerarquia nodo-filial">
                          <div>
                            <span class="etiqueta-nodo">FILIAL / SUCURSAL #{{ filial.id }}</span>
                            <strong>{{ filial.razonSocial }}</strong>
                            <div class="celda-sub">
                              {{ filial.ruc ? 'RUC ' + filial.ruc : 'Sin RUC' }}
                              @if (filial.tamano) {
                                · {{ filial.tamano }}
                              }
                            </div>
                          </div>
                          <div class="acciones-celda">
                            <app-badge-estado
                              [texto]="filial.cicloVida"
                              [variante]="varianteCiclo(filial.cicloVida)"
                            />
                            <button
                              type="button"
                              class="btn btn-secundario btn-sm"
                              (click)="abrirFicha360(filial.id)"
                            >
                              Abrir filial
                            </button>
                          </div>
                        </li>
                      }
                    </ul>
                  }
                </section>
              }

              @if (tabFicha() === 'timeline') {
                <app-actividad-timeline
                  [actividades]="timelineEventos()"
                  [cargando]="cargandoTimeline()"
                  [guardandoNota]="guardandoNota()"
                  [puedeAgregarNota]="puedeEditar()"
                  [hayMasPaginas]="timelineHayMas()"
                  (registrarNota)="agregarNotaFicha($event)"
                  (cargarMas)="cargarMasTimeline()"
                />
              }
            </div>
          }
        </aside>
      }

      <!-- Modal Crear / Editar Empresa -->
      <dialog #dialogoEmpresa class="modal-nativo modal-ancho" aria-labelledby="titulo-modal-empresa">
        <div class="modal-cabecera">
          <h2 id="titulo-modal-empresa" class="modal-titulo">
            {{ empresaEnEdicion() ? 'Editar empresa' : 'Registrar nueva empresa' }}
          </h2>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalEmpresa()">
            Cerrar
          </button>
        </div>

        <form [formGroup]="empresaForm" (ngSubmit)="guardarEmpresa()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }

            @if (duplicadosDetectados().length > 0) {
              <div class="alerta-banner alerta-info" role="status">
                <strong>Posibles empresas duplicadas detectadas:</strong>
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
                <label for="emp-razon">Razón social *</label>
                <input
                  id="emp-razon"
                  type="text"
                  class="control-input"
                  formControlName="razonSocial"
                  maxlength="200"
                  required
                />
              </div>

              <div class="campo-form">
                <label for="emp-comercial">Nombre comercial</label>
                <input
                  id="emp-comercial"
                  type="text"
                  class="control-input"
                  formControlName="nombreComercial"
                  maxlength="150"
                />
              </div>

              <div class="campo-form">
                <label for="emp-ruc">RUC / Identificador fiscal (8–20 car.)</label>
                <div class="fila-inline">
                  <input
                    id="emp-ruc"
                    type="text"
                    class="control-input"
                    formControlName="ruc"
                    maxlength="20"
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
                <label for="emp-rubro">Rubro / Industria</label>
                <input
                  id="emp-rubro"
                  type="text"
                  class="control-input"
                  formControlName="rubro"
                  maxlength="80"
                />
              </div>

              <div class="campo-form">
                <label for="emp-tamano">Tamaño</label>
                <select id="emp-tamano" class="control-input" formControlName="tamano">
                  <option value="">Sin especificar</option>
                  @for (t of tamanos; track t) {
                    <option [value]="t">{{ t }}</option>
                  }
                </select>
              </div>

              <div class="campo-form">
                <label for="emp-ciclo">Ciclo de vida</label>
                <select id="emp-ciclo" class="control-input" formControlName="cicloVida">
                  @for (c of etapasCiclo; track c) {
                    <option [value]="c">{{ c }}</option>
                  }
                </select>
              </div>

              <div class="campo-form">
                <label for="emp-matriz">Empresa matriz (jerarquía matriz/filial)</label>
                <select id="emp-matriz" class="control-input" formControlName="matrizId">
                  <option value="">Ninguna (es empresa matriz / principal)</option>
                  @for (cand of candidatasMatriz(); track cand.id) {
                    <option [value]="cand.id">
                      {{ cand.razonSocial }} {{ cand.ruc ? '(RUC ' + cand.ruc + ')' : '' }}
                    </option>
                  }
                </select>
              </div>

              <div class="campo-form">
                <label for="emp-email">Correo corporativo</label>
                <input
                  id="emp-email"
                  type="email"
                  class="control-input"
                  formControlName="email"
                  maxlength="150"
                />
              </div>

              <div class="campo-form">
                <label for="emp-tel">Teléfono</label>
                <input
                  id="emp-tel"
                  type="tel"
                  class="control-input"
                  formControlName="telefono"
                  maxlength="30"
                />
              </div>

              <div class="campo-form">
                <label for="emp-web">Sitio web</label>
                <input
                  id="emp-web"
                  type="url"
                  class="control-input"
                  formControlName="sitioWeb"
                  maxlength="255"
                  placeholder="https://..."
                />
              </div>
            </div>

            <div class="campo-form">
              <label for="emp-notas">Notas comerciales</label>
              <textarea
                id="emp-notas"
                rows="2"
                class="control-input"
                formControlName="notas"
                maxlength="2000"
              ></textarea>
            </div>

            <!-- Direcciones fisicas -->
            <fieldset class="grupo-subform" formArrayName="direcciones">
              <legend class="etiqueta-campo">
                Direcciones físicas
                <button
                  type="button"
                  class="btn btn-secundario btn-sm"
                  (click)="agregarDireccion()"
                >
                  + Dirección
                </button>
              </legend>
              @for (ctrl of direccionesArray.controls; track $index; let i = $index) {
                <div [formGroupName]="i" class="fila-subform">
                  <input
                    type="text"
                    class="control-input"
                    formControlName="tipo"
                    placeholder="FISCAL / SUCURSAL"
                    aria-label="Tipo de dirección"
                  />
                  <input
                    type="text"
                    class="control-input"
                    formControlName="linea"
                    placeholder="Dirección completa *"
                    aria-label="Línea de dirección"
                  />
                  <input
                    type="text"
                    class="control-input"
                    formControlName="ciudad"
                    placeholder="Ciudad"
                    aria-label="Ciudad"
                  />
                  <input
                    type="text"
                    class="control-input"
                    formControlName="pais"
                    placeholder="País"
                    aria-label="País"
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

            <!-- Propiedades personalizadas dinamicas -->
            @if (propiedadesEmpresa().length > 0) {
              <fieldset class="grupo-subform">
                <legend class="etiqueta-campo">Propiedades personalizadas de Empresa</legend>
                <div class="grilla-form">
                  @for (prop of propiedadesEmpresa(); track prop.id) {
                    <div class="campo-form">
                      <label [attr.for]="'emp-prop-' + prop.codigo">
                        {{ prop.etiqueta }} {{ prop.obligatorio ? '*' : '' }}
                      </label>
                      @if (prop.tipoDato === 'BOOLEANO') {
                        <select
                          [id]="'emp-prop-' + prop.codigo"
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
                          [id]="'emp-prop-' + prop.codigo"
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
                          [id]="'emp-prop-' + prop.codigo"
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
            <button type="button" class="btn btn-secundario" (click)="cerrarModalEmpresa()">
              Cancelar
            </button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar empresa' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-empresas {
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

    .jerarquia-celda {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 2px;
    }

    .enlace-boton {
      padding: 0;
      border: 0;
      background: transparent;
      color: var(--color-primario);
      font-size: var(--fs-xs);
      font-weight: 600;
      cursor: pointer;
      text-decoration: underline;
    }

    .badge-etiqueta {
      display: inline-flex;
      align-items: safe center;
      gap: 4px;
      padding: 0.1rem 0.5rem;
      border-radius: var(--radio-pill);
      border: 1px solid var(--color-borde-fuerte);
      background-color: var(--color-superficie);
      font-size: var(--fs-xs);
      font-weight: 600;
    }

    .punto-et {
      inline-size: 0.45rem;
      block-size: 0.45rem;
      border-radius: 50%;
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

    .bloque-ficha {
      padding-block-top: var(--esp-2);
      border-block-start: 1px solid var(--color-borde);
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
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

    .lista-tarjetas,
    .lista-filiales {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .lista-filiales {
      padding-inline-start: var(--esp-4);
      border-inline-start: 3px solid var(--color-primario);
    }

    .tarjeta-vinculo,
    .nodo-jerarquia {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .nodo-matriz {
      border-color: var(--color-info);
      background-color: var(--color-info-suave);
    }

    .nodo-actual {
      border-color: var(--color-primario);
      background-color: var(--color-primario-suave);
    }

    .etiqueta-nodo {
      display: block;
      font-size: 0.68rem;
      font-weight: 700;
      letter-spacing: 0.05em;
      color: var(--color-texto-2);
    }

    .cabecera-jerarquia {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    dialog.modal-ancho {
      inline-size: min(860px, calc(100vw - 2rem));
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

    .fila-subform {
      display: grid;
      grid-template-columns: 130px 2fr 1fr 1fr auto;
      gap: var(--esp-2);
      align-items: center;
    }

    @media (max-width: 720px) {
      .fila-subform {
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
export class EmpresasCrmComponent implements OnInit {
  private readonly crmApi = inject(CrmApiService);
  private readonly authService = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly dialogoEmpresaRef = viewChild<ElementRef<HTMLDialogElement>>('dialogoEmpresa');

  readonly camposBase = CAMPOS_BASE_FILTRO_EMPRESA;
  readonly camposOrden = CAMPOS_ORDEN_EMPRESA;
  readonly etapasCiclo = ETAPAS_CICLO_VIDA;
  readonly tamanos = TAMANOS_EMPRESA;
  readonly varianteCiclo = varianteCicloVida;

  readonly usuarioActualId = computed(() => this.authService.usuarioActual()?.id ?? null);
  readonly esAdmin = computed(() => this.authService.tieneRol('ADMIN'));
  readonly puedeCrear = computed(() => this.authService.tienePermiso('CRM:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('CRM:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('CRM:ELIMINAR'));
  readonly puedeExportar = computed(() => this.authService.tienePermiso('CRM:EXPORTAR'));

  readonly cargando = signal<boolean>(true);
  readonly guardando = signal<boolean>(false);
  readonly errorTabla = signal<string>('');
  readonly mensajeExito = signal<string>('');
  readonly mensajeError = signal<string>('');
  readonly errorModal = signal<string>('');

  readonly tamanoPagina = signal<number>(20);
  readonly ultimoFiltro = signal<FiltroRequest>({
    archivado: false,
    page: 0,
    size: 20,
    sort: 'razonSocial,asc',
  });
  readonly paginaActual = signal<PageResponse<EmpresaItem> | null>(null);
  readonly empresas = computed(() => this.paginaActual()?.content ?? []);

  readonly etiquetasDisponibles = signal<readonly EtiquetaItem[]>([]);
  readonly propiedadesEmpresa = signal<readonly PropiedadDefItem[]>([]);
  readonly vistasGuardadas = signal<readonly VistaGuardadaItem[]>([]);
  readonly catalogoEmpresasMatriz = signal<readonly EmpresaItem[]>([]);

  readonly empresaEnEdicion = signal<EmpresaItem | null>(null);
  readonly etiquetasFormIds = signal<readonly number[]>([]);
  readonly valoresPropiedadesForm = signal<Record<string, string>>({});
  readonly duplicadosDetectados = signal<readonly DuplicadoCandidato[]>([]);

  readonly candidatasMatriz = computed(() => {
    const idEdicion = this.empresaEnEdicion()?.id ?? null;
    return this.catalogoEmpresasMatriz().filter((e) => e.id !== idEdicion && !e.archivado);
  });

  // Estado Ficha 360 lateral
  readonly fichaAbierta = signal<boolean>(false);
  readonly cargandoFicha = signal<boolean>(false);
  readonly fichaActual = signal<EmpresaFicha360 | null>(null);
  readonly tabFicha = signal<TabFichaEmpresa>('resumen');
  readonly nuevoCicloFicha = signal<CicloVidaCrm>('LEAD');
  readonly idSecundariaFusion = signal<string>('');

  readonly timelineEventos = signal<readonly ActividadTimelineItem[]>([]);
  readonly cargandoTimeline = signal<boolean>(false);
  readonly guardandoNota = signal<boolean>(false);
  readonly timelinePagina = signal<number>(0);
  readonly timelineHayMas = signal<boolean>(false);

  readonly empresaForm = this.fb.group({
    razonSocial: ['', [Validators.required, Validators.maxLength(200)]],
    nombreComercial: [''],
    ruc: [''],
    rubro: [''],
    tamano: [''],
    sitioWeb: [''],
    telefono: [''],
    email: [''],
    matrizId: [''],
    cicloVida: ['LEAD' as CicloVidaCrm],
    notas: [''],
    direcciones: this.fb.array<FormGroup>([]),
  });

  get direccionesArray(): FormArray<FormGroup> {
    return this.empresaForm.controls.direcciones;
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
      .buscarEmpresas(filtro)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pagina) => {
          this.paginaActual.set(pagina);
          this.cargando.set(false);
        },
        error: (err: unknown) => {
          this.cargando.set(false);
          this.errorTabla.set(extraerMensajeError(err, 'No se pudo cargar el listado de empresas.'));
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

  exportarCsv(filtro: FiltroRequest): void {
    this.crmApi
      .exportarEmpresasCsv(filtro)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (blob) => {
          descargarBlobCsv(blob, 'empresas.csv');
          this.mensajeExito.set('Exportación CSV de empresas generada correctamente.');
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo exportar el CSV de empresas.'));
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
        entidad: 'EMPRESA',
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

  abrirModalCrear(matrizPreseleccionadaId?: number): void {
    this.empresaEnEdicion.set(null);
    this.errorModal.set('');
    this.duplicadosDetectados.set([]);
    this.etiquetasFormIds.set([]);
    this.valoresPropiedadesForm.set({});
    this.direccionesArray.clear();

    this.empresaForm.reset({
      razonSocial: '',
      nombreComercial: '',
      ruc: '',
      rubro: '',
      tamano: '',
      sitioWeb: '',
      telefono: '',
      email: '',
      matrizId: matrizPreseleccionadaId ? String(matrizPreseleccionadaId) : '',
      cicloVida: 'LEAD',
      notas: '',
    });
    this.cargarCatalogoMatrices();
    this.mostrarDialogo(this.dialogoEmpresaRef()?.nativeElement);
  }

  abrirModalCrearFilial(matriz: EmpresaItem): void {
    this.abrirModalCrear(matriz.id);
  }

  abrirModalEditar(emp: EmpresaItem): void {
    this.empresaEnEdicion.set(emp);
    this.errorModal.set('');
    this.duplicadosDetectados.set([]);
    this.etiquetasFormIds.set(emp.etiquetas.map((e) => e.id));
    this.valoresPropiedadesForm.set({ ...emp.propiedadesPersonalizadas });

    this.direccionesArray.clear();
    for (const d of emp.direcciones) {
      this.agregarDireccion(d);
    }

    this.empresaForm.reset({
      razonSocial: emp.razonSocial,
      nombreComercial: emp.nombreComercial ?? '',
      ruc: emp.ruc ?? '',
      rubro: emp.rubro ?? '',
      tamano: emp.tamano ?? '',
      sitioWeb: emp.sitioWeb ?? '',
      telefono: emp.telefono ?? '',
      email: emp.email ?? '',
      matrizId: emp.matrizId ? String(emp.matrizId) : '',
      cicloVida: emp.cicloVida,
      notas: emp.notas ?? '',
    });
    this.cargarCatalogoMatrices();
    this.mostrarDialogo(this.dialogoEmpresaRef()?.nativeElement);
  }

  cerrarModalEmpresa(): void {
    this.ocultarDialogo(this.dialogoEmpresaRef()?.nativeElement);
  }

  agregarDireccion(inicial?: DireccionItem): void {
    this.direccionesArray.push(
      this.fb.group({
        tipo: [inicial?.tipo ?? 'FISCAL'],
        linea: [inicial?.linea ?? '', Validators.required],
        ciudad: [inicial?.ciudad ?? ''],
        pais: [inicial?.pais ?? 'Peru'],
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
    const raw = this.empresaForm.getRawValue();
    if (!raw.ruc.trim() && !raw.razonSocial.trim()) {
      return;
    }
    this.crmApi
      .detectarEmpresasDuplicadas({
        ruc: raw.ruc,
        razonSocial: raw.razonSocial,
        excluirId: this.empresaEnEdicion()?.id ?? null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.duplicadosDetectados.set(lista),
        error: () => this.duplicadosDetectados.set([]),
      });
  }

  guardarEmpresa(): void {
    const raw = this.empresaForm.getRawValue();
    if (!raw.razonSocial.trim()) {
      this.errorModal.set('La razón social es obligatoria.');
      return;
    }
    const rucLimpio = raw.ruc.trim() ? raw.ruc.trim() : null;
    if (rucLimpio && (rucLimpio.length < 8 || rucLimpio.length > 20)) {
      this.errorModal.set('El RUC o identificador fiscal debe tener entre 8 y 20 caracteres.');
      return;
    }

    const direcciones: DireccionItem[] = this.direccionesArray.controls
      .map((g, idx) => {
        const v = g.getRawValue() as {
          tipo: string;
          linea: string;
          ciudad: string;
          pais: string;
          principal: boolean;
        };
        return {
          tipo: v.tipo.trim() || 'PRINCIPAL',
          linea: v.linea.trim(),
          ciudad: v.ciudad.trim() || null,
          region: null,
          pais: v.pais.trim() || 'Peru',
          codigoPostal: null,
          principal: idx === 0 ? true : Boolean(v.principal),
        };
      })
      .filter((d) => d.linea.length > 0);

    const propsLimpias: Record<string, string> = {};
    for (const [k, v] of Object.entries(this.valoresPropiedadesForm())) {
      if (v.trim()) {
        propsLimpias[k] = v.trim();
      }
    }

    const payload: EmpresaRequest = {
      razonSocial: raw.razonSocial.trim(),
      nombreComercial: raw.nombreComercial.trim() || null,
      ruc: rucLimpio,
      rubro: raw.rubro.trim() || null,
      tamano: raw.tamano ? (raw.tamano as TamanoEmpresa) : null,
      sitioWeb: raw.sitioWeb.trim() || null,
      telefono: raw.telefono.trim() || null,
      email: raw.email.trim() || null,
      matrizId: raw.matrizId ? Number(raw.matrizId) : null,
      propietarioId: this.empresaEnEdicion()?.propietarioId ?? null,
      cicloVida: raw.cicloVida,
      notas: raw.notas.trim() || null,
      direcciones,
      etiquetaIds: this.etiquetasFormIds(),
      propiedadesPersonalizadas: propsLimpias,
    };

    const edicion = this.empresaEnEdicion();
    this.guardando.set(true);
    this.errorModal.set('');

    const obs$ = edicion
      ? this.crmApi.actualizarEmpresa(edicion.id, payload)
      : this.crmApi.crearEmpresa(payload);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (guardada) => {
        this.guardando.set(false);
        this.cerrarModalEmpresa();
        this.mensajeExito.set(`Empresa '${guardada.razonSocial}' guardada correctamente.`);
        this.recargarListado();
        this.cargarCatalogoMatrices();
        if (this.fichaAbierta() && this.fichaActual()?.empresa.id === guardada.id) {
          this.abrirFicha360(guardada.id);
        } else if (this.fichaAbierta() && guardada.matrizId === this.fichaActual()?.empresa.id) {
          this.abrirFicha360(guardada.matrizId);
        }
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la empresa.'));
      },
    });
  }

  abrirFicha360(id: number): void {
    this.fichaAbierta.set(true);
    this.cargandoFicha.set(true);
    this.idSecundariaFusion.set('');

    this.crmApi
      .obtenerFicha360Empresa(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (ficha) => {
          this.fichaActual.set(ficha);
          this.nuevoCicloFicha.set(ficha.empresa.cicloVida);
          this.timelineEventos.set(ficha.lineaTiempoReciente);
          this.timelinePagina.set(0);
          this.timelineHayMas.set(ficha.lineaTiempoReciente.length >= 20);
          this.cargandoFicha.set(false);
        },
        error: (err: unknown) => {
          this.cargandoFicha.set(false);
          this.fichaAbierta.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo cargar la Ficha 360° de la empresa.')
          );
        },
      });
  }

  cerrarFicha360(): void {
    this.fichaAbierta.set(false);
    this.fichaActual.set(null);
  }

  actualizarCicloVidaDesdeFicha(id: number): void {
    this.crmApi
      .cambiarCicloVidaEmpresa(id, { cicloVida: this.nuevoCicloFicha() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set('Etapa de ciclo de vida actualizada.');
          this.abrirFicha360(id);
          this.recargarListado();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo cambiar el ciclo de vida.'));
        },
      });
  }

  cambiarArchivado(id: number, archivar: boolean): void {
    const obs$ = archivar
      ? this.crmApi.archivarEmpresa(id)
      : this.crmApi.restaurarEmpresa(id);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.mensajeExito.set(archivar ? 'Empresa archivada.' : 'Empresa restaurada.');
        this.abrirFicha360(id);
        this.recargarListado();
      },
      error: (err: unknown) => {
        this.mensajeError.set(extraerMensajeError(err, 'No se pudo cambiar el estado de archivo.'));
      },
    });
  }

  fusionarEnActual(maestraId: number): void {
    const secId = Number(this.idSecundariaFusion());
    if (Number.isNaN(secId) || secId <= 0) {
      return;
    }
    this.crmApi
      .fusionarEmpresa(maestraId, {
        secundarioId: secId,
        motivo: 'Fusión ejecutada desde Ficha 360°',
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(
            `Empresa #${secId} fusionada exitosamente dentro de #${maestraId}.`
          );
          this.idSecundariaFusion.set('');
          this.abrirFicha360(maestraId);
          this.recargarListado();
        },
        error: (err: unknown) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo ejecutar la fusión.'));
        },
      });
  }

  agregarNotaFicha(nota: NotaTimelineRequest): void {
    const empresaId = this.fichaActual()?.empresa.id;
    if (!empresaId) {
      return;
    }
    this.guardandoNota.set(true);
    this.crmApi
      .agregarNotaEmpresa(empresaId, nota)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardandoNota.set(false);
          this.cargarTimelineEmpresa(empresaId, 0, false);
        },
        error: (err: unknown) => {
          this.guardandoNota.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo registrar la nota.'));
        },
      });
  }

  cargarMasTimeline(): void {
    const empresaId = this.fichaActual()?.empresa.id;
    if (!empresaId) {
      return;
    }
    this.cargarTimelineEmpresa(empresaId, this.timelinePagina() + 1, true);
  }

  entradasPropiedades(
    mapa: Readonly<Record<string, string>>
  ): readonly { readonly codigo: string; readonly valor: string }[] {
    return Object.entries(mapa ?? {}).map(([codigo, valor]) => ({ codigo, valor }));
  }

  private cargarTimelineEmpresa(id: number, page: number, anexar: boolean): void {
    this.cargandoTimeline.set(true);
    this.crmApi
      .listarLineaTiempoEmpresa(id, page, 20)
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
      .listarPropiedades('EMPRESA', true)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.propiedadesEmpresa.set(l), error: () => {} });
    this.cargarVistasGuardadas();
    this.cargarCatalogoMatrices();
  }

  private cargarVistasGuardadas(): void {
    this.crmApi
      .listarVistasGuardadas('EMPRESA')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (l) => this.vistasGuardadas.set(l), error: () => {} });
  }

  private cargarCatalogoMatrices(): void {
    this.crmApi
      .buscarEmpresas({ archivado: false, page: 0, size: 100, sort: 'razonSocial,asc' })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (p) => this.catalogoEmpresasMatriz.set(p.content), error: () => {} });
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
