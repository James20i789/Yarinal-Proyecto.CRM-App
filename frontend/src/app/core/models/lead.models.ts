import { CicloVidaCrm, GrupoCondicionDto } from './crm.models';

export type FuenteLead =
  | 'WEB'
  | 'WHATSAPP'
  | 'REFERIDO'
  | 'REDES'
  | 'EVENTO'
  | 'IMPORTACION'
  | 'MANUAL';

export type EstadoLead = 'NUEVO' | 'CONTACTADO' | 'CALIFICADO' | 'DESCARTADO' | 'CONVERTIDO';

export type CriterioScoringLead =
  | 'TIENE_EMAIL'
  | 'TIENE_TELEFONO'
  | 'TIENE_EMPRESA'
  | 'TIENE_CARGO'
  | 'FUENTE_ES'
  | 'UTM_CAMPAIGN_PRESENTE'
  | 'INACTIVO_DIAS';

export const FUENTES_LEAD: readonly FuenteLead[] = [
  'WEB',
  'WHATSAPP',
  'REFERIDO',
  'REDES',
  'EVENTO',
  'IMPORTACION',
  'MANUAL',
];

export const ESTADOS_LEAD: readonly EstadoLead[] = [
  'NUEVO',
  'CONTACTADO',
  'CALIFICADO',
  'DESCARTADO',
  'CONVERTIDO',
];

export const CRITERIOS_SCORING_LEAD: readonly CriterioScoringLead[] = [
  'TIENE_EMAIL',
  'TIENE_TELEFONO',
  'TIENE_EMPRESA',
  'TIENE_CARGO',
  'FUENTE_ES',
  'UTM_CAMPAIGN_PRESENTE',
  'INACTIVO_DIAS',
];

export function transicionesManualesPermitidas(estadoActual: EstadoLead): readonly EstadoLead[] {
  switch (estadoActual) {
    case 'NUEVO':
      return ['CONTACTADO', 'CALIFICADO', 'DESCARTADO'];
    case 'CONTACTADO':
      return ['CALIFICADO', 'DESCARTADO'];
    case 'CALIFICADO':
      return ['DESCARTADO'];
    case 'DESCARTADO':
      return ['NUEVO'];
    case 'CONVERTIDO':
      return [];
  }
}

export function varianteEstadoLead(
  estado: EstadoLead
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'CONVERTIDO':
      return 'exito';
    case 'CALIFICADO':
      return 'info';
    case 'CONTACTADO':
    case 'NUEVO':
      return 'alerta';
    case 'DESCARTADO':
      return 'error';
  }
}

export interface LeadItem {
  readonly id: number;
  readonly nombres: string;
  readonly apellidos: string;
  readonly nombreCompleto: string;
  readonly email: string | null;
  readonly telefono: string | null;
  readonly empresaNombre: string | null;
  readonly empresaRuc: string | null;
  readonly cargo: string | null;
  readonly fuente: FuenteLead;
  readonly utmSource: string | null;
  readonly utmMedium: string | null;
  readonly utmCampaign: string | null;
  readonly estado: EstadoLead;
  readonly motivoDescarte: string | null;
  readonly score: number;
  readonly propietarioId: number | null;
  readonly propietarioNombre: string | null;
  readonly equipoId: number | null;
  readonly equipoNombre: string | null;
  readonly notas: string | null;
  readonly ultimaActividadEn: string | null;
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly oportunidadId: number | null;
  readonly archivado: boolean;
  readonly fechaCreacion: string;
  readonly fechaActualizacion: string;
}

export interface LeadRequest {
  readonly nombres: string;
  readonly apellidos: string;
  readonly email: string | null;
  readonly telefono: string | null;
  readonly empresaNombre: string | null;
  readonly empresaRuc: string | null;
  readonly cargo: string | null;
  readonly fuente: FuenteLead;
  readonly utmSource: string | null;
  readonly utmMedium: string | null;
  readonly utmCampaign: string | null;
  readonly propietarioId: number | null;
  readonly equipoId: number | null;
  readonly asignarRoundRobin: boolean;
  readonly notas: string | null;
}

