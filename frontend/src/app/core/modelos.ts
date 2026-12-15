/** Contratos del API REST /api/v1 (Servicio Técnico de Celulares). */

export interface ApiError {
  fecha: string;
  estado: number;
  error: string;
  mensaje: string;
  ruta: string;
  errores: Record<string, string>;
}

export interface Sesion {
  token: string;
  expira: string;
  username: string;
  nombre: string;
  rol: string;
  inactividadSegundos: number;
}

export interface Marca {
  id: number;
  nombre: string;
  garantiaDias: number;
  creadoEn: string;
}

export interface MarcaRequest {
  nombre: string;
  garantiaDias: number;
}

export type EstadoOrden = 'RECIBIDA' | 'REPARADA' | 'ENTREGADA';

export interface OrdenReparacion {
  id: number;
  codigo: string;
  clienteNombre: string;
  imei: string;
  fechaIngreso: string;
  costo: number;
  estado: EstadoOrden;
  marcaId: number;
  marcaNombre: string;
  marcaGarantiaDias: number;
  creadoEn: string;
}

export interface OrdenReparacionRequest {
  codigo: string;
  clienteNombre: string;
  imei: string;
  fechaIngreso: string;
  costo: number;
  estado: EstadoOrden;
  marcaId: number;
}

export const ESTADOS_ORDEN: { valor: EstadoOrden; nombre: string }[] = [
  { valor: 'RECIBIDA', nombre: 'Recibida' },
  { valor: 'REPARADA', nombre: 'Reparada' },
  { valor: 'ENTREGADA', nombre: 'Entregada' },
];

export interface Usuario {
  id: number;
  cedula: string;
  username: string;
  nombre: string;
  rol: 'ADMIN' | 'TECNICO';
  activo: boolean;
  tieneClave: boolean;
  creadoEn: string;
}

export interface UsuarioRequest {
  cedula: string;
  nombre: string;
  username: string;
  password: string;
  rol: string;
}

export interface ResultadoFila {
  fila: number;
  correcto: boolean;
  id: number | null;
  mensaje: string | null;
}

export interface ResultadoCarga {
  recibidas: number;
  correctas: number;
  errores: number;
  tiempoServidorMs: number;
  resultados: ResultadoFila[];
}
