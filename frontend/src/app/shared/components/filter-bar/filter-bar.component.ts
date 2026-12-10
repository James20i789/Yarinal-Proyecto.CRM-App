import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, FormsModule } from '@angular/forms';
import {
  CondicionFiltroDto,
  DefinicionCampoFiltrable,
  ETIQUETAS_OPERADOR_FILTRO,
  ETAPAS_CICLO_VIDA,
  EntidadPersonalizable,
  EtiquetaItem,
  FiltroRequest,
  GrupoCondicionDto,
  OPERADORES_POR_TIPO_CAMPO,
  OpcionOrdenamiento,
  OperadorFiltro,
  OperadorLogicoFiltro,
  PropiedadDefItem,
  SEGMENTOS_RFM,
  SegmentoRfm,
  TAMANOS_EMPRESA,
  TamanoEmpresa,
  CicloVidaCrm,
  VistaGuardadaItem,
  mapearPropiedadACampoFiltrable,
} from '../../../core/models/crm.models';
import { BadgeEstadoComponent } from '../badge-estado/badge-estado.component';

interface FilaCondicionEditable {
  id: number;
  campo: string;
  operador: OperadorFiltro;
  valor: string;
  valorHasta: string;
  valoresTexto: string;
}

interface SubgrupoEditable {
  id: number;
  operadorLogico: OperadorLogicoFiltro;
  condiciones: FilaCondicionEditable[];
}

