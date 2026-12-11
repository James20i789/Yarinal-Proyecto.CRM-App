import { DecimalPipe } from '@angular/common';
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
import { AuthService } from '../../../core/auth/auth.service';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import {
  CategoriaItem,
  FiltroProductoRequest,
  ProductoItem,
  ProductoRequest,
  TIPOS_PRODUCTO,
  TipoProducto,
} from '../../../core/models/catalogo-inventario.models';
import { CatalogoApiService } from '../../../core/services/catalogo-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';

@Component({
  selector: 'app-catalogo-productos',
  imports: [ReactiveFormsModule, FormsModule, DecimalPipe, BadgeEstadoComponent, DataTableComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-catalogo">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <div class="layout-cat">
        <!-- Arbol de categorias -->
        <aside class="panel-superficie panel-cats">
          <div class="cabecera-panel">
            <h3>Árbol de categorías</h3>
            @if (puedeCrear()) {
              <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalCategoria()">+ Cat.</button>
            }
          </div>
          <ul class="lista-cats">
            <li>
              <button type="button" class="cat-btn" [class.activa]="filtroCategoriaId === null" (click)="seleccionarCategoria(null)">
                Todas las categorías
              </button>
            </li>
            @for (c of categorias(); track c.id) {
              <li>
                <button type="button" class="cat-btn" [class.activa]="filtroCategoriaId === c.id" (click)="seleccionarCategoria(c.id)">
                  {{ c.ruta }}
                </button>
              </li>
            }
          </ul>
        </aside>

        <!-- Productos y Variantes -->
        <div class="col-productos">
          <div class="barra-filtros panel-superficie">
            <div class="campo-formulario filtro-q">
              <label for="cat-q">Buscar producto</label>
              <input id="cat-q" class="control-input" [(ngModel)]="filtroQ" placeholder="Nombre del producto..." (keyup.enter)="aplicarFiltros()" />
            </div>
            <div class="campo-formulario">
              <label for="cat-tipo">Tipo</label>
              <select id="cat-tipo" class="control-input" [(ngModel)]="filtroTipo" (change)="aplicarFiltros()">
                <option value="">Todos</option>
                @for (t of tiposProducto; track t) {
                  <option [value]="t">{{ t }}</option>
                }
              </select>
            </div>
            <div class="acciones-barra">
              <button type="button" class="btn btn-secundario btn-sm" (click)="aplicarFiltros()">Filtrar</button>
              @if (puedeCrear()) {
                <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalProducto()">+ Nuevo producto</button>
              }
            </div>
          </div>

          <app-data-table
            ariaLabel="Listado de productos del catálogo"
            etiquetaEntidad="productos"
            [cargando]="cargando()"
            [error]="errorTabla()"
            [vacio]="productos().length === 0"
            [pagina]="pagina()"
            (cambioPagina)="irAPagina($event)"
            (cambioTamano)="cambiarTamano($event)"
            (reintentar)="cargarProductos()"
          >
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Producto / Categoría</th>
                  <th>Tipo</th>
                  <th>Precio base</th>
                  <th>Variantes (SKU / Costo Prom.)</th>
                  <th>Acciones</th>
                </tr>
              </thead>
              <tbody>
                @for (p of productos(); track p.id) {
                  <tr>
                    <td>
                      <strong>{{ p.nombre }}</strong>
                      @if (p.esKit) {
                        <app-badge-estado texto="KIT" variante="info" />
                      }
                      <div class="dato-sec">{{ p.categoriaRuta }} · {{ p.unidadMedida }} · {{ p.impuestoCodigo }}</div>
                    </td>
                    <td><app-badge-estado [texto]="p.tipo" variante="neutro" /></td>
                    <td><strong>PEN {{ p.precioVenta | number:'1.2-2' }}</strong></td>
                    <td>
                      @for (v of p.variantes; track v.id) {
                        <div class="var-linea">
                          <code>{{ v.sku }}</code> — {{ v.nombreVariante }} (PEN {{ v.precioVenta | number:'1.2-2' }} · Costo {{ v.costoPromedio | number:'1.4-4' }})
                        </div>
                      }
                    </td>
                    <td class="acciones-celda">
                      @if (puedeCrear()) {
                        <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalVariante(p)">+ Variante</button>
                      }
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </app-data-table>
        </div>
      </div>

      <!-- Modal Categoria -->
      <dialog #modalCat class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nueva categoría</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCat()">Cerrar</button>
        </div>
        <form [formGroup]="formCat" (ngSubmit)="guardarCategoria()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="campo-formulario">
              <label for="nc-nom">Nombre *</label>
              <input id="nc-nom" class="control-input" formControlName="nombre" />
            </div>
            <div class="campo-formulario">
              <label for="nc-pad">Categoría padre (opcional)</label>
              <select id="nc-pad" class="control-input" formControlName="padreId">
                <option [ngValue]="null">— Categoría raíz —</option>
                @for (c of categorias(); track c.id) {
                  <option [ngValue]="c.id">{{ c.ruta }}</option>
                }
              </select>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalCat()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formCat.invalid">Guardar</button>
          </div>
        </form>
      </dialog>

      <!-- Modal Producto -->
      <dialog #modalProd class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nuevo producto y SKU principal</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalProd()">Cerrar</button>
        </div>
        <form [formGroup]="formProd" (ngSubmit)="guardarProducto()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="np-nom">Nombre del producto *</label>
                <input id="np-nom" class="control-input" formControlName="nombre" />
              </div>
              <div class="campo-formulario">
                <label for="np-sku">SKU único *</label>
                <input id="np-sku" class="control-input" formControlName="skuPrincipal" placeholder="EJ: POS-LEC-002" />
              </div>
              <div class="campo-formulario">
                <label for="np-cat">Categoría *</label>
                <select id="np-cat" class="control-input" formControlName="categoriaId">
                  @for (c of categorias(); track c.id) {
                    <option [ngValue]="c.id">{{ c.ruta }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="np-tipo">Tipo *</label>
                <select id="np-tipo" class="control-input" formControlName="tipo">
                  @for (t of tiposProducto; track t) {
                    <option [value]="t">{{ t }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="np-um">Unidad de medida *</label>
                <input id="np-um" class="control-input" formControlName="unidadMedida" />
              </div>
              <div class="campo-formulario">
                <label for="np-precio">Precio de venta (PEN) *</label>
                <input id="np-precio" type="number" step="0.01" min="0" class="control-input" formControlName="precioVenta" />
              </div>
            </div>
            <div class="checks-fila">
              <label class="check-linea"><input type="checkbox" formControlName="esKit" /><span>Es combo / kit</span></label>
              <label class="check-linea"><input type="checkbox" formControlName="ctrlLote" /><span>Control por lote</span></label>
              <label class="check-linea"><input type="checkbox" formControlName="ctrlSerie" /><span>Control por serie</span></label>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalProd()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formProd.invalid">Crear producto</button>
          </div>
        </form>
      </dialog>

      <!-- Modal Nueva Variante -->
      <dialog #modalVar class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Agregar variante a {{ productoSeleccionado()?.nombre }}</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalVar()">Cerrar</button>
        </div>
        <form [formGroup]="formVar" (ngSubmit)="guardarVariante()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="nv-sku">SKU único *</label>
                <input id="nv-sku" class="control-input" formControlName="sku" />
              </div>
              <div class="campo-formulario">
                <label for="nv-bar">Código de barras</label>
                <input id="nv-bar" class="control-input" formControlName="codigoBarras" />
              </div>
              <div class="campo-formulario">
                <label for="nv-nom">Nombre variante *</label>
                <input id="nv-nom" class="control-input" formControlName="nombreVariante" />
              </div>
              <div class="campo-formulario">
                <label for="nv-pre">Precio venta *</label>
                <input id="nv-pre" type="number" step="0.01" min="0" class="control-input" formControlName="precioVenta" />
              </div>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalVar()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formVar.invalid">Guardar variante</button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-catalogo { display: flex; flex-direction: column; gap: var(--esp-4); }
    .layout-cat { display: grid; grid-template-columns: 260px minmax(0, 1fr); gap: var(--esp-4); align-items: start; }
    @media (max-width: 900px) { .layout-cat { grid-template-columns: 1fr; } }
    .panel-cats { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .cabecera-panel { display: flex; justify-content: space-between; align-items: safe center; gap: var(--esp-2); }
    .cabecera-panel h3 { margin: 0; font-size: var(--fs-md); }
    .lista-cats { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--esp-1); }
    .cat-btn { inline-size: 100%; text-align: start; padding: var(--esp-2); border: 0; border-radius: var(--radio-md); background: transparent; cursor: pointer; font-size: var(--fs-xs); color: var(--color-texto-2); }
    .cat-btn.activa { background-color: var(--color-primario-suave); color: var(--color-primario-700); font-weight: 700; }
    .col-productos { display: flex; flex-direction: column; gap: var(--esp-4); }
    .filtro-q { flex: 1 1 200px; }
    .acciones-barra, .checks-fila { display: flex; flex-wrap: wrap; gap: var(--esp-2); }
    .dato-sec, .var-linea { font-size: var(--fs-xs); color: var(--color-texto-2); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
  `,
})
export class CatalogoProductosComponent implements OnInit {
  private readonly catalogoApi = inject(CatalogoApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalCatRef = viewChild<ElementRef<HTMLDialogElement>>('modalCat');
  private readonly modalProdRef = viewChild<ElementRef<HTMLDialogElement>>('modalProd');
  private readonly modalVarRef = viewChild<ElementRef<HTMLDialogElement>>('modalVar');

  readonly tiposProducto = TIPOS_PRODUCTO;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('CATALOGO:CREAR'));

  readonly categorias = signal<readonly CategoriaItem[]>([]);
  readonly pagina = signal<PageResponse<ProductoItem> | null>(null);
  readonly productos = computed(() => this.pagina()?.content ?? []);
  readonly paginaActual = signal(0);
  readonly tamanoPagina = signal(20);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly errorTabla = signal('');
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');
  readonly productoSeleccionado = signal<ProductoItem | null>(null);

  filtroQ = '';
  filtroTipo: TipoProducto | '' = '';
  filtroCategoriaId: number | null = null;

  readonly formCat = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(120)]],
    padreId: [null as number | null],
  });

  readonly formProd = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(180)]],
    skuPrincipal: ['', [Validators.required, Validators.maxLength(50)]],
    categoriaId: [0, [Validators.required, Validators.min(1)]],
    tipo: ['ALMACENABLE' as TipoProducto, [Validators.required]],
    unidadMedida: ['UND', [Validators.required, Validators.maxLength(20)]],
    precioVenta: [0, [Validators.required, Validators.min(0)]],
    esKit: [false],
    ctrlLote: [false],
    ctrlSerie: [false],
  });

  readonly formVar = this.fb.group({
    sku: ['', [Validators.required, Validators.maxLength(50)]],
    codigoBarras: [''],
    nombreVariante: ['', [Validators.required, Validators.maxLength(180)]],
    precioVenta: [0, [Validators.required, Validators.min(0)]],
  });

  ngOnInit(): void {
    this.cargarCategorias();
    this.cargarProductos();
  }

  cargarCategorias(): void {
    this.catalogoApi
      .listarCategorias()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.categorias.set(lista),
        error: () => this.categorias.set([]),
      });
  }

  seleccionarCategoria(id: number | null): void {
    this.filtroCategoriaId = id;
    this.aplicarFiltros();
  }

  cargarProductos(): void {
    this.cargando.set(true);
    this.errorTabla.set('');
    const filtro: FiltroProductoRequest = {
      q: this.filtroQ.trim() || null,
      categoriaId: this.filtroCategoriaId,
      tipo: this.filtroTipo || null,
      activo: true,
      page: this.paginaActual(),
      size: this.tamanoPagina(),
      sort: 'nombre,asc',
    };
    this.catalogoApi
      .buscarProductos(filtro)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.pagina.set(res);
          this.cargando.set(false);
        },
        error: (err) => {
          this.errorTabla.set(extraerMensajeError(err, 'No se pudo cargar el catálogo.'));
          this.cargando.set(false);
        },
      });
  }

  aplicarFiltros(): void {
    this.paginaActual.set(0);
    this.cargarProductos();
  }

  irAPagina(p: number): void {
    this.paginaActual.set(p);
    this.cargarProductos();
  }

  cambiarTamano(s: number): void {
    this.tamanoPagina.set(s);
    this.paginaActual.set(0);
    this.cargarProductos();
  }

  abrirModalCategoria(): void {
    this.errorModal.set('');
    this.formCat.reset({ nombre: '', padreId: null });
    this.modalCatRef()?.nativeElement.showModal?.();
  }

  cerrarModalCat(): void {
    this.modalCatRef()?.nativeElement.close?.();
  }

  guardarCategoria(): void {
    if (this.formCat.invalid) return;
    const v = this.formCat.getRawValue();
    this.guardando.set(true);
    this.catalogoApi
      .crearCategoria({ nombre: v.nombre.trim(), padreId: v.padreId, activo: true })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarModalCat();
          this.mensajeExito.set('Categoría creada.');
          this.cargarCategorias();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear la categoría.'));
        },
      });
  }

  abrirModalProducto(): void {
    this.errorModal.set('');
    const catId = this.categorias()[0]?.id ?? 0;
    this.formProd.reset({
      nombre: '',
      skuPrincipal: '',
      categoriaId: catId,
      tipo: 'ALMACENABLE',
      unidadMedida: 'UND',
      precioVenta: 0,
      esKit: false,
      ctrlLote: false,
      ctrlSerie: false,
    });
    this.modalProdRef()?.nativeElement.showModal?.();
  }

  cerrarModalProd(): void {
    this.modalProdRef()?.nativeElement.close?.();
  }

  guardarProducto(): void {
    if (this.formProd.invalid) return;
    const v = this.formProd.getRawValue();
    const payload: ProductoRequest = {
      nombre: v.nombre.trim(),
      descripcion: null,
      categoriaId: Number(v.categoriaId),
      unidadMedida: v.unidadMedida.trim().toUpperCase(),
      tipo: v.tipo,
      esKit: v.esKit,
      impuestoId: 1,
      precioVenta: Number(v.precioVenta),
      ctrlLote: v.ctrlLote,
      ctrlSerie: v.ctrlSerie,
      activo: true,
      variantes: [
        {
          sku: v.skuPrincipal.trim().toUpperCase(),
          codigoBarras: null,
          nombreVariante: v.nombre.trim(),
          atributos: null,
          precioVenta: Number(v.precioVenta),
          costoPromedio: 0,
          porDefecto: true,
          activo: true,
        },
      ],
      componentesKit: [],
    };
    this.guardando.set(true);
    this.catalogoApi
      .crearProducto(payload)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarModalProd();
          this.mensajeExito.set('Producto registrado en el catálogo.');
          this.cargarProductos();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear el producto.'));
        },
      });
  }

  abrirModalVariante(p: ProductoItem): void {
    this.productoSeleccionado.set(p);
    this.errorModal.set('');
    this.formVar.reset({ sku: '', codigoBarras: '', nombreVariante: '', precioVenta: p.precioVenta });
    this.modalVarRef()?.nativeElement.showModal?.();
  }

  cerrarModalVar(): void {
    this.modalVarRef()?.nativeElement.close?.();
  }

  guardarVariante(): void {
    const prod = this.productoSeleccionado();
    if (!prod || this.formVar.invalid) return;
    const v = this.formVar.getRawValue();
    this.guardando.set(true);
    this.catalogoApi
      .agregarVariante(prod.id, {
        sku: v.sku.trim().toUpperCase(),
        codigoBarras: v.codigoBarras.trim() || null,
        nombreVariante: v.nombreVariante.trim(),
        atributos: null,
        precioVenta: Number(v.precioVenta),
        costoPromedio: 0,
        porDefecto: false,
        activo: true,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarModalVar();
          this.mensajeExito.set('Variante agregada.');
          this.cargarProductos();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo agregar la variante.'));
        },
      });
  }
}
