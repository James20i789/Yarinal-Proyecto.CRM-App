export interface ItemMenu {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly sigla: string;
  readonly modulo: string;
  readonly permisoRequerido?: string;
  readonly habilitadoEnFaseActual: boolean;
}

export const MENU_NAVEGACION: readonly ItemMenu[] = [
  {
    etiqueta: 'Panel Operativo',
    ruta: '/dashboard',
    sigla: 'PN',
    modulo: 'Infraestructura',
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Contactos y Empresas',
    ruta: '/contactos',
    sigla: 'M2',
    modulo: 'CRM Core',
    permisoRequerido: 'CRM:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Captación de Leads',
    ruta: '/leads',
    sigla: 'M1',
    modulo: 'Captación',
    permisoRequerido: 'LEAD:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Pipeline y Tareas',
    ruta: '/pipeline',
    sigla: 'M3',
    modulo: 'Oportunidades',
    permisoRequerido: 'PIPELINE:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Catálogo e Inventario',
    ruta: '/inventario',
    sigla: 'M7',
    modulo: 'Inventario',
    permisoRequerido: 'INVENTARIO:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Compras y Ventas',
    ruta: '/ventas',
    sigla: 'M9',
    modulo: 'Operaciones',
    permisoRequerido: 'VENTA:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Facturación y Tickets',
    ruta: '/facturacion',
    sigla: 'M10',
    modulo: 'Cobranza y SLA',
    permisoRequerido: 'FACTURACION:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Reportes y Reglas',
    ruta: '/reportes',
    sigla: 'M12',
    modulo: 'Analítica',
    permisoRequerido: 'REPORTE:LEER',
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Administración',
    ruta: '/admin',
    sigla: 'M13',
    modulo: 'Seguridad',
    permisoRequerido: 'ADMIN:LEER',
    habilitadoEnFaseActual: false,
  },
];
