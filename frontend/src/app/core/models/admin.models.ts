export type ModuloPermiso =
  | 'ADMIN'
  | 'AUDITORIA'
  | 'CRM'
  | 'LEAD'
  | 'PIPELINE'
  | 'ACTIVIDAD'
  | 'AUTOMATIZACION'
  | 'CATALOGO'
  | 'INVENTARIO'
  | 'COMPRA'
  | 'VENTA'
  | 'FACTURACION'
  | 'POSTVENTA'
  | 'REPORTE';

export type AccionPermiso = 'LEER' | 'CREAR' | 'EDITAR' | 'ELIMINAR' | 'APROBAR' | 'EXPORTAR';

export type TipoImpuesto = 'AFECTO' | 'EXONERADO' | 'INAFECTO';

export type TipoDocumentoSerie =
  | 'COT'
  | 'PED'
  | 'FAC'
  | 'NC'
  | 'OC'
  | 'REC'
  | 'ENT'
  | 'DEV'
  | 'TKT'
  | 'CNT'
  | 'PAG';

export type TipoParametro = 'TEXTO' | 'NUMERO' | 'BOOLEANO' | 'JSON';

export interface UsuarioAdmin {
  readonly id: number;
  readonly username: string;
  readonly email: string;
  readonly nombreCompleto: string;
  readonly telefono: string | null;
  readonly activo: boolean;
  readonly intentosFallidos: number;
  readonly bloqueadoHasta: string | null;
  readonly ultimoAcceso: string | null;
  readonly roles: readonly string[];
  readonly fechaCreacion: string;
}

export interface UsuarioCrearRequest {
  readonly username: string;
  readonly email: string;
  readonly password: string;
  readonly nombreCompleto: string;
  readonly telefono: string | null;
  readonly activo: boolean;
  readonly roles: readonly string[];
}

export interface UsuarioActualizarRequest {
  readonly email: string;
  readonly nombreCompleto: string;
  readonly telefono: string | null;
  readonly activo: boolean;
  readonly roles: readonly string[];
}

export interface CambioPasswordAdminRequest {
  readonly nuevoPassword: string;
}

export interface PermisoItem {
  readonly id: number;
  readonly codigo: string;
  readonly modulo: ModuloPermiso;
  readonly accion: AccionPermiso;
  readonly descripcion: string | null;
}

export interface RolItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly esSistema: boolean;
  readonly permisos: readonly string[];
}

export interface ActualizarPermisosRolRequest {
  readonly permisos: readonly string[];
}

export interface EquipoMiembro {
  readonly usuarioId: number;
  readonly username: string;
  readonly nombreCompleto: string;
  readonly esLider: boolean;
  readonly orden: number;
  readonly fechaIngreso: string;
}

export interface EquipoItem {
  readonly id: number;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly activo: boolean;
  readonly ultimoAsignadoId: number | null;
  readonly miembros: readonly EquipoMiembro[];
  readonly fechaCreacion: string;
}

export interface EquipoRequest {
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly activo: boolean;
}

export interface EquipoMiembroItemRequest {
  readonly usuarioId: number;
  readonly esLider: boolean;
  readonly orden: number;
}

export interface ActualizarMiembrosEquipoRequest {
  readonly miembros: readonly EquipoMiembroItemRequest[];
}

export interface ImpuestoItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly tasa: number;
  readonly tipo: TipoImpuesto;
  readonly porDefecto: boolean;
  readonly activo: boolean;
}

export interface ImpuestoRequest {
  readonly codigo: string;
  readonly nombre: string;
  readonly tasa: number;
  readonly tipo: TipoImpuesto;
  readonly porDefecto: boolean;
  readonly activo: boolean;
}

export interface ConfiguracionEmpresa {
  readonly id: number;
  readonly nombreComercial: string;
  readonly razonSocial: string;
  readonly ruc: string;
  readonly direccionFiscal: string | null;
  readonly telefono: string | null;
  readonly emailContacto: string | null;
  readonly moneda: string;
  readonly zonaHoraria: string;
  readonly impuestoDefecto: ImpuestoItem;
  readonly logoUrl: string | null;
  readonly fechaActualizacion: string;
}

export interface ConfiguracionEmpresaRequest {
  readonly nombreComercial: string;
  readonly razonSocial: string;
  readonly ruc: string;
  readonly direccionFiscal: string | null;
  readonly telefono: string | null;
  readonly emailContacto: string | null;
  readonly moneda: string;
  readonly zonaHoraria: string;
  readonly impuestoDefectoId: number;
  readonly logoUrl: string | null;
}

export interface SerieDocumentoItem {
  readonly id: number;
  readonly tipoDocumento: TipoDocumentoSerie;
  readonly serie: string;
  readonly correlativoActual: number;
  readonly longitudCorrelativo: number;
  readonly proximoEjemplo: string;
  readonly activo: boolean;
}

export interface SerieDocumentoRequest {
  readonly tipoDocumento: TipoDocumentoSerie;
  readonly serie: string;
  readonly longitudCorrelativo: number;
  readonly activo: boolean;
}

export interface ParametroSistemaItem {
  readonly id: number;
  readonly clave: string;
  readonly valor: string;
  readonly tipo: TipoParametro;
  readonly descripcion: string | null;
}

export interface AuditoriaItem {
  readonly id: number;
  readonly entidad: string;
  readonly entidadId: number | null;
  readonly accion: string;
  readonly usuarioId: number | null;
  readonly username: string | null;
  readonly fecha: string;
  readonly cambios: Readonly<Record<string, unknown>> | null;
}
