import { ComponentRef } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import {
  CAMPOS_BASE_FILTRO_CONTACTO,
  CAMPOS_ORDEN_CONTACTO,
  FiltroRequest,
  PropiedadDefItem,
  VistaGuardadaItem,
} from '../../../core/models/crm.models';
import { FilterBarComponent } from './filter-bar.component';

describe('FilterBarComponent (Motor de Filtros Universal de 3 Niveles)', () => {
  let fixture: ComponentFixture<FilterBarComponent>;
  let component: FilterBarComponent;
  let componentRef: ComponentRef<FilterBarComponent>;

  const propiedadesDemo: readonly PropiedadDefItem[] = [
    {
      id: 1,
      entidadTipo: 'CONTACTO',
      codigo: 'presupuesto_anual',
      etiqueta: 'Presupuesto Anual',
      tipoDato: 'NUMERO',
      obligatorio: false,
      filtrable: true,
      opcionesJson: null,
      activo: true,
    },
    {
      id: 2,
      entidadTipo: 'CONTACTO',
      codigo: 'origen_referencia',
      etiqueta: 'Canal de Referencia',
      tipoDato: 'LISTA',
      obligatorio: false,
      filtrable: true,
      opcionesJson: ['FERIA', 'LINKEDIN', 'WEB'],
      activo: true,
    },
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FilterBarComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(FilterBarComponent);
    component = fixture.componentInstance;
    componentRef = fixture.componentRef;

    componentRef.setInput('entidad', 'CONTACTO');
    componentRef.setInput('camposBase', CAMPOS_BASE_FILTRO_CONTACTO);
    componentRef.setInput('camposOrden', CAMPOS_ORDEN_CONTACTO);
    componentRef.setInput('campoOrdenDefecto', 'apellidos');
    componentRef.setInput('propiedadesPersonalizadas', propiedadesDemo);
    componentRef.setInput('etiquetasDisponibles', [
      { id: 10, nombre: 'Corporativo', color: '#0F766E' },
      { id: 11, nombre: 'Cuenta Clave', color: '#2563EB' },
    ]);
    componentRef.setInput('puedeExportar', true);
    fixture.detectChanges();
  });

  it('debe construir filtros de Nivel 1 y Nivel 2 con fechas UTC, RFM y etiquetas multiseleccion', () => {
    component.nivel1Y2Form.patchValue({
      q: '  Mariana  ',
      cicloVida: 'CLIENTE',
      sortCampo: 'totalComprasMonto',
      sortDir: 'desc',
      creadoDesde: '2026-12-01',
      creadoHasta: '2026-12-10',
      montoMin: '1500',
      segmentoRfm: 'VIP',
      sinActividadDias: '14',
    });
    component.alternarEtiqueta(10);
    component.alternarEtiqueta(11);

    const aplicados: FiltroRequest[] = [];
    component.aplicarFiltro.subscribe((f) => {
      aplicados.push(f);
    });
    component.emitirBusqueda();

    expect(aplicados.length).toBe(1);
    const emitido = aplicados[0];
    expect(emitido.q).toBe('Mariana');
    expect(emitido.cicloVida).toBe('CLIENTE');
    expect(emitido.creadoDesde).toBe('2026-12-01T00:00:00Z');
    expect(emitido.creadoHasta).toBe('2026-12-10T23:59:59Z');
    expect(emitido.montoMin).toBe(1500);
    expect(emitido.segmentoRfm).toBe('VIP');
    expect(emitido.sinActividadDias).toBe(14);
    expect(emitido.etiquetaIds).toEqual([10, 11]);
    expect(emitido.sort).toBe('totalComprasMonto,desc');
  });

  it('debe construir grupos AND/OR anidados de Nivel 3 incluyendo propiedades personalizadas prop:<codigo>', () => {
    const codigosDisponibles = component.todosLosCamposFiltrables().map((c) => c.codigo);
    expect(codigosDisponibles).toContain('prop:presupuesto_anual');
    expect(codigosDisponibles).toContain('prop:origen_referencia');
    expect(component.operadoresParaCampo('prop:presupuesto_anual')).toContain('MAYOR');
    expect(component.operadoresParaCampo('prop:presupuesto_anual')).toContain('ENTRE');
    expect(component.opcionesDeCampo('prop:origen_referencia')).toEqual([
      'FERIA',
      'LINKEDIN',
      'WEB',
    ]);

    component.operadorRaiz.set('AND');
    component.agregarCondicionRaiz();
    const condRaiz = component.condicionesRaiz()[0];
    component.cambiarCampoCondicion(condRaiz, 'prop:presupuesto_anual');
    component.cambiarOperadorCondicion(condRaiz, 'MAYOR');
    component.actualizarValor(condRaiz, '20000');

    component.agregarSubgrupo();
    const sub = component.subgrupos()[0];
    component.cambiarOperadorSubgrupo(sub, 'OR');
    const condSub1 = sub.condiciones[0];
    component.cambiarCampoCondicion(condSub1, 'prop:origen_referencia');
    component.cambiarOperadorCondicion(condSub1, 'EN_LISTA');
    component.actualizarValoresTexto(condSub1, 'FERIA, LINKEDIN');

    const construido = component.construirFiltroActual(0);
    expect(construido).not.toBeNull();
    expect(construido!.grupoAvanzado).toEqual({
      operadorLogico: 'AND',
      condiciones: [
        {
          campo: 'prop:presupuesto_anual',
          operador: 'MAYOR',
          valor: '20000',
          valorHasta: null,
          valores: null,
        },
      ],
      grupos: [
        {
          operadorLogico: 'OR',
          condiciones: [
            {
              campo: 'prop:origen_referencia',
              operador: 'EN_LISTA',
              valor: null,
              valorHasta: null,
              valores: ['FERIA', 'LINKEDIN'],
            },
          ],
          grupos: [],
        },
      ],
    });
  });

  it('debe cargar vistas guardadas, emitir guardado de vista y exportacion CSV', () => {
    const vistaMock: VistaGuardadaItem = {
      id: 77,
      usuarioId: 1,
      usuarioUsername: 'admin',
      entidad: 'CONTACTO',
      nombre: 'SQL Alto Valor',
      compartida: true,
      fechaActualizacion: '2026-12-10T10:00:00Z',
      filtro: {
        q: 'Roberto',
        cicloVida: 'SQL',
        etiquetaIds: [10],
        grupoAvanzado: {
          operadorLogico: 'AND',
          condiciones: [
            {
              campo: 'prop:presupuesto_anual',
              operador: 'ENTRE',
              valor: '10000',
              valorHasta: '50000',
              valores: null,
            },
          ],
          grupos: [],
        },
        sort: 'apellidos,asc',
      },
    };

    const aplicados: FiltroRequest[] = [];
    component.aplicarFiltro.subscribe((f) => {
      aplicados.push(f);
    });

    component.seleccionarVistaGuardada(vistaMock);
    expect(component.vistaActivaId()).toBe(77);
    expect(aplicados.length).toBe(1);
    expect(aplicados[0].q).toBe('Roberto');
    expect(aplicados[0].grupoAvanzado?.condiciones[0].valorHasta).toBe('50000');

    const exportados: FiltroRequest[] = [];
    component.exportarCsv.subscribe((f) => {
      exportados.push(f);
    });
    component.emitirExportacionCsv();
    expect(exportados.length).toBe(1);
    expect(exportados[0].cicloVida).toBe('SQL');
  });
});
