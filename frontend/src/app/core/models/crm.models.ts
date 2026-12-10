export type CicloVidaCrm =
  | 'SUSCRIPTOR'
  | 'LEAD'
  | 'MQL'
  | 'SQL'
  | 'OPORTUNIDAD'
  | 'CLIENTE'
  | 'EVANGELISTA'
  | 'INACTIVO';

export type SegmentoRfm = 'NUEVO' | 'FRECUENTE' | 'VIP' | 'EN_RIESGO' | 'INACTIVO';

export type TamanoEmpresa = 'MICRO' | 'PEQUENA' | 'MEDIANA' | 'GRANDE' | 'CORPORATIVA';

export type CanalPreferido = 'EMAIL' | 'TELEFONO' | 'WHATSAPP' | 'PRESENCIAL';

export type TipoDocumentoIdentidad = 'DNI' | 'RUC' | 'CE' | 'PASAPORTE' | 'OTRO';

export type EntidadPersonalizable = 'CONTACTO' | 'EMPRESA';

export type TipoDatoPropiedad = 'TEXTO' | 'NUMERO' | 'FECHA' | 'LISTA' | 'BOOLEANO';

export type TipoActividad =
  | 'NOTA'
  | 'LLAMADA'
  | 'REUNION'
  | 'CORREO'
  | 'CAMBIO_ETAPA'
  | 'CAMBIO_ESTADO'
  | 'FUSION'
  | 'CONSENTIMIENTO'
  | 'SISTEMA';

export type EntidadActividad =
  | 'CONTACTO'
  | 'EMPRESA'
  | 'LEAD'
  | 'OPORTUNIDAD'
  | 'PEDIDO'
  | 'TICKET';

export type OperadorLogicoFiltro = 'AND' | 'OR';

export type OperadorFiltro =
  | 'IGUAL'
  | 'DISTINTO'
  | 'CONTIENE'
  | 'EMPIEZA_CON'
  | 'MAYOR'
  | 'MENOR'
  | 'ENTRE'
  | 'ES_NULO'
  | 'NO_ES_NULO'
  | 'EN_LISTA'
  | 'ULTIMOS_N_DIAS';

export type TipoCampoFiltro =
  | 'TEXTO'
  | 'NUMERO_ENTERO'
  | 'DECIMAL'
  | 'BOOLEANO'
  | 'FECHA_LOCAL'
  | 'INSTANTE_UTC'
  | 'ENUM';

export const ETAPAS_CICLO_VIDA: readonly CicloVidaCrm[] = [
  'SUSCRIPTOR',
  'LEAD',
  'MQL',
  'SQL',
  'OPORTUNIDAD',
  'CLIENTE',
  'EVANGELISTA',
  'INACTIVO',
];

export const SEGMENTOS_RFM: readonly SegmentoRfm[] = [
  'NUEVO',
  'FRECUENTE',
  'VIP',
  'EN_RIESGO',
  'INACTIVO',
];

export const TAMANOS_EMPRESA: readonly TamanoEmpresa[] = [
  'MICRO',
  'PEQUENA',
  'MEDIANA',
  'GRANDE',
  'CORPORATIVA',
];

export const CANALES_PREFERIDOS: readonly CanalPreferido[] = [
  'EMAIL',
  'TELEFONO',
  'WHATSAPP',
  'PRESENCIAL',
];

export const TIPOS_DOC_IDENTIDAD: readonly TipoDocumentoIdentidad[] = [
  'DNI',
  'RUC',
  'CE',
  'PASAPORTE',
  'OTRO',
];

export const TIPOS_DATO_PROPIEDAD: readonly TipoDatoPropiedad[] = [
  'TEXTO',
  'NUMERO',
  'FECHA',
  'LISTA',
  'BOOLEANO',
];

export const ETIQUETAS_OPERADOR_FILTRO: Readonly<Record<OperadorFiltro, string>> = {
  IGUAL: 'Es igual a (=)',
  DISTINTO: 'Es distinto de (≠)',
  CONTIENE: 'Contiene',
  EMPIEZA_CON: 'Empieza con',
  MAYOR: 'Mayor que (>)',
  MENOR: 'Menor que (<)',
  ENTRE: 'Entre (rango)',
  ES_NULO: 'Está vacío (es nulo)',
  NO_ES_NULO: 'Tiene valor (no es nulo)',
  EN_LISTA: 'Está en lista (a, b, c)',
  ULTIMOS_N_DIAS: 'En los últimos N días',
};

