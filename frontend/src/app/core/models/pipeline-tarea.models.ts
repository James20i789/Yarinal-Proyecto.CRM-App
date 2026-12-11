import { EntidadActividad } from './crm.models';

export type TipoEtapaPipeline = 'ABIERTA' | 'GANADA' | 'PERDIDA';
export type EstadoOportunidad = 'ABIERTA' | 'GANADA' | 'PERDIDA';
export type TipoMotivoCierre = 'GANADA' | 'PERDIDA';
export type TipoTarea = 'LLAMADA' | 'REUNION' | 'CORREO' | 'SEGUIMIENTO' | 'DEMO' | 'OTRO';
export type PrioridadTarea = 'BAJA' | 'MEDIA' | 'ALTA' | 'URGENTE';
export type EstadoTarea = 'PENDIENTE' | 'EN_PROGRESO' | 'COMPLETADA' | 'CANCELADA';

export const ESTADOS_OPORTUNIDAD: readonly EstadoOportunidad[] = ['ABIERTA', 'GANADA', 'PERDIDA'];
export const TIPOS_TAREA: readonly TipoTarea[] = [
  'LLAMADA',
  'REUNION',
  'CORREO',
  'SEGUIMIENTO',
  'DEMO',
  'OTRO',
];
export const PRIORIDADES_TAREA: readonly PrioridadTarea[] = ['BAJA', 'MEDIA', 'ALTA', 'URGENTE'];
export const ESTADOS_TAREA: readonly EstadoTarea[] = [
  'PENDIENTE',
  'EN_PROGRESO',
  'COMPLETADA',
  'CANCELADA',
];

export function varianteEstadoOportunidad(
  estado: EstadoOportunidad
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'GANADA':
      return 'exito';
    case 'PERDIDA':
      return 'error';
    case 'ABIERTA':
      return 'info';
  }
}

export function variantePrioridadTarea(
  prioridad: PrioridadTarea
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (prioridad) {
    case 'URGENTE':
      return 'error';
    case 'ALTA':
      return 'alerta';
    case 'MEDIA':
      return 'info';
    case 'BAJA':
      return 'neutro';
  }
}

export function varianteEstadoTarea(
  estado: EstadoTarea
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'COMPLETADA':
      return 'exito';
    case 'EN_PROGRESO':
      return 'info';
    case 'PENDIENTE':
      return 'alerta';
    case 'CANCELADA':
      return 'neutro';
  }
}

export interface EtapaPipelineItem {
  readonly id: number;
  readonly pipelineId: number;
  readonly nombre: string;
  readonly orden: number;
  readonly probabilidad: number;
  readonly tipo: TipoEtapaPipeline;
  readonly color: string | null;
  readonly camposObligatorios: readonly string[];
  readonly activo: boolean;
}

export interface PipelineItem {
  readonly id: number;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly porDefecto: boolean;
  readonly activo: boolean;
  readonly etapas: readonly EtapaPipelineItem[];
  readonly fechaActualizacion: string;
}

export interface MotivoCierreItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly tipo: TipoMotivoCierre;
  readonly activo: boolean;
}

export interface OportunidadItem {
  readonly id: number;
  readonly nombre: string;
  readonly pipelineId: number;
  readonly pipelineNombre: string;
  readonly etapaId: number;
  readonly etapaNombre: string;
  readonly etapaOrden: number;
  readonly contactoId: number | null;
  readonly contactoNombre: string | null;
  readonly empresaId: number | null;
  readonly empresaRazonSocial: string | null;
  readonly leadOrigenId: number | null;
  readonly monto: number;
  readonly moneda: string;
  readonly probabilidad: number;
  readonly montoPonderado: number;
  readonly fechaCierreEsp: string | null;
  readonly fechaCierreReal: string | null;
  readonly estado: EstadoOportunidad;
  readonly motivoCierreId: number | null;
  readonly motivoCierreNombre: string | null;
  readonly motivoCierreDetalle: string | null;
  readonly propietarioId: number | null;
  readonly propietarioNombre: string | null;
  readonly equipoId: number | null;
  readonly equipoNombre: string | null;
  readonly notas: string | null;
  readonly ultimaActividadEn: string | null;
  readonly etapaIngresadaEn: string;
  readonly archivado: boolean;
  readonly fechaCreacion: string;
  readonly fechaActualizacion: string;
}

export interface OportunidadRequest {
  readonly nombre: string;
  readonly pipelineId: number;
  readonly etapaId: number;
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly leadOrigenId: number | null;
  readonly monto: number;
  readonly moneda: string;
  readonly probabilidad: number | null;
  readonly fechaCierreEsp: string | null;
  readonly propietarioId: number | null;
  readonly equipoId: number | null;
  readonly notas: string | null;
}

export interface FiltroOportunidadRequest {
  readonly q?: string | null;
  readonly pipelineId?: number | null;
  readonly etapaId?: number | null;
  readonly estado?: EstadoOportunidad | null;
  readonly propietarioId?: number | null;
  readonly equipoId?: number | null;
  readonly montoMin?: number | null;
  readonly montoMax?: number | null;
  readonly archivado?: boolean | null;
  readonly page?: number | null;
  readonly size?: number | null;
  readonly sort?: string | null;
}