@Component({
  selector: 'app-filter-bar',
  imports: [ReactiveFormsModule, FormsModule, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="motor-filtros panel-superficie" [attr.aria-label]="'Motor de filtros de ' + entidad()">
      <!-- Barra superior: Vistas guardadas e indicadores de nivel activo -->
      @if (mostrarAccionesVista()) {
        <div class="filtros-cabecera">
          <div class="vistas-selector">
            <span class="etiqueta-vistas">Vistas:</span>
            <button
              type="button"
              class="chip-vista"
              [class.chip-activo]="vistaActivaId() === null"
              (click)="restablecerTodo()"
            >
              Todos activos
            </button>
            @for (vista of vistasGuardadas(); track vista.id) {
              <div class="chip-vista-grupo">
                <button
                  type="button"
                  class="chip-vista"
                  [class.chip-activo]="vistaActivaId() === vista.id"
                  (click)="seleccionarVistaGuardada(vista)"
                >
                  {{ vista.nombre }}
                  @if (vista.compartida) {
                    <span class="marca-compartida" title="Vista compartida">· Global</span>
                  }
                </button>
                @if (puedeEliminarVista(vista)) {
                  <button
                    type="button"
                    class="chip-cerrar"
                    [attr.aria-label]="'Eliminar vista ' + vista.nombre"
                    title="Eliminar vista guardada"
                    (click)="solicitarEliminarVista(vista.id)"
                  >
                    ×
                  </button>
                }
              </div>
            }
          </div>

          <div class="acciones-cabecera">
            @if (conteoFiltrosActivos() > 0) {
              <app-badge-estado
                [texto]="conteoFiltrosActivos() + ' filtro(s) activo(s)'"
                variante="info"
              />
            }
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              (click)="mostrarGuardarVista.set(!mostrarGuardarVista())"
            >
              Guardar vista
            </button>
            @if (puedeExportar()) {
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                (click)="emitirExportacionCsv()"
              >
                Exportar CSV
              </button>
            }
          </div>
        </div>
      }

      @if (mostrarGuardarVista() && mostrarAccionesVista()) {
        <div class="guardar-vista-barra">
          <div class="campo-form campo-crece">
            <label [attr.for]="'nombre-vista-' + entidad()">Nombre de la vista guardada</label>
            <input
              [id]="'nombre-vista-' + entidad()"
              type="text"
              class="control-input"
              maxlength="80"
              placeholder="Ej. Clientes VIP Lima sin actividad"
              [ngModel]="nombreNuevaVista()"
              (ngModelChange)="nombreNuevaVista.set($event)"
            />
          </div>
          <label class="check-linea">
            <input
              type="checkbox"
              [ngModel]="compartirNuevaVista()"
              (ngModelChange)="compartirNuevaVista.set($event)"
            />
            <span>Compartir con todo el equipo</span>
          </label>
          <div class="acciones-celda">
            <button
              type="button"
              class="btn btn-primario btn-sm"
              [disabled]="!nombreNuevaVista().trim()"
              (click)="confirmarGuardarVista()"
            >
              Confirmar vista
            </button>
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              (click)="mostrarGuardarVista.set(false)"
            >
              Cancelar
            </button>
          </div>
        </div>
      }

      <!-- NIVEL 1: Busqueda simple, ciclo de vida y orden por columna -->
      <form [formGroup]="nivel1Y2Form" (ngSubmit)="emitirBusqueda()" class="nivel1-barra">
        <div class="campo-form campo-busqueda">
          <label [attr.for]="'f-q-' + entidad()">Búsqueda rápida (Nivel 1)</label>
          <input
            [id]="'f-q-' + entidad()"
            type="search"
            class="control-input"
            formControlName="q"
            [placeholder]="placeholderBusqueda()"
          />
        </div>

        <div class="campo-form">
          <label [attr.for]="'f-ciclo-' + entidad()">Ciclo de vida</label>
          <select [id]="'f-ciclo-' + entidad()" class="control-input" formControlName="cicloVida">
            <option value="">Todas las etapas</option>
            @for (etapa of etapasCicloVida; track etapa) {
              <option [value]="etapa">{{ etapa }}</option>
            }
          </select>
        </div>

        <div class="campo-form">
          <label [attr.for]="'f-sort-' + entidad()">Ordenar por</label>
          <div class="fila-orden">
            <select [id]="'f-sort-' + entidad()" class="control-input" formControlName="sortCampo">
              @for (op of camposOrden(); track op.campo) {
                <option [value]="op.campo">{{ op.etiqueta }}</option>
              }
            </select>
            <select
              [attr.aria-label]="'Dirección de orden en ' + entidad()"
              class="control-input select-dir"
              formControlName="sortDir"
            >
              <option value="asc">ASC ↑</option>
              <option value="desc">DESC ↓</option>
            </select>
          </div>
        </div>

        <div class="acciones-nivel1">
          <button type="submit" class="btn btn-primario">Aplicar filtros</button>
          <button
            type="button"
            class="btn btn-secundario"
            [attr.aria-expanded]="nivel2Abierto()"
            (click)="nivel2Abierto.set(!nivel2Abierto())"
          >
            {{ nivel2Abierto() ? 'Ocultar Nivel 2' : 'Filtros Nivel 2' }}
          </button>
          <button
            type="button"
            class="btn btn-secundario"
            [attr.aria-expanded]="nivel3Abierto()"
            (click)="nivel3Abierto.set(!nivel3Abierto())"
          >
            {{ nivel3Abierto() ? 'Ocultar Nivel 3' : 'Avanzado Nivel 3' }}
          </button>
          <button type="button" class="btn btn-secundario" (click)="restablecerTodo()">
            Limpiar
          </button>
        </div>

        <!-- NIVEL 2: Filtros combinados -->
        @if (nivel2Abierto()) {
          <div class="nivel2-panel">
            <div class="nivel-encabezado">
              <h3 class="nivel-titulo">Nivel 2 · Filtros combinados</h3>
              <span class="ayuda-campo">
                Rangos de fecha y monto, segmentación, etiquetas multiselección, recencia y estado de archivo.
              </span>
            </div>

            <div class="grilla-form">
              <div class="campo-form">
                <label [attr.for]="'f-desde-' + entidad()">Creado desde (UTC)</label>
                <input
                  [id]="'f-desde-' + entidad()"
                  type="date"
                  class="control-input"
                  formControlName="creadoDesde"
                />
              </div>

              <div class="campo-form">
                <label [attr.for]="'f-hasta-' + entidad()">Creado hasta (UTC)</label>
                <input
                  [id]="'f-hasta-' + entidad()"
                  type="date"
                  class="control-input"
                  formControlName="creadoHasta"
                />
              </div>

              @if (entidad() === 'CONTACTO') {
                <div class="campo-form">
                  <label [attr.for]="'f-rfm-' + entidad()">Segmento RFM</label>
                  <select
                    [id]="'f-rfm-' + entidad()"
                    class="control-input"
                    formControlName="segmentoRfm"
                  >
                    <option value="">Todos los segmentos</option>
                    @for (seg of segmentosRfm; track seg) {
                      <option [value]="seg">{{ seg }}</option>
                    }
                  </select>
                </div>

                <div class="campo-form">
                  <label [attr.for]="'f-mmin-' + entidad()">Compras mín. (PEN)</label>
                  <input
                    [id]="'f-mmin-' + entidad()"
                    type="number"
                    min="0"
                    step="0.01"
                    class="control-input"
                    formControlName="montoMin"
                    placeholder="0.00"
                  />
                </div>

                <div class="campo-form">
                  <label [attr.for]="'f-mmax-' + entidad()">Compras máx. (PEN)</label>
                  <input
                    [id]="'f-mmax-' + entidad()"
                    type="number"
                    min="0"
                    step="0.01"
                    class="control-input"
                    formControlName="montoMax"
                    placeholder="50000.00"
                  />
                </div>
              } @else {
                <div class="campo-form">
                  <label [attr.for]="'f-tam-' + entidad()">Tamaño de empresa</label>
                  <select
                    [id]="'f-tam-' + entidad()"
                    class="control-input"
                    formControlName="tamanoEmpresa"
                  >
                    <option value="">Todos los tamaños</option>
                    @for (tam of tamanosEmpresa; track tam) {
                      <option [value]="tam">{{ tam }}</option>
                    }
                  </select>
                </div>
              }

              <div class="campo-form">
                <label [attr.for]="'f-ultdias-' + entidad()">Creados últimos N días</label>
                <input
                  [id]="'f-ultdias-' + entidad()"
                  type="number"
                  min="1"
                  max="3650"
                  class="control-input"
                  formControlName="creadoUltimosDias"
                  placeholder="Ej. 30"
                />
              </div>

              <div class="campo-form">
                <label [attr.for]="'f-sinact-' + entidad()">Sin actividad hace N días</label>
                <input
                  [id]="'f-sinact-' + entidad()"
                  type="number"
                  min="1"
                  max="3650"
                  class="control-input"
                  formControlName="sinActividadDias"
                  placeholder="Ej. 15"
                />
              </div>

              <div class="campo-form">
                <label [attr.for]="'f-propid-' + entidad()">ID Propietario</label>
                <input
                  [id]="'f-propid-' + entidad()"
                  type="number"
                  min="1"
                  class="control-input"
                  formControlName="propietarioId"
                  placeholder="Todos"
                />
              </div>

              <div class="campo-form">
                <label [attr.for]="'f-eqid-' + entidad()">ID Equipo</label>
                <input
                  [id]="'f-eqid-' + entidad()"
                  type="number"
                  min="1"
                  class="control-input"
                  formControlName="equipoId"
                  placeholder="Todos"
                />
              </div>

              <div class="campo-form">
                <label [attr.for]="'f-arch-' + entidad()">Estado de registro</label>
                <select [id]="'f-arch-' + entidad()" class="control-input" formControlName="archivado">
                  <option value="false">Solo activos</option>
                  <option value="true">Solo archivados</option>
                </select>
              </div>
            </div>

            @if (etiquetasDisponibles().length > 0) {
              <div class="etiquetas-filtro">
                <span class="etiqueta-campo">Etiquetas (multiselección):</span>
                <div class="chips-etiquetas">
                  @for (et of etiquetasDisponibles(); track et.id) {
                    <button
                      type="button"
                      class="chip-etiqueta"
                      [class.seleccionada]="etiquetasSeleccionadas().includes(et.id)"
                      [style.--etiqueta-color]="et.color"
                      (click)="alternarEtiqueta(et.id)"
                    >
                      <span class="punto-color" [style.background-color]="et.color" aria-hidden="true"></span>
                      {{ et.nombre }}
                    </button>
                  }
                </div>
              </div>
            }
          </div>
        }
      </form>

      <!-- NIVEL 3: Constructor avanzado de grupos AND/OR anidados + propiedades personalizadas -->
      @if (nivel3Abierto()) {
        <div class="nivel3-panel">
          <div class="nivel-encabezado">
            <div>
              <h3 class="nivel-titulo">Nivel 3 · Grupos de condiciones AND / OR anidados</h3>
              <p class="ayuda-campo">
                Combine cualquier campo de la lista blanca y propiedades personalizadas dinámicas con operadores tipados.
              </p>
            </div>
            <div class="acciones-celda">
              <label class="etiqueta-operador-raiz">
                Unir grupo raíz con:
                <select
                  class="control-input select-logico"
                  [ngModel]="operadorRaiz()"
                  (ngModelChange)="operadorRaiz.set($event)"
                >
                  <option value="AND">AND (todas se cumplen)</option>
                  <option value="OR">OR (al menos una)</option>
                </select>
              </label>
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                (click)="agregarCondicionRaiz()"
              >
                + Condición
              </button>
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                (click)="agregarSubgrupo()"
              >
                + Subgrupo anidado
              </button>
            </div>
          </div>

          @if (condicionesRaiz().length === 0 && subgrupos().length === 0) {
            <p class="ayuda-campo">
              No hay reglas avanzadas activas. Pulse «+ Condición» o «+ Subgrupo anidado» para construir consultas de Nivel 3.
            </p>
          }

          <!-- Condiciones directas del grupo raiz -->
          @if (condicionesRaiz().length > 0) {
            <div class="lista-condiciones">
              @for (fila of condicionesRaiz(); track fila.id) {
                <div class="fila-condicion">
                  <select
                    class="control-input"
                    aria-label="Campo a evaluar"
                    [ngModel]="fila.campo"
                    (ngModelChange)="cambiarCampoCondicion(fila, $event)"
                  >
                    @for (c of todosLosCamposFiltrables(); track c.codigo) {
                      <option [value]="c.codigo">{{ c.etiqueta }}</option>
                    }
                  </select>

                  <select
                    class="control-input"
                    aria-label="Operador de comparación"
                    [ngModel]="fila.operador"
                    (ngModelChange)="cambiarOperadorCondicion(fila, $event)"
                  >
                    @for (op of operadoresParaCampo(fila.campo); track op) {
                      <option [value]="op">{{ etiquetasOperador[op] }}</option>
                    }
                  </select>

                  @if (requiereValorSimple(fila.operador)) {
                    @if (esCampoBooleano(fila.campo)) {
                      <select
                        class="control-input"
                        aria-label="Valor booleano"
                        [ngModel]="fila.valor"
                        (ngModelChange)="actualizarValor(fila, $event)"
                      >
                        <option value="true">Verdadero (Sí)</option>
                        <option value="false">Falso (No)</option>
                      </select>
                    } @else if (opcionesDeCampo(fila.campo); as opciones) {
                      <select
                        class="control-input"
                        aria-label="Valor de lista"
                        [ngModel]="fila.valor"
                        (ngModelChange)="actualizarValor(fila, $event)"
                      >
                        @for (itemOp of opciones; track itemOp) {
                          <option [value]="itemOp">{{ itemOp }}</option>
                        }
                      </select>
                    } @else {
                      <input
                        class="control-input"
                        aria-label="Valor de condición"
                        [type]="tipoInputParaCampo(fila.campo, fila.operador)"
                        [placeholder]="placeholderValor(fila.operador)"
                        [ngModel]="fila.valor"
                        (ngModelChange)="actualizarValor(fila, $event)"
                      />
                    }
                  }

                  @if (fila.operador === 'ENTRE') {
                    <input
                      class="control-input"
                      aria-label="Valor hasta"
                      [type]="tipoInputParaCampo(fila.campo, fila.operador)"
                      placeholder="Hasta..."
                      [ngModel]="fila.valorHasta"
                      (ngModelChange)="actualizarValorHasta(fila, $event)"
                    />
                  }

                  @if (fila.operador === 'EN_LISTA') {
                    <input
                      type="text"
                      class="control-input"
                      aria-label="Valores separados por coma"
                      placeholder="Valores separados por coma: A, B, C"
                      [ngModel]="fila.valoresTexto"
                      (ngModelChange)="actualizarValoresTexto(fila, $event)"
                    />
                  }

                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    aria-label="Quitar condición"
                    (click)="eliminarCondicionRaiz(fila.id)"
                  >
                    Quitar
                  </button>
                </div>
              }
            </div>
          }

          <!-- Subgrupos anidados -->
          @for (sub of subgrupos(); track sub.id; let idx = $index) {
            <div class="subgrupo-caja">
              <div class="subgrupo-cabecera">
                <div class="acciones-celda">
                  <strong class="subgrupo-titulo">Subgrupo #{{ idx + 1 }}</strong>
                  <select
                    class="control-input select-logico"
                    [attr.aria-label]="'Operador lógico del subgrupo ' + (idx + 1)"
                    [ngModel]="sub.operadorLogico"
                    (ngModelChange)="cambiarOperadorSubgrupo(sub, $event)"
                  >
                    <option value="AND">AND (todas)</option>
                    <option value="OR">OR (cualquiera)</option>
                  </select>
                </div>
                <div class="acciones-celda">
                  <button
                    type="button"
                    class="btn btn-secundario btn-sm"
                    (click)="agregarCondicionEnSubgrupo(sub)"
                  >
                    + Condición en subgrupo
                  </button>
                  <button
                    type="button"
                    class="btn btn-peligro btn-sm"
                    (click)="eliminarSubgrupo(sub.id)"
                  >
                    Eliminar subgrupo
                  </button>
                </div>
              </div>

              <div class="lista-condiciones">
                @for (fila of sub.condiciones; track fila.id) {
                  <div class="fila-condicion">
                    <select
                      class="control-input"
                      aria-label="Campo de subgrupo"
                      [ngModel]="fila.campo"
                      (ngModelChange)="cambiarCampoCondicion(fila, $event)"
                    >
                      @for (c of todosLosCamposFiltrables(); track c.codigo) {
                        <option [value]="c.codigo">{{ c.etiqueta }}</option>
                      }
                    </select>

                    <select
                      class="control-input"
                      aria-label="Operador de subgrupo"
                      [ngModel]="fila.operador"
                      (ngModelChange)="cambiarOperadorCondicion(fila, $event)"
                    >
                      @for (op of operadoresParaCampo(fila.campo); track op) {
                        <option [value]="op">{{ etiquetasOperador[op] }}</option>
                      }
                    </select>

                    @if (requiereValorSimple(fila.operador)) {
                      @if (esCampoBooleano(fila.campo)) {
                        <select
                          class="control-input"
                          aria-label="Valor booleano subgrupo"
                          [ngModel]="fila.valor"
                          (ngModelChange)="actualizarValor(fila, $event)"
                        >
                          <option value="true">Verdadero (Sí)</option>
                          <option value="false">Falso (No)</option>
                        </select>
                      } @else if (opcionesDeCampo(fila.campo); as opciones) {
                        <select
                          class="control-input"
                          aria-label="Valor opción subgrupo"
                          [ngModel]="fila.valor"
                          (ngModelChange)="actualizarValor(fila, $event)"
                        >
                          @for (itemOp of opciones; track itemOp) {
                            <option [value]="itemOp">{{ itemOp }}</option>
                          }
                        </select>
                      } @else {
                        <input
                          class="control-input"
                          aria-label="Valor de condición en subgrupo"
                          [type]="tipoInputParaCampo(fila.campo, fila.operador)"
                          [placeholder]="placeholderValor(fila.operador)"
                          [ngModel]="fila.valor"
                          (ngModelChange)="actualizarValor(fila, $event)"
                        />
                      }
                    }

                    @if (fila.operador === 'ENTRE') {
                      <input
                        class="control-input"
                        aria-label="Valor hasta en subgrupo"
                        [type]="tipoInputParaCampo(fila.campo, fila.operador)"
                        placeholder="Hasta..."
                        [ngModel]="fila.valorHasta"
                        (ngModelChange)="actualizarValorHasta(fila, $event)"
                      />
                    }

                    @if (fila.operador === 'EN_LISTA') {
                      <input
                        type="text"
                        class="control-input"
                        aria-label="Valores en lista de subgrupo"
                        placeholder="Valores separados por coma: A, B, C"
                        [ngModel]="fila.valoresTexto"
                        (ngModelChange)="actualizarValoresTexto(fila, $event)"
                      />
                    }

                    <button
                      type="button"
                      class="btn btn-peligro btn-sm"
                      (click)="eliminarCondicionDeSubgrupo(sub, fila.id)"
                    >
                      Quitar
                    </button>
                  </div>
                }
              </div>
            </div>
          }

          <div class="pie-nivel3">
            @if (errorValidacionNivel3()) {
              <p class="error-campo" role="alert">{{ errorValidacionNivel3() }}</p>
            }
            <button type="button" class="btn btn-primario btn-sm" (click)="emitirBusqueda()">
              Ejecutar consulta avanzada
            </button>
          </div>
        </div>
      }
    </section>
  `,
  styles: `
    .motor-filtros {
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }

    .filtros-cabecera {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-3);
      padding: var(--esp-3) var(--esp-4);
      background-color: var(--color-superficie-alt);
      border-block-end: 1px solid var(--color-borde);
    }

    .vistas-selector,
    .acciones-cabecera,
    .acciones-nivel1,
    .chips-etiquetas {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      gap: var(--esp-2);
    }

    .etiqueta-vistas,
    .subgrupo-titulo {
      font-size: var(--fs-xs);
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: var(--color-texto-2);
    }

    .chip-vista-grupo {
      display: inline-flex;
      align-items: stretch;
    }

    .chip-vista,
    .chip-etiqueta {
      display: inline-flex;
      align-items: safe center;
      gap: var(--esp-1);
      padding: 0.25rem 0.65rem;
      border-radius: var(--radio-pill);
      border: 1px solid var(--color-borde-fuerte);
      background-color: var(--color-superficie);
      font-size: var(--fs-xs);
      font-weight: 600;
      color: var(--color-texto-2);
      cursor: pointer;
    }

    .chip-vista.chip-activo {
      background-color: var(--color-primario);
      border-color: var(--color-primario);
      color: #FFFFFF;
    }

    .chip-etiqueta.seleccionada {
      background-color: var(--color-primario-suave);
      border-color: var(--color-primario);
      color: var(--color-primario-700);
    }

    .marca-compartida {
      opacity: 0.85;
      font-weight: 400;
    }

    .chip-cerrar {
      margin-inline-start: 2px;
      padding-inline: 0.4rem;
      border-radius: var(--radio-pill);
      border: 1px solid var(--color-borde);
      background-color: var(--color-superficie);
      color: var(--color-error);
      font-size: var(--fs-xs);
      font-weight: 700;
      cursor: pointer;
    }

    .guardar-vista-barra,
    .nivel1-barra {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-end;
      gap: var(--esp-3);
      padding: var(--esp-3) var(--esp-4);
    }

    .guardar-vista-barra {
      background-color: var(--color-primario-suave);
      border-block-end: 1px solid var(--color-borde);
    }

    .campo-busqueda {
      flex: 1 1 250px;
    }

    .campo-crece {
      flex: 1 1 220px;
    }

    .fila-orden {
      display: flex;
      gap: var(--esp-1);
    }

    .select-dir {
      inline-size: 98px;
      flex-shrink: 0;
    }

    .nivel2-panel {
      flex: 1 1 100%;
      margin-block-start: var(--esp-2);
      padding-block-start: var(--esp-4);
      border-block-start: 1px dashed var(--color-borde-fuerte);
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .nivel3-panel {
      padding: var(--esp-4);
      background-color: var(--color-fondo);
      border-block-start: 1px solid var(--color-borde);
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .nivel-encabezado,
    .subgrupo-cabecera {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .nivel-titulo {
      margin: 0;
      font-size: var(--fs-sm);
      font-weight: 700;
      color: var(--color-primario-700);
    }

    .etiquetas-filtro,
    .lista-condiciones {
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .punto-color {
      inline-size: 0.5rem;
      block-size: 0.5rem;
      border-radius: 50%;
    }

    .etiqueta-operador-raiz {
      display: inline-flex;
      align-items: safe center;
      gap: var(--esp-2);
      font-size: var(--fs-xs);
      font-weight: 600;
    }

    .select-logico {
      inline-size: auto;
      padding-block: 0.3rem;
      font-size: var(--fs-xs);
      font-weight: 600;
    }

    .fila-condicion {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)) auto;
      gap: var(--esp-2);
      align-items: center;
      padding: var(--esp-2);
      background-color: var(--color-superficie);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
    }

    .subgrupo-caja {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde-fuerte);
      border-inline-start: 4px solid var(--color-primario);
      border-radius: var(--radio-md);
      background-color: var(--color-superficie-alt);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .pie-nivel3 {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: flex-end;
      gap: var(--esp-3);
    }
  `,
})
export class FilterBarComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private secuenciaId = 1;

  readonly entidad = input.required<EntidadPersonalizable>();
  readonly placeholderBusqueda = input<string>('Nombre, documento, correo o teléfono...');
  readonly camposBase = input.required<readonly DefinicionCampoFiltrable[]>();
  readonly camposOrden = input.required<readonly OpcionOrdenamiento[]>();
  readonly campoOrdenDefecto = input<string>('id');
  readonly direccionOrdenDefecto = input<'asc' | 'desc'>('asc');
  readonly propiedadesPersonalizadas = input<readonly PropiedadDefItem[]>([]);
  readonly etiquetasDisponibles = input<readonly EtiquetaItem[]>([]);
  readonly vistasGuardadas = input<readonly VistaGuardadaItem[]>([]);
  readonly usuarioActualId = input<number | null>(null);
  readonly esAdmin = input<boolean>(false);
  readonly puedeExportar = input<boolean>(false);
  readonly mostrarAccionesVista = input<boolean>(true);
  readonly tamanoPagina = input<number>(20);

  readonly aplicarFiltro = output<FiltroRequest>();
  readonly exportarCsv = output<FiltroRequest>();
  readonly guardarVista = output<{
    readonly nombre: string;
    readonly compartida: boolean;
    readonly filtro: FiltroRequest;
  }>();
  readonly eliminarVista = output<number>();

  readonly etapasCicloVida = ETAPAS_CICLO_VIDA;
  readonly segmentosRfm = SEGMENTOS_RFM;
  readonly tamanosEmpresa = TAMANOS_EMPRESA;
  readonly etiquetasOperador = ETIQUETAS_OPERADOR_FILTRO;

  readonly nivel2Abierto = signal<boolean>(false);
  readonly nivel3Abierto = signal<boolean>(false);
  readonly mostrarGuardarVista = signal<boolean>(false);
  readonly nombreNuevaVista = signal<string>('');
  readonly compartirNuevaVista = signal<boolean>(false);
  readonly vistaActivaId = signal<number | null>(null);
  readonly errorValidacionNivel3 = signal<string>('');

  readonly etiquetasSeleccionadas = signal<readonly number[]>([]);
  readonly operadorRaiz = signal<OperadorLogicoFiltro>('AND');
  readonly condicionesRaiz = signal<FilaCondicionEditable[]>([]);
  readonly subgrupos = signal<SubgrupoEditable[]>([]);

  readonly todosLosCamposFiltrables = computed<readonly DefinicionCampoFiltrable[]>(() => {
    const dinamicos = this.propiedadesPersonalizadas()
      .filter((p) => p.activo && p.filtrable)
      .map(mapearPropiedadACampoFiltrable);
    return [...this.camposBase(), ...dinamicos];
  });

  readonly nivel1Y2Form = this.fb.group({
    q: [''],
    cicloVida: [''],
    sortCampo: [''],
    sortDir: ['asc' as 'asc' | 'desc'],
    creadoDesde: [''],
    creadoHasta: [''],
    montoMin: [''],
    montoMax: [''],
    propietarioId: [''],
    equipoId: [''],
    segmentoRfm: [''],
    tamanoEmpresa: [''],
    archivado: ['false'],
    creadoUltimosDias: [''],
    sinActividadDias: [''],
  });

  readonly conteoFiltrosActivos = computed<number>(() => {
    const n3 =
      this.condicionesRaiz().length +
      this.subgrupos().reduce((acc, s) => acc + s.condiciones.length, 0);
    return n3 + this.etiquetasSeleccionadas().length;
  });

  puedeEliminarVista(vista: VistaGuardadaItem): boolean {
    return this.esAdmin() || (this.usuarioActualId() !== null && vista.usuarioId === this.usuarioActualId());
  }

  operadoresParaCampo(codigoCampo: string): readonly OperadorFiltro[] {
    const def = this.buscarDefinicionCampo(codigoCampo);
    return def ? OPERADORES_POR_TIPO_CAMPO[def.tipo] : OPERADORES_POR_TIPO_CAMPO.TEXTO;
  }

  esCampoBooleano(codigoCampo: string): boolean {
    return this.buscarDefinicionCampo(codigoCampo)?.tipo === 'BOOLEANO';
  }

  opcionesDeCampo(codigoCampo: string): readonly string[] | null {
    const ops = this.buscarDefinicionCampo(codigoCampo)?.opciones;
    return ops && ops.length > 0 ? ops : null;
  }

  requiereValorSimple(operador: OperadorFiltro): boolean {
    return operador !== 'ES_NULO' && operador !== 'NO_ES_NULO' && operador !== 'EN_LISTA';
  }

  tipoInputParaCampo(codigoCampo: string, operador: OperadorFiltro): string {
    if (operador === 'ULTIMOS_N_DIAS') {
      return 'number';
    }
    const tipo = this.buscarDefinicionCampo(codigoCampo)?.tipo;
    if (tipo === 'NUMERO_ENTERO' || tipo === 'DECIMAL') {
      return 'number';
    }
    if (tipo === 'FECHA_LOCAL' || tipo === 'INSTANTE_UTC') {
      return 'date';
    }
    return 'text';
  }

  placeholderValor(operador: OperadorFiltro): string {
    if (operador === 'ULTIMOS_N_DIAS') {
      return 'Días (ej. 30)';
    }
    if (operador === 'ENTRE') {
      return 'Desde...';
    }
    return 'Valor...';
  }

  alternarEtiqueta(id: number): void {
    const set = new Set(this.etiquetasSeleccionadas());
    if (set.has(id)) {
      set.delete(id);
    } else {
      set.add(id);
    }
    this.etiquetasSeleccionadas.set([...set]);
  }

  agregarCondicionRaiz(): void {
    this.condicionesRaiz.update((actual) => [...actual, this.crearCondicionPorDefecto()]);
  }

  eliminarCondicionRaiz(id: number): void {
    this.condicionesRaiz.update((actual) => actual.filter((c) => c.id !== id));
  }

  agregarSubgrupo(): void {
    const nuevo: SubgrupoEditable = {
      id: this.secuenciaId++,
      operadorLogico: 'OR',
      condiciones: [this.crearCondicionPorDefecto()],
    };
    this.subgrupos.update((actual) => [...actual, nuevo]);
  }

  eliminarSubgrupo(id: number): void {
    this.subgrupos.update((actual) => actual.filter((s) => s.id !== id));
  }

  cambiarOperadorSubgrupo(sub: SubgrupoEditable, op: OperadorLogicoFiltro): void {
    sub.operadorLogico = op;
    this.subgrupos.update((lista) => [...lista]);
  }

  agregarCondicionEnSubgrupo(sub: SubgrupoEditable): void {
    sub.condiciones = [...sub.condiciones, this.crearCondicionPorDefecto()];
    this.subgrupos.update((lista) => [...lista]);
  }

  eliminarCondicionDeSubgrupo(sub: SubgrupoEditable, filaId: number): void {
    sub.condiciones = sub.condiciones.filter((c) => c.id !== filaId);
    this.subgrupos.update((lista) => [...lista]);
  }

  cambiarCampoCondicion(fila: FilaCondicionEditable, nuevoCampo: string): void {
    fila.campo = nuevoCampo;
    const permitidos = this.operadoresParaCampo(nuevoCampo);
    if (!permitidos.includes(fila.operador)) {
      fila.operador = permitidos[0];
    }
    const def = this.buscarDefinicionCampo(nuevoCampo);
    if (def?.tipo === 'BOOLEANO') {
      fila.valor = 'true';
    } else if (def?.opciones && def.opciones.length > 0) {
      fila.valor = def.opciones[0];
    } else {
      fila.valor = '';
    }
    fila.valorHasta = '';
    fila.valoresTexto = '';
    this.notificarMutacionNivel3();
  }

  cambiarOperadorCondicion(fila: FilaCondicionEditable, nuevoOp: OperadorFiltro): void {
    fila.operador = nuevoOp;
    this.notificarMutacionNivel3();
  }

  actualizarValor(fila: FilaCondicionEditable, valor: string): void {
    fila.valor = String(valor ?? '');
    this.notificarMutacionNivel3();
  }

  actualizarValorHasta(fila: FilaCondicionEditable, valorHasta: string): void {
    fila.valorHasta = String(valorHasta ?? '');
    this.notificarMutacionNivel3();
  }

  actualizarValoresTexto(fila: FilaCondicionEditable, texto: string): void {
    fila.valoresTexto = texto;
    this.notificarMutacionNivel3();
  }

  construirFiltroActual(page = 0, sizeOverride?: number): FiltroRequest | null {
    this.errorValidacionNivel3.set('');
    const raw = this.nivel1Y2Form.getRawValue();
    const campoOrden = raw.sortCampo || this.campoOrdenDefecto();
    const dirOrden = raw.sortDir || this.direccionOrdenDefecto();

    const grupoAvanzado = this.construirGrupoNivel3();
    if (this.errorValidacionNivel3()) {
      return null;
    }

    return {
      q: raw.q.trim() ? raw.q.trim() : null,
      cicloVida: raw.cicloVida ? (raw.cicloVida as CicloVidaCrm) : null,
      creadoDesde: raw.creadoDesde ? `${raw.creadoDesde}T00:00:00Z` : null,
      creadoHasta: raw.creadoHasta ? `${raw.creadoHasta}T23:59:59Z` : null,
      montoMin: raw.montoMin !== '' ? Number(raw.montoMin) : null,
      montoMax: raw.montoMax !== '' ? Number(raw.montoMax) : null,
      propietarioId: raw.propietarioId !== '' ? Number(raw.propietarioId) : null,
      equipoId: raw.equipoId !== '' ? Number(raw.equipoId) : null,
      etiquetaIds:
        this.etiquetasSeleccionadas().length > 0 ? [...this.etiquetasSeleccionadas()] : null,
      segmentoRfm: raw.segmentoRfm ? (raw.segmentoRfm as SegmentoRfm) : null,
      tamanoEmpresa: raw.tamanoEmpresa ? (raw.tamanoEmpresa as TamanoEmpresa) : null,
      archivado: raw.archivado === 'true',
      creadoUltimosDias: raw.creadoUltimosDias !== '' ? Number(raw.creadoUltimosDias) : null,
      sinActividadDias: raw.sinActividadDias !== '' ? Number(raw.sinActividadDias) : null,
      grupoAvanzado,
      page,
      size: sizeOverride ?? this.tamanoPagina(),
      sort: `${campoOrden},${dirOrden}`,
    };
  }

  emitirBusqueda(): void {
    const filtro = this.construirFiltroActual(0);
    if (filtro) {
      this.aplicarFiltro.emit(filtro);
    }
  }

  emitirExportacionCsv(): void {
    const filtro = this.construirFiltroActual(0);
    if (filtro) {
      this.exportarCsv.emit(filtro);
    }
  }

  confirmarGuardarVista(): void {
    const nombre = this.nombreNuevaVista().trim();
    if (!nombre) {
      return;
    }
    const filtro = this.construirFiltroActual(0);
    if (!filtro) {
      return;
    }
    this.guardarVista.emit({
      nombre,
      compartida: this.compartirNuevaVista(),
      filtro,
    });
    this.nombreNuevaVista.set('');
    this.compartirNuevaVista.set(false);
    this.mostrarGuardarVista.set(false);
  }

  solicitarEliminarVista(id: number): void {
    if (this.vistaActivaId() === id) {
      this.vistaActivaId.set(null);
    }
    this.eliminarVista.emit(id);
  }

  seleccionarVistaGuardada(vista: VistaGuardadaItem): void {
    this.vistaActivaId.set(vista.id);
    this.cargarFiltroExterno(vista.filtro, true);
  }

  cargarFiltroExterno(filtro: FiltroRequest, emitir = false): void {
    const partesOrden = (filtro.sort ?? `${this.campoOrdenDefecto()},${this.direccionOrdenDefecto()}`).split(',');
    const sortCampo = partesOrden[0] || this.campoOrdenDefecto();
    const sortDir = partesOrden[1]?.toLowerCase() === 'desc' ? 'desc' : 'asc';

    this.nivel1Y2Form.reset({
      q: filtro.q ?? '',
      cicloVida: filtro.cicloVida ?? '',
      sortCampo,
      sortDir,
      creadoDesde: filtro.creadoDesde ? filtro.creadoDesde.slice(0, 10) : '',
      creadoHasta: filtro.creadoHasta ? filtro.creadoHasta.slice(0, 10) : '',
      montoMin: filtro.montoMin !== null && filtro.montoMin !== undefined ? String(filtro.montoMin) : '',
      montoMax: filtro.montoMax !== null && filtro.montoMax !== undefined ? String(filtro.montoMax) : '',
      propietarioId:
        filtro.propietarioId !== null && filtro.propietarioId !== undefined
          ? String(filtro.propietarioId)
          : '',
      equipoId:
        filtro.equipoId !== null && filtro.equipoId !== undefined ? String(filtro.equipoId) : '',
      segmentoRfm: filtro.segmentoRfm ?? '',
      tamanoEmpresa: filtro.tamanoEmpresa ?? '',
      archivado: filtro.archivado ? 'true' : 'false',
      creadoUltimosDias:
        filtro.creadoUltimosDias !== null && filtro.creadoUltimosDias !== undefined
          ? String(filtro.creadoUltimosDias)
          : '',
      sinActividadDias:
        filtro.sinActividadDias !== null && filtro.sinActividadDias !== undefined
          ? String(filtro.sinActividadDias)
          : '',
    });

    this.etiquetasSeleccionadas.set(filtro.etiquetaIds ? [...filtro.etiquetaIds] : []);

    if (filtro.grupoAvanzado) {
      this.operadorRaiz.set(filtro.grupoAvanzado.operadorLogico ?? 'AND');
      this.condicionesRaiz.set(
        (filtro.grupoAvanzado.condiciones ?? []).map((c) => this.mapearDtoAFila(c))
      );
      this.subgrupos.set(
        (filtro.grupoAvanzado.grupos ?? []).map((g) => ({
          id: this.secuenciaId++,
          operadorLogico: g.operadorLogico ?? 'OR',
          condiciones: (g.condiciones ?? []).map((c) => this.mapearDtoAFila(c)),
        }))
      );
      this.nivel3Abierto.set(
        this.condicionesRaiz().length > 0 || this.subgrupos().length > 0
      );
    } else {
      this.operadorRaiz.set('AND');
      this.condicionesRaiz.set([]);
      this.subgrupos.set([]);
    }

    if (emitir) {
      this.emitirBusqueda();
    }
  }

  restablecerTodo(): void {
    this.vistaActivaId.set(null);
    this.errorValidacionNivel3.set('');
    this.nivel1Y2Form.reset({
      q: '',
      cicloVida: '',
      sortCampo: this.campoOrdenDefecto(),
      sortDir: this.direccionOrdenDefecto(),
      creadoDesde: '',
      creadoHasta: '',
      montoMin: '',
      montoMax: '',
      propietarioId: '',
      equipoId: '',
      segmentoRfm: '',
      tamanoEmpresa: '',
      archivado: 'false',
      creadoUltimosDias: '',
      sinActividadDias: '',
    });
    this.etiquetasSeleccionadas.set([]);
    this.operadorRaiz.set('AND');
    this.condicionesRaiz.set([]);
    this.subgrupos.set([]);
    this.emitirBusqueda();
  }

  private buscarDefinicionCampo(codigo: string): DefinicionCampoFiltrable | undefined {
    return this.todosLosCamposFiltrables().find((c) => c.codigo === codigo);
  }

  private crearCondicionPorDefecto(): FilaCondicionEditable {
    const primero = this.todosLosCamposFiltrables()[0];
    const codigo = primero?.codigo ?? 'id';
    const ops = this.operadoresParaCampo(codigo);
    let valorInicial = '';
    if (primero?.tipo === 'BOOLEANO') {
      valorInicial = 'true';
    } else if (primero?.opciones && primero.opciones.length > 0) {
      valorInicial = primero.opciones[0];
    }
    return {
      id: this.secuenciaId++,
      campo: codigo,
      operador: ops[0],
      valor: valorInicial,
      valorHasta: '',
      valoresTexto: '',
    };
  }

  private mapearDtoAFila(dto: CondicionFiltroDto): FilaCondicionEditable {
    return {
      id: this.secuenciaId++,
      campo: dto.campo,
      operador: dto.operador,
      valor: dto.valor ?? '',
      valorHasta: dto.valorHasta ?? '',
      valoresTexto: dto.valores ? dto.valores.join(', ') : '',
    };
  }

  private construirGrupoNivel3(): GrupoCondicionDto | null {
    const condsRaiz = this.condicionesRaiz();
    const subs = this.subgrupos().filter((s) => s.condiciones.length > 0);
    if (condsRaiz.length === 0 && subs.length === 0) {
      return null;
    }

    const dtoRaiz: CondicionFiltroDto[] = [];
    for (const fila of condsRaiz) {
      const convertida = this.convertirFilaADto(fila);
      if (!convertida) {
        return null;
      }
      dtoRaiz.push(convertida);
    }

    const dtoSubgrupos: GrupoCondicionDto[] = [];
    for (const sub of subs) {
      const subConds: CondicionFiltroDto[] = [];
      for (const fila of sub.condiciones) {
        const convertida = this.convertirFilaADto(fila);
        if (!convertida) {
          return null;
        }
        subConds.push(convertida);
      }
      dtoSubgrupos.push({
        operadorLogico: sub.operadorLogico,
        condiciones: subConds,
        grupos: [],
      });
    }

    return {
      operadorLogico: this.operadorRaiz(),
      condiciones: dtoRaiz,
      grupos: dtoSubgrupos,
    };
  }

  private convertirFilaADto(fila: FilaCondicionEditable): CondicionFiltroDto | null {
    if (fila.operador === 'ES_NULO' || fila.operador === 'NO_ES_NULO') {
      return {
        campo: fila.campo,
        operador: fila.operador,
        valor: null,
        valorHasta: null,
        valores: null,
      };
    }

    if (fila.operador === 'EN_LISTA') {
      const items = fila.valoresTexto
        .split(',')
        .map((v) => v.trim())
        .filter((v) => v.length > 0);
      if (items.length === 0) {
        this.errorValidacionNivel3.set(
          `El operador EN_LISTA en '${fila.campo}' requiere al menos un valor.`
        );
        return null;
      }
      return {
        campo: fila.campo,
        operador: fila.operador,
        valor: null,
        valorHasta: null,
        valores: items,
      };
    }

    const valorLimpio = String(fila.valor ?? '').trim();
    if (!valorLimpio) {
      this.errorValidacionNivel3.set(
        `Complete el valor requerido para la condición sobre '${fila.campo}'.`
      );
      return null;
    }

    if (fila.operador === 'ENTRE') {
      const hastaLimpio = String(fila.valorHasta ?? '').trim();
      if (!hastaLimpio) {
        this.errorValidacionNivel3.set(
          `Complete el límite superior ('Hasta') para el rango sobre '${fila.campo}'.`
        );
        return null;
      }
      return {
        campo: fila.campo,
        operador: fila.operador,
        valor: valorLimpio,
        valorHasta: hastaLimpio,
        valores: null,
      };
    }

    return {
      campo: fila.campo,
      operador: fila.operador,
      valor: valorLimpio,
      valorHasta: null,
      valores: null,
    };
  }

  private notificarMutacionNivel3(): void {
    this.condicionesRaiz.update((c) => [...c]);
    this.subgrupos.update((s) => [...s]);
  }
}