export const OPERADORES_POR_TIPO_CAMPO: Readonly<
  Record<TipoCampoFiltro, readonly OperadorFiltro[]>
> = {
  TEXTO: [
    'IGUAL',
    'DISTINTO',
    'CONTIENE',
    'EMPIEZA_CON',
    'ES_NULO',
    'NO_ES_NULO',
    'EN_LISTA',
  ],
  NUMERO_ENTERO: [
    'IGUAL',
    'DISTINTO',
    'MAYOR',
    'MENOR',
    'ENTRE',
    'ES_NULO',
    'NO_ES_NULO',
    'EN_LISTA',
  ],
  DECIMAL: ['IGUAL', 'DISTINTO', 'MAYOR', 'MENOR', 'ENTRE', 'ES_NULO', 'NO_ES_NULO'],
  BOOLEANO: ['IGUAL', 'DISTINTO', 'ES_NULO', 'NO_ES_NULO'],
  FECHA_LOCAL: [
    'IGUAL',
    'DISTINTO',
    'MAYOR',
    'MENOR',
    'ENTRE',
    'ES_NULO',
    'NO_ES_NULO',
    'ULTIMOS_N_DIAS',
  ],
  INSTANTE_UTC: [
    'IGUAL',
    'DISTINTO',
    'MAYOR',
    'MENOR',
    'ENTRE',
    'ES_NULO',
    'NO_ES_NULO',
    'ULTIMOS_N_DIAS',
  ],
  ENUM: ['IGUAL', 'DISTINTO', 'ES_NULO', 'NO_ES_NULO', 'EN_LISTA'],
};

export interface DefinicionCampoFiltrable {
  readonly codigo: string;
  readonly etiqueta: string;
  readonly tipo: TipoCampoFiltro;
  readonly opciones?: readonly string[];
  readonly esPropiedadPersonalizada?: boolean;
}

export interface OpcionOrdenamiento {
  readonly campo: string;
  readonly etiqueta: string;
}

export const CAMPOS_BASE_FILTRO_CONTACTO: readonly DefinicionCampoFiltrable[] = [
  { codigo: 'nombres', etiqueta: 'Nombres', tipo: 'TEXTO' },
  { codigo: 'apellidos', etiqueta: 'Apellidos', tipo: 'TEXTO' },
  {
    codigo: 'tipoDoc',
    etiqueta: 'Tipo de documento',
    tipo: 'ENUM',
    opciones: TIPOS_DOC_IDENTIDAD,
  },
  { codigo: 'numDoc', etiqueta: 'Número de documento', tipo: 'TEXTO' },
  { codigo: 'cargo', etiqueta: 'Cargo', tipo: 'TEXTO' },
  { codigo: 'fechaNacimiento', etiqueta: 'Fecha de nacimiento', tipo: 'FECHA_LOCAL' },
  {
    codigo: 'canalPreferido',
    etiqueta: 'Canal preferido',
    tipo: 'ENUM',
    opciones: CANALES_PREFERIDOS,
  },
  { codigo: 'cicloVida', etiqueta: 'Ciclo de vida', tipo: 'ENUM', opciones: ETAPAS_CICLO_VIDA },
  { codigo: 'segmentoRfm', etiqueta: 'Segmento RFM', tipo: 'ENUM', opciones: SEGMENTOS_RFM },
  { codigo: 'propietarioId', etiqueta: 'ID de propietario', tipo: 'NUMERO_ENTERO' },
  { codigo: 'totalComprasCant', etiqueta: 'Cantidad de compras', tipo: 'NUMERO_ENTERO' },
  { codigo: 'totalComprasMonto', etiqueta: 'Monto acumulado (PEN)', tipo: 'DECIMAL' },
  { codigo: 'anonimizado', etiqueta: 'Anonimizado (Ley 29733)', tipo: 'BOOLEANO' },
  { codigo: 'archivado', etiqueta: 'Archivado', tipo: 'BOOLEANO' },
  { codigo: 'fechaCreacion', etiqueta: 'Fecha de creación (UTC)', tipo: 'INSTANTE_UTC' },
  { codigo: 'ultimaActividadEn', etiqueta: 'Última actividad (UTC)', tipo: 'INSTANTE_UTC' },
  { codigo: 'ultimaCompraEn', etiqueta: 'Última compra (UTC)', tipo: 'INSTANTE_UTC' },
];