export interface LeadPublicoRequest {
  readonly nombres: string;
  readonly apellidos: string;
  readonly email: string | null;
  readonly telefono: string | null;
  readonly empresaNombre: string | null;
  readonly cargo: string | null;
  readonly utmSource: string | null;
  readonly utmMedium: string | null;
  readonly utmCampaign: string | null;
  readonly notas: string | null;
  readonly equipoId: number | null;
  readonly sitioWebOculto: string | null;
}

export interface LeadPublicoResponse {
  readonly referenciaId: number;
  readonly mensaje: string;
  readonly recibidoEnUtc: string;
}

export interface FiltroLeadRequest {
  readonly q?: string | null;
  readonly estado?: EstadoLead | null;
  readonly fuente?: FuenteLead | null;
  readonly utmSource?: string | null;
  readonly utmCampaign?: string | null;
  readonly scoreMin?: number | null;
  readonly scoreMax?: number | null;
  readonly propietarioId?: number | null;
  readonly equipoId?: number | null;
  readonly creadoDesde?: string | null;
  readonly creadoHasta?: string | null;
  readonly creadoUltimosDias?: number | null;
  readonly sinActividadDias?: number | null;
  readonly archivado?: boolean | null;
  readonly grupoAvanzado?: GrupoCondicionDto | null;
  readonly page?: number | null;
  readonly size?: number | null;
  readonly sort?: string | null;
}

export interface CambioEstadoLeadRequest {
  readonly estado: EstadoLead;
  readonly motivo?: string | null;
}

export interface AsignacionLeadRequest {
  readonly propietarioId: number | null;
  readonly equipoId: number | null;
}

export interface ConversionLeadRequest {
  readonly crearEmpresa: boolean;
  readonly empresaExistenteId: number | null;
  readonly empresaRazonSocial: string | null;
  readonly empresaRuc: string | null;
  readonly empresaRubro: string | null;
  readonly rolEnEmpresa: string | null;
  readonly contactoExistenteId: number | null;
  readonly cicloVidaContacto: CicloVidaCrm;
  readonly notasConversion: string | null;
}

export interface ConversionLeadResponse {
  readonly lead: LeadItem;
  readonly contactoId: number;
  readonly empresaId: number | null;
  readonly contactoCreado: boolean;
  readonly empresaCreada: boolean;
}

export interface EstadoHistorialItem {
  readonly id: number;
  readonly entidadTipo: string;
  readonly entidadId: number;
  readonly estadoAnterior: string | null;
  readonly estadoNuevo: string;
  readonly motivo: string | null;
  readonly usuarioId: number | null;
  readonly username: string | null;
  readonly fechaCambio: string;
}

export interface ReglaScoringLeadItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly criterio: CriterioScoringLead;
  readonly valorCriterio: string | null;
  readonly puntos: number;
  readonly activo: boolean;
  readonly fechaActualizacion: string;
}

export interface ReglaScoringLeadRequest {
  readonly codigo: string;
  readonly nombre: string;
  readonly criterio: CriterioScoringLead;
  readonly valorCriterio: string | null;
  readonly puntos: number;
  readonly activo: boolean;
}

export interface ImportacionCsvLeadRequest {
  readonly contenidoCsv: string;
  readonly delimitador: string | null;
  readonly mapeoColumnas: Readonly<Record<string, string>>;
  readonly fuentePorDefecto: FuenteLead;
  readonly equipoId: number | null;
  readonly asignarRoundRobin: boolean;
  readonly omitirDuplicados: boolean;
}

export interface FilaImportacionLead {
  readonly numeroFila: number;
  readonly estado: 'VALIDA' | 'CREADA' | 'DUPLICADO' | 'ERROR';
  readonly nombres: string | null;
  readonly apellidos: string | null;
  readonly email: string | null;
  readonly telefono: string | null;
  readonly leadId: number | null;
  readonly detalle: string;
}

export interface ImportacionCsvLeadResponse {
  readonly soloVistaPrevia: boolean;
  readonly cabecerasDetectadas: readonly string[];
  readonly totalFilas: number;
  readonly validasOCreadas: number;
  readonly duplicados: number;
  readonly errores: number;
  readonly filas: readonly FilaImportacionLead[];
}
