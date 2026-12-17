export interface ItemMenu {
  readonly etiqueta: string;
  readonly ruta: string;
  readonly sigla: string;
  readonly modulo: string;
  readonly permisosRequeridos?: readonly string[];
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
    permisosRequeridos: ['CRM:LEER'],
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Captación de Leads',
    ruta: '/leads',
    sigla: 'M1',
    modulo: 'Captación',
    permisosRequeridos: ['LEAD:LEER'],
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Pipeline y Tareas',
    ruta: '/pipeline',
    sigla: 'M3',
    modulo: 'Oportunidades',
    permisosRequeridos: ['PIPELINE:LEER'],
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Catálogo e Inventario',
    ruta: '/inventario',
    sigla: 'M7',
    modulo: 'Inventario',
    permisosRequeridos: ['CATALOGO:LEER', 'INVENTARIO:LEER'],
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Compras y Ventas',
    ruta: '/ventas',
    sigla: 'M9',
    modulo: 'Operaciones',
    permisosRequeridos: ['COMPRA:LEER', 'VENTA:LEER'],
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Facturación y Tickets',
    ruta: '/facturacion',
    sigla: 'M10',
    modulo: 'Cobranza y SLA',
    permisosRequeridos: ['FACTURACION:LEER', 'POSTVENTA:LEER', 'TICKET:LEER'],
    habilitadoEnFaseActual: true,
  },
  {
    etiqueta: 'Reportes y Reglas',
    ruta: '/reportes',
    sigla: 'M12',
    modulo: 'Analítica',
    permisosRequeridos: ['REPORTE:LEER', 'AUTOMATIZACION:LEER'],
    habilitadoEnFaseActual: false,
  },
  {
    etiqueta: 'Administración',
    ruta: '/admin',
    sigla: 'M13',
    modulo: 'Seguridad y RBAC',
    permisosRequeridos: ['ADMIN:LEER', 'AUDITORIA:LEER'],
    habilitadoEnFaseActual: true,
  },
];

export function filtrarMenuPorPermisos(
  items: readonly ItemMenu[],
  permisosUsuario: readonly string[]
): readonly ItemMenu[] {
  const conjuntoPermisos = new Set(permisosUsuario);
  return items.filter((item) => {
    if (!item.permisosRequeridos || item.permisosRequeridos.length === 0) {
      return true;
    }
    return item.permisosRequeridos.some((permiso) => conjuntoPermisos.has(permiso));
  });
}