export const CAMPOS_ORDEN_CONTACTO: readonly OpcionOrdenamiento[] = [
  { campo: 'apellidos', etiqueta: 'Apellidos' },
  { campo: 'nombres', etiqueta: 'Nombres' },
  { campo: 'cicloVida', etiqueta: 'Ciclo de vida' },
  { campo: 'segmentoRfm', etiqueta: 'Segmento RFM' },
  { campo: 'totalComprasMonto', etiqueta: 'Monto de compras' },
  { campo: 'ultimaActividadEn', etiqueta: 'Última actividad' },
  { campo: 'fechaCreacion', etiqueta: 'Fecha de creación' },
  { campo: 'id', etiqueta: 'ID' },
];

export const CAMPOS_BASE_FILTRO_EMPRESA: readonly DefinicionCampoFiltrable[] = [
  { codigo: 'razonSocial', etiqueta: 'Razón social', tipo: 'TEXTO' },
  { codigo: 'nombreComercial', etiqueta: 'Nombre comercial', tipo: 'TEXTO' },
  { codigo: 'ruc', etiqueta: 'RUC / ID fiscal', tipo: 'TEXTO' },
  { codigo: 'rubro', etiqueta: 'Rubro / Sector', tipo: 'TEXTO' },
  { codigo: 'tamano', etiqueta: 'Tamaño de empresa', tipo: 'ENUM', opciones: TAMANOS_EMPRESA },
  { codigo: 'sitioWeb', etiqueta: 'Sitio web', tipo: 'TEXTO' },
  { codigo: 'email', etiqueta: 'Correo corporativo', tipo: 'TEXTO' },
  { codigo: 'telefono', etiqueta: 'Teléfono corporativo', tipo: 'TEXTO' },
  { codigo: 'matrizId', etiqueta: 'ID Empresa matriz', tipo: 'NUMERO_ENTERO' },
  { codigo: 'propietarioId', etiqueta: 'ID de propietario', tipo: 'NUMERO_ENTERO' },
  { codigo: 'cicloVida', etiqueta: 'Ciclo de vida', tipo: 'ENUM', opciones: ETAPAS_CICLO_VIDA },
  { codigo: 'archivado', etiqueta: 'Archivado', tipo: 'BOOLEANO' },
  { codigo: 'fechaCreacion', etiqueta: 'Fecha de creación (UTC)', tipo: 'INSTANTE_UTC' },
  { codigo: 'ultimaActividadEn', etiqueta: 'Última actividad (UTC)', tipo: 'INSTANTE_UTC' },
];

export const CAMPOS_ORDEN_EMPRESA: readonly OpcionOrdenamiento[] = [
  { campo: 'razonSocial', etiqueta: 'Razón social' },
  { campo: 'ruc', etiqueta: 'RUC' },
  { campo: 'rubro', etiqueta: 'Rubro' },
  { campo: 'tamano', etiqueta: 'Tamaño' },
  { campo: 'cicloVida', etiqueta: 'Ciclo de vida' },
  { campo: 'ultimaActividadEn', etiqueta: 'Última actividad' },
  { campo: 'fechaCreacion', etiqueta: 'Fecha de creación' },
  { campo: 'id', etiqueta: 'ID' },
];