export interface MoverEtapaRequest {
  readonly etapaDestinoId: number;
  readonly nota?: string | null;
}

export interface CerrarOportunidadRequest {
  readonly estadoFinal: 'GANADA' | 'PERDIDA';
  readonly motivoCierreId: number | null;
  readonly motivoDetalle: string | null;
}

export interface ReabrirOportunidadRequest {
  readonly etapaDestinoId: number;
  readonly motivo: string | null;
}

export interface OportunidadEtapaHistorialItem {
  readonly id: number;
  readonly oportunidadId: number;
  readonly etapaAnteriorId: number | null;
  readonly etapaAnteriorNombre: string | null;
  readonly etapaNuevaId: number;
  readonly etapaNuevaNombre: string;
  readonly permanenciaSegundos: number | null;
  readonly usuarioId: number | null;
  readonly username: string | null;
  readonly fechaCambio: string;
}

export interface ColumnaKanbanItem {
  readonly etapa: EtapaPipelineItem;
  readonly totalOportunidades: number;
  readonly montoTotal: number;
  readonly montoPonderado: number;
  readonly oportunidades: readonly OportunidadItem[];
}

export interface TableroKanbanResponse {
  readonly pipelineId: number;
  readonly pipelineNombre: string;
  readonly totalOportunidadesAbiertas: number;
  readonly montoTotalAbierto: number;
  readonly forecastPonderadoTotal: number;
  readonly montoGanado: number;
  readonly totalGanadas: number;
  readonly totalPerdidas: number;
  readonly columnas: readonly ColumnaKanbanItem[];
}

export interface ForecastEtapaItem {
  readonly etapaId: number;
  readonly etapaNombre: string;
  readonly probabilidad: number;
  readonly cantidad: number;
  readonly montoTotal: number;
  readonly montoPonderado: number;
}

export interface ForecastPropietarioItem {
  readonly propietarioId: number | null;
  readonly propietarioNombre: string;
  readonly cantidadAbiertas: number;
  readonly montoAbierto: number;
  readonly forecastPonderado: number;
  readonly cantidadGanadas: number;
  readonly montoGanado: number;
}

export interface ForecastPipelineResponse {
  readonly pipelineId: number;
  readonly pipelineNombre: string;
  readonly totalAbiertas: number;
  readonly montoTotalAbierto: number;
  readonly forecastPonderadoTotal: number;
  readonly totalGanadas: number;
  readonly montoGanadoTotal: number;
  readonly totalPerdidas: number;
  readonly tasaConversionPorcentaje: number;
  readonly porEtapa: readonly ForecastEtapaItem[];
  readonly porPropietario: readonly ForecastPropietarioItem[];
}

export interface TareaItem {
  readonly id: number;
  readonly titulo: string;
  readonly descripcion: string | null;
  readonly tipo: TipoTarea;
  readonly prioridad: PrioridadTarea;
  readonly estado: EstadoTarea;
  readonly fechaVencimiento: string;
  readonly fechaCompletada: string | null;
  readonly recordatorioEn: string | null;
  readonly vencida: boolean;
  readonly entidadTipo: EntidadActividad | null;
  readonly entidadId: number | null;
  readonly contactoId: number | null;
  readonly contactoNombre: string | null;
  readonly empresaId: number | null;
  readonly empresaRazonSocial: string | null;
  readonly oportunidadId: number | null;
  readonly oportunidadNombre: string | null;
  readonly responsableId: number;
  readonly responsableNombre: string;
  readonly resultado: string | null;
  readonly archivado: boolean;
  readonly fechaCreacion: string;
  readonly fechaActualizacion: string;
}

export interface TareaRequest {
  readonly titulo: string;
  readonly descripcion: string | null;
  readonly tipo: TipoTarea;
  readonly prioridad: PrioridadTarea;
  readonly fechaVencimiento: string;
  readonly recordatorioEn: string | null;
  readonly entidadTipo: EntidadActividad | null;
  readonly entidadId: number | null;
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly oportunidadId: number | null;
  readonly responsableId: number | null;
}

export interface FiltroTareaRequest {
  readonly q?: string | null;
  readonly responsableId?: number | null;
  readonly estado?: EstadoTarea | null;
  readonly prioridad?: PrioridadTarea | null;
  readonly tipo?: TipoTarea | null;
  readonly entidadTipo?: EntidadActividad | null;
  readonly entidadId?: number | null;
  readonly oportunidadId?: number | null;
  readonly soloVencidas?: boolean | null;
  readonly archivado?: boolean | null;
  readonly page?: number | null;
  readonly size?: number | null;
  readonly sort?: string | null;
}

export interface MisTareasHoyResponse {
  readonly responsableId: number;
  readonly responsableNombre: string;
  readonly totalVencidas: number;
  readonly totalHoy: number;
  readonly totalProximas: number;
  readonly vencidas: readonly TareaItem[];
  readonly hoy: readonly TareaItem[];
  readonly proximas: readonly TareaItem[];
}
