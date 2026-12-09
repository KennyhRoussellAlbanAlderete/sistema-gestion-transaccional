export type Rol = 'ADMIN' | 'ANALISTA';
export type EstadoComercio = 'ACTIVO' | 'SUSPENDIDO' | 'BAJA';
export type MarcaTarjeta = 'VISA' | 'MASTERCARD' | 'AMEX' | 'DINERS';
export type TipoTransaccion = 'VENTA' | 'ANULACION' | 'DEVOLUCION';
export type EstadoTransaccion = 'APROBADA' | 'DENEGADA' | 'PENDIENTE' | 'REVERSADA';
export type TipoIncidencia = 'TRANSACCION_DENEGADA' | 'DOBLE_COBRO' | 'TERMINAL_SIN_CONEXION' | 'CONCILIACION' | 'OTRO';
export type PrioridadIncidencia = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';
export type EstadoIncidencia = 'ABIERTA' | 'EN_PROCESO' | 'ESCALADA' | 'RESUELTA' | 'CERRADA';

export const MARCAS: MarcaTarjeta[] = ['VISA', 'MASTERCARD', 'AMEX', 'DINERS'];
export const ESTADOS_TRANSACCION: EstadoTransaccion[] = ['APROBADA', 'DENEGADA', 'PENDIENTE', 'REVERSADA'];
export const TIPOS_TRANSACCION: TipoTransaccion[] = ['VENTA', 'ANULACION', 'DEVOLUCION'];
export const TIPOS_INCIDENCIA: TipoIncidencia[] = [
  'TRANSACCION_DENEGADA', 'DOBLE_COBRO', 'TERMINAL_SIN_CONEXION', 'CONCILIACION', 'OTRO',
];
export const PRIORIDADES: PrioridadIncidencia[] = ['BAJA', 'MEDIA', 'ALTA', 'CRITICA'];
export const ESTADOS_INCIDENCIA: EstadoIncidencia[] = ['ABIERTA', 'EN_PROCESO', 'ESCALADA', 'RESUELTA', 'CERRADA'];

/** Transiciones permitidas; replica la regla del backend para habilitar solo acciones válidas. */
export const TRANSICIONES: Record<EstadoIncidencia, EstadoIncidencia[]> = {
  ABIERTA: ['EN_PROCESO', 'ESCALADA', 'RESUELTA'],
  EN_PROCESO: ['ESCALADA', 'RESUELTA'],
  ESCALADA: ['EN_PROCESO', 'RESUELTA'],
  RESUELTA: ['CERRADA', 'EN_PROCESO'],
  CERRADA: [],
};

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface LoginResponse {
  token: string;
  username: string;
  nombreCompleto: string;
  rol: Rol;
  expiraEnSegundos: number;
}

export interface Comercio {
  id: number;
  ruc: string;
  razonSocial: string;
  nombreComercial: string;
  mcc: string;
  distrito: string | null;
  estado: EstadoComercio;
  fechaAfiliacion: string;
}

export interface Terminal {
  id: number;
  codigo: string;
  modelo: string;
  estado: string;
}

export interface Transaccion {
  id: number;
  referencia: string;
  comercioId: number;
  comercio: string;
  terminal: string;
  marca: MarcaTarjeta;
  tipo: TipoTransaccion;
  estado: EstadoTransaccion;
  monto: number;
  moneda: 'PEN' | 'USD';
  panEnmascarado: string;
  codigoAutorizacion: string | null;
  codigoRespuesta: string;
  descripcionRespuesta: string;
  fechaHora: string;
  referenciaOrigen: string | null;
}

export interface Incidencia {
  id: number;
  codigo: string;
  comercioId: number;
  comercio: string;
  referenciaTransaccion: string | null;
  tipo: TipoIncidencia;
  prioridad: PrioridadIncidencia;
  estado: EstadoIncidencia;
  titulo: string;
  descripcion: string;
  solucion: string | null;
  creadoPor: string;
  fechaCreacion: string;
  fechaActualizacion: string;
  fechaCierre: string | null;
}

export interface NuevaIncidencia {
  comercioId: number;
  transaccionId?: number | null;
  tipo: TipoIncidencia;
  prioridad: PrioridadIncidencia;
  titulo: string;
  descripcion: string;
}

export interface ResumenDashboard {
  totalTransacciones: number;
  aprobadas: number;
  denegadas: number;
  montoAprobado: number;
  tasaAprobacion: number;
  incidenciasAbiertas: number;
}

export interface ResumenComercio {
  comercioId: number;
  comercio: string;
  ruc: string;
  totalTransacciones: number;
  aprobadas: number;
  denegadas: number;
  montoNeto: number;
  tasaAprobacion: number;
}

export interface ResumenMarca {
  marca: MarcaTarjeta;
  totalTransacciones: number;
  aprobadas: number;
  montoAprobado: number;
}

export interface HallazgoConciliacion {
  tipoHallazgo: string;
  transaccionId: number;
  referencia: string;
  comercio: string;
  monto: number;
  detalle: string;
}

export interface ApiError {
  status: number;
  mensaje: string;
  detalles: string[];
}