export function mapearPropiedadACampoFiltrable(
  prop: PropiedadDefItem
): DefinicionCampoFiltrable {
  let tipo: TipoCampoFiltro = 'TEXTO';
  if (prop.tipoDato === 'NUMERO') {
    tipo = 'DECIMAL';
  } else if (prop.tipoDato === 'FECHA') {
    tipo = 'FECHA_LOCAL';
  } else if (prop.tipoDato === 'BOOLEANO') {
    tipo = 'BOOLEANO';
  }
  return {
    codigo: `prop:${prop.codigo}`,
    etiqueta: `${prop.etiqueta} (personalizada)`,
    tipo,
    opciones: prop.tipoDato === 'LISTA' ? (prop.opcionesJson ?? []) : undefined,
    esPropiedadPersonalizada: true,
  };
}

export interface CondicionFiltroDto {
  readonly campo: string;
  readonly operador: OperadorFiltro;
  readonly valor?: string | null;
  readonly valorHasta?: string | null;
  readonly valores?: readonly string[] | null;
}

export interface GrupoCondicionDto {
  readonly operadorLogico: OperadorLogicoFiltro;
  readonly condiciones: readonly CondicionFiltroDto[];
  readonly grupos: readonly GrupoCondicionDto[];
}

export interface FiltroRequest {
  readonly q?: string | null;
  readonly cicloVida?: CicloVidaCrm | null;
  readonly creadoDesde?: string | null;
  readonly creadoHasta?: string | null;
  readonly montoMin?: number | null;
  readonly montoMax?: number | null;
  readonly propietarioId?: number | null;
  readonly equipoId?: number | null;
  readonly etiquetaIds?: readonly number[] | null;
  readonly segmentoRfm?: SegmentoRfm | null;
  readonly tamanoEmpresa?: TamanoEmpresa | null;
  readonly archivado?: boolean | null;
  readonly creadoUltimosDias?: number | null;
  readonly sinActividadDias?: number | null;
  readonly grupoAvanzado?: GrupoCondicionDto | null;
  readonly page?: number | null;
  readonly size?: number | null;
  readonly sort?: string | null;
}

export interface EtiquetaItem {
  readonly id: number;
  readonly nombre: string;
  readonly color: string;
}

export interface EtiquetaRequest {
  readonly nombre: string;
  readonly color: string;
}

export interface PropiedadDefItem {
  readonly id: number;
  readonly entidadTipo: EntidadPersonalizable;
  readonly codigo: string;
  readonly etiqueta: string;
  readonly tipoDato: TipoDatoPropiedad;
  readonly obligatorio: boolean;
  readonly filtrable: boolean;
  readonly opcionesJson: readonly string[] | null;
  readonly activo: boolean;
}

export interface PropiedadDefRequest {
  readonly entidadTipo: EntidadPersonalizable;
  readonly codigo: string;
  readonly etiqueta: string;
  readonly tipoDato: TipoDatoPropiedad;
  readonly obligatorio: boolean;
  readonly filtrable: boolean;
  readonly opcionesJson: readonly string[] | null;
  readonly activo: boolean;
}

export interface EmailContactoItem {
  readonly id?: number;
  readonly email: string;
  readonly principal: boolean;
}

export interface TelefonoContactoItem {
  readonly id?: number;
  readonly telefono: string;
  readonly etiqueta: string | null;
  readonly principal: boolean;
}

export interface DireccionItem {
  readonly id?: number;
  readonly tipo: string;
  readonly linea: string;
  readonly ciudad: string | null;
  readonly region: string | null;
  readonly pais: string;
  readonly codigoPostal: string | null;
  readonly principal: boolean;
}

export interface ContactoEmpresaVinculo {
  readonly empresaId: number;
  readonly empresaRazonSocial: string;
  readonly empresaRuc: string | null;
  readonly rol: string;
  readonly principal: boolean;
  readonly fechaVinculo: string;
}

export interface ContactoEmpresaItemRequest {
  readonly empresaId: number;
  readonly rol: string;
  readonly principal: boolean;
}

export interface ContactoItem {
  readonly id: number;
  readonly nombres: string;
  readonly apellidos: string;
  readonly nombreCompleto: string;
  readonly tipoDoc: TipoDocumentoIdentidad | null;
  readonly numDoc: string | null;
  readonly cargo: string | null;
  readonly fechaNacimiento: string | null;
  readonly canalPreferido: CanalPreferido;
  readonly cicloVida: CicloVidaCrm;
  readonly segmentoRfm: SegmentoRfm;
  readonly propietarioId: number | null;
  readonly propietarioNombre: string | null;
  readonly notas: string | null;
  readonly emailPrincipal: string | null;
  readonly telefonoPrincipal: string | null;
  readonly emails: readonly EmailContactoItem[];
  readonly telefonos: readonly TelefonoContactoItem[];
  readonly direcciones: readonly DireccionItem[];
  readonly empresas: readonly ContactoEmpresaVinculo[];
  readonly etiquetas: readonly EtiquetaItem[];
  readonly propiedadesPersonalizadas: Readonly<Record<string, string>>;
  readonly ultimaActividadEn: string | null;
  readonly ultimaCompraEn: string | null;
  readonly totalComprasCant: number;
  readonly totalComprasMonto: number;
  readonly anonimizado: boolean;
  readonly archivado: boolean;
  readonly fechaCreacion: string;
  readonly fechaActualizacion: string;
}

export interface ContactoRequest {
  readonly nombres: string;
  readonly apellidos: string;
  readonly tipoDoc: TipoDocumentoIdentidad | null;
  readonly numDoc: string | null;
  readonly cargo: string | null;
  readonly fechaNacimiento: string | null;
  readonly canalPreferido: CanalPreferido;
  readonly cicloVida: CicloVidaCrm;
  readonly propietarioId: number | null;
  readonly notas: string | null;
  readonly emails: readonly EmailContactoItem[];
  readonly telefonos: readonly TelefonoContactoItem[];
  readonly direcciones: readonly DireccionItem[];
  readonly empresas: readonly ContactoEmpresaItemRequest[];
  readonly etiquetaIds: readonly number[];
  readonly propiedadesPersonalizadas: Readonly<Record<string, string>>;
}

export interface EmpresaItem {
  readonly id: number;
  readonly razonSocial: string;
  readonly nombreComercial: string | null;
  readonly ruc: string | null;
  readonly rubro: string | null;
  readonly tamano: TamanoEmpresa | null;
  readonly sitioWeb: string | null;
  readonly telefono: string | null;
  readonly email: string | null;
  readonly matrizId: number | null;
  readonly matrizRazonSocial: string | null;
  readonly propietarioId: number | null;
  readonly propietarioNombre: string | null;
  readonly cicloVida: CicloVidaCrm;
  readonly notas: string | null;
  readonly direcciones: readonly DireccionItem[];
  readonly etiquetas: readonly EtiquetaItem[];
  readonly propiedadesPersonalizadas: Readonly<Record<string, string>>;
  readonly ultimaActividadEn: string | null;
  readonly archivado: boolean;
  readonly fechaCreacion: string;
  readonly fechaActualizacion: string;
}

export interface EmpresaRequest {
  readonly razonSocial: string;
  readonly nombreComercial: string | null;
  readonly ruc: string | null;
  readonly rubro: string | null;
  readonly tamano: TamanoEmpresa | null;
  readonly sitioWeb: string | null;
  readonly telefono: string | null;
  readonly email: string | null;
  readonly matrizId: number | null;
  readonly propietarioId: number | null;
  readonly cicloVida: CicloVidaCrm;
  readonly notas: string | null;
  readonly direcciones: readonly DireccionItem[];
  readonly etiquetaIds: readonly number[];
  readonly propiedadesPersonalizadas: Readonly<Record<string, string>>;
}

export interface EmpresaResumenItem {
  readonly id: number;
  readonly razonSocial: string;
  readonly ruc: string | null;
  readonly tamano: TamanoEmpresa | null;
  readonly cicloVida: CicloVidaCrm;
}

export interface EmpresaContactoVinculo {
  readonly contactoId: number;
  readonly nombreCompleto: string;
  readonly cargo: string | null;
  readonly emailPrincipal: string | null;
  readonly rol: string;
  readonly principal: boolean;
  readonly fechaVinculo: string;
}

export interface ConsentimientoItem {
  readonly id: number;
  readonly finalidad: string;
  readonly otorgado: boolean;
  readonly canal: string;
  readonly evidencia: string | null;
  readonly fecha: string;
  readonly registradoPor: number | null;
}

export interface ConsentimientoRequest {
  readonly finalidad: string;
  readonly otorgado: boolean;
  readonly canal: string;
  readonly evidencia: string | null;
}

export interface ResumenOperativo360 {
  readonly totalComprasCantidad: number;
  readonly totalComprasMonto: number;
  readonly ultimaCompraEn: string | null;
  readonly oportunidadesAbiertas: number;
  readonly montoOportunidadesAbiertas: number;
  readonly ticketsAbiertos: number;
}

export interface ActividadTimelineItem {
  readonly id: number;
  readonly tipo: TipoActividad;
  readonly entidadTipo: EntidadActividad;
  readonly entidadId: number;
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly resumen: string;
  readonly detalle: string | null;
  readonly metadata: Readonly<Record<string, unknown>> | null;
  readonly usuarioId: number | null;
  readonly username: string | null;
  readonly fechaEvento: string;
}

export interface ContactoFicha360 {
  readonly contacto: ContactoItem;
  readonly consentimientosVigentes: readonly ConsentimientoItem[];
  readonly resumenOperativo: ResumenOperativo360;
  readonly lineaTiempoReciente: readonly ActividadTimelineItem[];
}

export interface EmpresaFicha360 {
  readonly empresa: EmpresaItem;
  readonly sucursales: readonly EmpresaResumenItem[];
  readonly contactosVinculados: readonly EmpresaContactoVinculo[];
  readonly resumenOperativo: ResumenOperativo360;
  readonly lineaTiempoReciente: readonly ActividadTimelineItem[];
}

export interface DuplicadoCandidato {
  readonly id: number;
  readonly identificadorPrincipal: string;
  readonly descripcion: string;
  readonly motivosCoincidencia: readonly string[];
}

export interface CambioCicloVidaRequest {
  readonly cicloVida: CicloVidaCrm;
  readonly motivo?: string | null;
}

export interface FusionRegistroRequest {
  readonly secundarioId: number;
  readonly motivo?: string | null;
}

export interface NotaTimelineRequest {
  readonly resumen: string;
  readonly detalle?: string | null;
}

export interface VistaGuardadaItem {
  readonly id: number;
  readonly usuarioId: number;
  readonly usuarioUsername: string;
  readonly entidad: EntidadPersonalizable;
  readonly nombre: string;
  readonly filtro: FiltroRequest;
  readonly compartida: boolean;
  readonly fechaActualizacion: string;
}

export interface VistaGuardadaRequest {
  readonly entidad: EntidadPersonalizable;
  readonly nombre: string;
  readonly filtro: FiltroRequest;
  readonly compartida: boolean;
}

export interface SegmentoItem {
  readonly id: number;
  readonly entidad: EntidadPersonalizable;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly filtro: FiltroRequest;
  readonly totalMiembros: number;
  readonly ultimoCalculo: string | null;
  readonly activo: boolean;
  readonly fechaActualizacion: string;
}

export interface SegmentoRequest {
  readonly entidad: EntidadPersonalizable;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly filtro: FiltroRequest;
  readonly activo: boolean;
}

export function varianteCicloVida(
  etapa: CicloVidaCrm
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (etapa) {
    case 'CLIENTE':
    case 'EVANGELISTA':
      return 'exito';
    case 'OPORTUNIDAD':
    case 'SQL':
      return 'info';
    case 'MQL':
    case 'LEAD':
      return 'alerta';
    case 'INACTIVO':
      return 'error';
    default:
      return 'neutro';
  }
}

export function varianteRfm(
  segmento: SegmentoRfm
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (segmento) {
    case 'VIP':
      return 'exito';
    case 'FRECUENTE':
      return 'info';
    case 'EN_RIESGO':
      return 'alerta';
    case 'INACTIVO':
      return 'error';
    default:
      return 'neutro';
  }
}

export function descargarBlobCsv(blob: Blob, nombreArchivo: string): void {
  if (typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') {
    return;
  }
  const url = URL.createObjectURL(blob);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombreArchivo;
  document.body.appendChild(enlace);
  enlace.click();
  document.body.removeChild(enlace);
  URL.revokeObjectURL(url);
}
